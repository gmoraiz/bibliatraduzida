import { registrar } from './estatisticas.js';

const NAV_KEY = 'biblia:last-navigation';
const START = '/figueiredo/genesis/1/#retomar';

// No build, uma contagem basta para os livros sem lacunas.
export function readingCatalog(editions, chaptersByBook) {
  const catalog = {};
  for (const { id } of editions) {
    catalog[id] = {};
    for (const [book, chapters] of Object.entries(chaptersByBook(id))) {
      catalog[id][book] = chapters.every((n, i) => n === i + 1) ? chapters.length : chapters;
    }
  }
  return catalog;
}

function historyEntries() {
  try {
    const parsed = JSON.parse(localStorage.getItem(NAV_KEY));
    return Array.isArray(parsed) ? parsed : parsed ? [parsed] : [];
  } catch {
    return [];
  }
}

function positiveInteger(value) {
  if (typeof value === 'string' && /^[1-9]\d*$/.test(value)) value = Number(value);
  return Number.isSafeInteger(value) && value > 0 ? value : null;
}

// Nunca use um endereço fornecido pelo armazenamento como destino da abertura.
function savedHref(entry) {
  const { editionId, bookId, chapter, compare } = entry || {};
  const number = positiveInteger(chapter);
  if (!number || typeof editionId !== 'string' || typeof bookId !== 'string') return null;
  const data = document.getElementById('reading-catalog');
  if (!data) return null;
  const catalog = JSON.parse(data.textContent);
  if (!Object.hasOwn(catalog, editionId) || !Object.hasOwn(catalog[editionId], bookId)) return null;
  const chapters = catalog[editionId][bookId];
  if (Array.isArray(chapters) ? !chapters.includes(number) : number > chapters) return null;

  const extras = Object.keys(catalog).filter(id => id !== editionId &&
    Array.isArray(compare) && compare.includes(id));
  const query = extras.length ? '?compare=' + extras.join(',') : '';
  return `/${editionId}/${bookId}/${number}/${query}#retomar`;
}

export function resumeHref(entry = historyEntries()[0]) {
  return savedHref(entry) ?? START;
}

// O que o atalho de retomada vai abrir. Sem leitura válida, propõe o início da Bíblia.
export function lastReading() {
  const saved = savedHref(historyEntries()[0]);
  const href = saved ?? START;
  const [, edition, book, chapter] = href.split('/');
  return { href, started: saved !== null, edition, book, chapter };
}

function saveEntry(entry) {
  try {
    const others = historyEntries().filter(item => item?.bookId && item.bookId !== entry.bookId);
    localStorage.setItem(NAV_KEY, JSON.stringify([entry, ...others.slice(0, 3)]));
  } catch {
    // Em navegação privada o leitor também funciona sem armazenamento.
  }
}

function verses(compare) {
  return document.querySelectorAll(compare.length
    ? '#compare-grid .compare-verse[data-v]' : '#content .verse[data-v]');
}

export function readingPosition(compare, bar = document.getElementById('topbar')) {
  const y = Math.max(0, window.scrollY);
  if (!y) return { y };
  const hidden = Boolean(bar?.classList.contains('bar-hidden'));
  if (y + window.innerHeight >= document.documentElement.scrollHeight - 1) return { y, hidden, end: true };

  const top = hidden ? 0 : bar?.offsetHeight || 0;
  // Na pilha, o mesmo número pode ocorrer em várias edições. Lembre também
  // a ocorrência, inclusive quando o leitor está no meio de um texto longo.
  const seen = new Map();
  for (const verse of verses(compare)) {
    const rect = verse.getBoundingClientRect();
    const n = verse.dataset.v;
    const occurrence = seen.get(n) || 0;
    if (rect.bottom > top) {
      if (rect.top >= window.innerHeight) break;
      return { y, hidden, verse: Number(n), occurrence, offset: top - rect.top, height: rect.height };
    }
    seen.set(n, occurrence + 1);
  }
  return { y, hidden };
}

export function restorePosition(entry, compare, bar = document.getElementById('topbar')) {
  const hidden = entry.hidden === true;
  const verse = entry.verse === 0 ? 0 : positiveInteger(entry.verse);
  let y = Number.isFinite(entry.y) ? entry.y : 0;
  if (entry.end === true) {
    y = document.documentElement.scrollHeight - window.innerHeight;
  } else if (verse != null) {
    const matches = Array.from(verses(compare)).filter(el => el.dataset.v === String(verse));
    const anchor = matches[positiveInteger(entry.occurrence) || 0] || matches[0];
    if (anchor) {
      const rect = anchor.getBoundingClientRect();
      let offset = Number.isFinite(entry.offset) ? entry.offset : 0;
      // Na rotação ou ao mudar a fonte, mantenha a fração já lida do versículo.
      if (offset > 0 && Number.isFinite(entry.height) && entry.height > 0) offset *= rect.height / entry.height;
      y = window.scrollY + rect.top + offset - (hidden ? 0 : bar?.offsetHeight || 0);
    }
  }
  window.scrollTo({ top: Math.max(0, y), behavior: 'instant' });
  document.dispatchEvent(new CustomEvent('reading-restored', { detail: { hidden: hidden && y > 0 } }));
}

export async function trackReading(pageData, getComparison, ready) {
  const { edition: editionId, book: bookId, chapter } = pageData;
  if (!editionId || !bookId || !chapter || pageData.isPdfFallback) return;
  const bar = document.getElementById('topbar');
  let saved;
  if (window.location.hash === '#retomar') {
    const url = new URL(window.location.href);
    url.hash = '';
    window.history.replaceState(window.history.state, '', url.href);
    // Links explícitos e Voltar/Avançar têm sua própria posição.
    if (!url.searchParams.has('v') && performance.getEntriesByType('navigation')[0]?.type !== 'back_forward') {
      saved = historyEntries().find(item => item?.editionId === editionId && item.bookId === bookId &&
        positiveInteger(item.chapter) === chapter);
    }
  }

  let last, timer;
  let width = window.innerWidth;
  function save() {
    clearTimeout(timer);
    const compare = getComparison();
    last = { editionId, bookId, chapter, compare, ...readingPosition(compare, bar) };
    saveEntry(last);
  }
  function schedule() {
    clearTimeout(timer);
    if (!document.hidden) timer = setTimeout(save, 180);
  }

  await ready;
  if (saved) {
    await document.fonts?.ready;
    restorePosition(saved, getComparison(), bar);
    registrar('resultado_fluxo', 'retomada', 'sucesso', 'leitura');
  }
  save();
  window.addEventListener('scroll', schedule, { passive: true });
  window.addEventListener('resize', () => {
    if (width === window.innerWidth) return;
    width = window.innerWidth;
    if (last.y) restorePosition(last, getComparison(), bar);
    schedule();
  });
  // A seleção de edições também pode mudar sem haver rolagem.
  const grid = document.getElementById('compare-grid');
  if (grid) new MutationObserver(schedule).observe(grid, { childList: true });
  window.addEventListener('pagehide', save);
  window.addEventListener('pageshow', event => { if (event.persisted) save(); });
  document.addEventListener('visibilitychange', () => { if (document.hidden) save(); });
}
