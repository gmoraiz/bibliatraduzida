import test from 'node:test';
import assert from 'node:assert/strict';
import { createLastmodSerializer } from '../scripts/sitemap.mjs';

const item = path => ({ url: 'https://bibliatraduzida.com' + path });
const day = n => new Date(Date.UTC(2024, 0, n)).toISOString();
const commit = (n, ...entries) => [Date.parse(day(n)) / 1000, '', ...entries].join('\n');
const history = [
  commit(7, 'M\tsrc/pages/[edicao]/[livro]/[capitulo].astro'),
  commit(6, 'M\tedicoes/figueiredo/genesis/1.json'),
  commit(5, 'M\tedicoes/figueiredo/genesis/index.json', 'D\tedicoes/figueiredo/genesis/3.json'),
  commit(4, 'M\tedicoes/figueiredo/genesis/2.json'),
  commit(3, 'A\tsrc/pages/[edicao]/index.astro',
    'A\tsrc/pages/[edicao]/[livro]/index.astro', 'A\tsrc/pages/[edicao]/[livro]/[capitulo].astro'),
  commit(2, 'A\tedicoes/figueiredo/genesis/1.json', 'A\tedicoes/figueiredo/genesis/2.json',
    'A\tedicoes/figueiredo/genesis/3.json', 'A\tedicoes/figueiredo/genesis/index.json'),
  commit(1, 'A\tedicoes/index.json', 'A\tedicoes/vulgata/genesis/index.json', 'A\tedicoes/vulgata/genesis/1.json'),
].join('\n');

function fixture(dirty = '') {
  const calls = [];
  const serialize = createLastmodSerializer((...args) => {
    calls.push(args[0]);
    if (args[0] === 'rev-parse') return 'false\n';
    if (args[0] === 'log') return history;
    return dirty;
  });
  return { serialize, calls };
}

test('lastmod segue o conteúdo da edição, do índice e do capítulo em um único histórico', () => {
  const { serialize, calls } = fixture();
  assert.deepEqual(calls, []);
  const chapter = { ...item('/figueiredo/genesis/1/'), links: [] };
  assert.deepEqual(serialize(chapter), { ...chapter, lastmod: day(6) });
  assert.equal(serialize(item('/figueiredo/genesis/2/')).lastmod, day(5));
  assert.equal(serialize(item('/figueiredo/genesis/')).lastmod, day(6));
  assert.equal(serialize(item('/figueiredo/')).lastmod, day(5));
  assert.equal(serialize(item('/vulgata/genesis/1/')).lastmod, day(3));
  assert.equal(serialize(item('/vulgata/')).lastmod, day(3));
  for (const path of ['/', '/liturgia/', '/figueiredo/genesis/3/', '/figueiredo/genesis/99/']) {
    assert.deepEqual(serialize(item(path)), item(path));
  }
  assert.equal(calls.filter(call => call === 'log').length, 1);
});

test('um JSON sem revisão suprime as datas das páginas afetadas, sem retroceder ao commit anterior', () => {
  const { serialize } = fixture(' M edicoes/figueiredo/genesis/1.json\n?? edicoes/figueiredo/genesis/4.json\n');
  for (const path of ['/figueiredo/genesis/1/', '/figueiredo/genesis/4/', '/figueiredo/genesis/']) {
    assert.deepEqual(serialize(item(path)), item(path));
  }
  assert.equal(serialize(item('/figueiredo/genesis/2/')).lastmod, day(5));
  assert.equal(serialize(item('/vulgata/')).lastmod, day(3));
});

test('checkout raso conserva todas as URLs sem usar a data do build', () => {
  let calls = 0;
  const serialize = createLastmodSerializer(() => { calls++; return 'true\n'; });
  for (const path of ['/figueiredo/', '/figueiredo/genesis/', '/figueiredo/genesis/1/']) {
    assert.deepEqual(serialize(item(path)), item(path));
  }
  assert.equal(calls, 1);
});

test('a estreia dos dados estruturados é relevante para os capítulos, sem redatá-los a cada deploy', () => {
  const serialize = createLastmodSerializer((...args) => {
    if (args[0] === 'rev-parse') return 'false';
    if (args[0] === 'log') return [
      commit(9, 'M\tsrc/utils/seo.js'), commit(8, 'A\tsrc/utils/seo.js'), history,
    ].join('\n');
    return '';
  });
  assert.equal(serialize(item('/figueiredo/genesis/1/')).lastmod, day(8));
  assert.equal(serialize(item('/figueiredo/genesis/')).lastmod, day(6));
});
