import assert from 'node:assert/strict';
import test from 'node:test';
import { lastReading, readingCatalog, resumeHref, trackReading } from '../src/scripts/reading-position.js';

const catalog = readingCatalog([{ id: 'figueiredo' }, { id: 'vulgata' }, { id: 'douay-rheims' }],
  () => ({ genesis: [1, 2, 3], salmos: [1, 3], judas: [1] }));
const entry = { editionId: 'vulgata', bookId: 'genesis', chapter: 2 };
const page = { edition: 'vulgata', book: 'genesis', chapter: 2 };
const start = '/figueiredo/genesis/1/#retomar';

function reader(t, initial = [], path = '/vulgata/genesis/2/') {
  let raw = JSON.stringify(initial);
  const storage = {
    getItem(key) { assert.equal(key, 'biblia:last-navigation'); return raw; },
    setItem(key, value) { assert.equal(key, 'biblia:last-navigation'); raw = value; },
  };
  const view = Object.assign(new EventTarget(), {
    location: new URL(path, 'https://bibliatraduzida.com/'),
    history: { replaceState(_state, _title, url) { view.location.href = url; } },
    scrollY: 0, innerHeight: 844, innerWidth: 390,
    scrollTo({ top }) { view.scrollY = top; },
  });
  const bar = { offsetHeight: 64, classList: { contains: () => false } };
  const dom = Object.assign(new EventTarget(), {
    documentElement: { scrollHeight: 4000 },
    getElementById(id) {
      if (id === 'reading-catalog') return { textContent: JSON.stringify(catalog) };
      if (id === 'topbar') return bar;
    },
    querySelectorAll() { return []; },
  });
  dom.addEventListener('reading-restored', event => {
    bar.classList.contains = key => key === 'bar-hidden' && event.detail.hidden;
  });
  for (const [key, value] of Object.entries({ window: view, document: dom, localStorage: storage })) {
    const previous = Object.getOwnPropertyDescriptor(globalThis, key);
    Object.defineProperty(globalThis, key, { value, configurable: true });
    t.after(() => {
      if (previous) Object.defineProperty(globalThis, key, previous);
      else delete globalThis[key];
    });
  }
  return () => JSON.parse(raw);
}

function verse(n, y, height) {
  return {
    dataset: { v: String(n) },
    getBoundingClientRect() {
      const top = y - window.scrollY;
      return { top, height, bottom: top + height };
    },
  };
}

test('a abertura lê o objeto legado e os quatro recentes na ordem de leitura', t => {
  reader(t, { ...entry, chapter: '2' });
  assert.equal(resumeHref(), '/vulgata/genesis/2/#retomar');
  const compare = ['douay-rheims', 'vulgata', 'figueiredo', 'invalida', 'figueiredo'];
  localStorage.setItem('biblia:last-navigation', JSON.stringify([{ ...entry, compare }, entry]));
  assert.equal(resumeHref(), '/vulgata/genesis/2/?compare=figueiredo,douay-rheims#retomar');
  assert.equal(resumeHref({ ...entry, bookId: 'salmos', chapter: 3 }), '/vulgata/salmos/3/#retomar');
});

test('instalação limpa, histórico indisponível, capítulos ausentes e caminhos externos abrem Gênesis 1', t => {
  reader(t);
  assert.equal(resumeHref(), start);
  for (const invalid of [
    { editionId: '/outro.site' }, { bookId: '__proto__' }, { bookId: '../genesis' },
    { chapter: [2] }, { chapter: '2?v=1' }, { chapter: -1 }, { chapter: 4 }, { bookId: 'salmos' },
  ]) assert.equal(resumeHref({ ...entry, ...invalid }), start);
  localStorage.setItem('biblia:last-navigation', '{');
  assert.equal(resumeHref(), start);
  localStorage.getItem = () => { throw new Error('Sem acesso'); };
  assert.equal(resumeHref(), start);
});

test('o atalho mostra a última leitura e distingue quem ainda não começou', t => {
  reader(t, [{ ...entry, bookId: 'salmos', chapter: 3 }]);
  assert.deepEqual(lastReading(),
    { href: '/vulgata/salmos/3/#retomar', started: true, edition: 'vulgata', book: 'salmos', chapter: '3' });
  for (const saved of [[], [{ ...entry, chapter: 4 }]]) {
    localStorage.setItem('biblia:last-navigation', JSON.stringify(saved));
    assert.deepEqual(lastReading(), { href: start, started: false, edition: 'figueiredo', book: 'genesis', chapter: '1' });
  }
});

test('retoma a ocorrência na comparação após o carregamento e ajusta o deslocamento na rotação', async t => {
  const entries = reader(t, [{ ...entry, verse: 5, occurrence: 1, height: 180, offset: 60, hidden: true }],
    '/vulgata/genesis/2/?compare=figueiredo#retomar');
  const ready = Promise.resolve().then(() => {
    document.querySelectorAll = selector => {
      assert.equal(selector, '#compare-grid .compare-verse[data-v]');
      return [verse(5, 500, 180), verse(5, 700, window.innerWidth === 390 ? 180 : 90)];
    };
  });
  await trackReading(page, () => ['figueiredo'], ready);
  assert.equal(window.location.hash, '');
  assert.equal(window.location.search, '?compare=figueiredo');
  assert.equal(window.scrollY, 760);
  assert.equal(entries()[0].hidden, true);
  window.innerWidth = 800;
  window.dispatchEvent(new Event('resize'));
  assert.equal(window.scrollY, 730);
  window.dispatchEvent(new Event('pagehide'));
  assert.equal(entries()[0].offset, 30);
  assert.equal(entries()[0].occurrence, 1);
});

test('o versículo legado reaparece abaixo da barra e o fim da leitura acompanha a nova altura', async t => {
  const entries = reader(t, { ...entry, chapter: '2', verse: 7 }, '/vulgata/genesis/2/#retomar');
  document.querySelectorAll = () => [verse(7, 830, 150)];
  await trackReading(page, () => []);
  assert.equal(window.scrollY, 830 - 64);
  window.scrollY = 4000 - 844;
  window.dispatchEvent(new Event('pagehide'));
  assert.equal(entries()[0].end, true);
  window.innerWidth = 1024;
  window.innerHeight = 800;
  document.documentElement.scrollHeight = 2000;
  window.dispatchEvent(new Event('resize'));
  assert.equal(window.scrollY, 1200);
  window.dispatchEvent(new Event('pagehide'));
});

test('ao sair salva a última linha e as edições mesmo antes do fim da rolagem', async t => {
  const entries = reader(t, ['salmos', 'judas', 'genesis', 'exodo', 'jo'].map(bookId => (
    { ...entry, bookId, editionId: 'figueiredo' }
  )));
  let compare = [];
  await trackReading(page, () => compare);
  compare = ['figueiredo'];
  document.querySelectorAll = () => [verse(5, 500, 180)];
  window.scrollY = 470;
  window.dispatchEvent(new Event('scroll'));
  window.dispatchEvent(new Event('pagehide'));
  assert.deepEqual(entries().map(e => e.bookId), ['genesis', 'salmos', 'judas', 'exodo']);
  assert.equal(entries()[0].verse, 5);
  assert.equal(entries()[0].offset, 34);
  assert.equal(resumeHref(), '/vulgata/genesis/2/?compare=figueiredo#retomar');
});

for (const path of ['?v=5', '?v=5#retomar', '', '#retomar']) {
  test('respeita a posição do navegador ao abrir ' + (path || 'um capítulo direto'), async t => {
    reader(t, [{ ...entry, y: 700 }], '/vulgata/genesis/2/' + path);
    if (path === '#retomar') t.mock.method(performance, 'getEntriesByType', () => [{ type: 'back_forward' }]);
    window.scrollY = 130;
    await trackReading(page, () => []);
    assert.equal(window.scrollY, 130);
  });
}
