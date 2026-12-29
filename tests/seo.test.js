import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { chaptersByBook } from '../src/utils/books.js';
import { chapterMetadata, chapterTitle } from '../src/utils/seo.js';

const read = file => JSON.parse(readFileSync(new URL(`../edicoes/${file}.json`, import.meta.url), 'utf8'));
const editions = read('index');
const site = new URL('https://bibliatraduzida.com');

function metadata(id, bookId, number, overrides = {}) {
  const edition = editions.find(e => e.id === id);
  const book = read(`${id}/${bookId}/index`);
  const chapter = read(`${id}/${bookId}/${number}`);
  return chapterMetadata({ site, book, chapter, edition, number, editions, chaptersByBook, ...overrides });
}

test('um mesmo capítulo tem alternativas recíprocas, inclusive a própria canônica', () => {
  const variants = editions.map(e => metadata(e.id, 'joao', 3));
  const expected = editions.map(e => ({
    lang: e.idioma, href: `${site}${e.id}/joao/3/`,
  }));
  for (const [i, page] of variants.entries()) {
    assert.deepEqual(page.hreflang, expected);
    assert.equal(page.canonical, expected[i].href);
    assert.equal(page.jsonLd.url, page.canonical);
    assert.equal(page.jsonLd.position, 3);
    assert.equal(page.jsonLd.inLanguage, expected[i].lang);
    assert.equal(page.jsonLd.description, page.description);
  }
});

test('uma edição sem o livro ou sem o capítulo não gera um destino alternativo', () => {
  const page = metadata('figueiredo', 'joao', 3, {
    chaptersByBook: id => ({ figueiredo: { joao: [3] }, vulgata: { joao: [1, 2] } })[id] || {},
  });
  assert.deepEqual(page.hreflang, [{ lang: 'pt-BR', href: page.canonical }]);
});

test('Figueiredo é tradutor das duas edições portuguesas e o livro aponta para seu índice', () => {
  for (const id of ['figueiredo', 'figueiredo-original']) {
    const { title, jsonLd } = metadata(id, 'hebreus', 1);
    assert.match(title, /^Hebreus 1 · Pe\. Figueiredo/);
    assert.equal(jsonLd.isPartOf.url, `${site}${id}/hebreus/`);
    assert.equal(jsonLd.isPartOf.translator.name, 'Pe. Antônio Pereira de Figueiredo');
    assert.equal(jsonLd.isPartOf.author, undefined);
  }
  assert.equal(metadata('douay-rheims', 'hebreus', 1).jsonLd.isPartOf.translator, undefined);
});

test('a referência segue o idioma da edição e respeita os títulos históricos de Samuel e Reis', () => {
  for (const edition of editions) {
    const name = { en: 'Psalm', la: 'Psalmus' }[edition.idioma] || 'Salmo';
    assert.equal(chapterTitle({ id: 'salmos' }, edition, 22), `${name} 22 · ${edition.edicao} | Bíblia Traduzida`);
  }
  assert.match(metadata('douay-rheims', '1-samuel', 4).title, /^1 Samuel 4 ·/);
  assert.match(metadata('douay-rheims', '1-reis', 4).title, /^3 Kings 4 ·/);
  assert.match(metadata('vulgata', '1-reis', 4).title, /^Liber III Regum 4 ·/);
});

test('a descrição usa um sumário legível ou o texto da própria edição, sem chamadas', () => {
  const chapter = {
    sumario: '<em>Um sumário completo com grafia própria.</em> ' + 'Outro período muito extenso '.repeat(7),
    versiculos: [{ n: 0, texto: 'Epígrafe' }, { n: 1, texto: 'Um <em>verso</em><sup data-nota="n">(a)</sup>.<br>Outra linha.' }],
  };
  const page = () => metadata('figueiredo', 'joao', 1, { chapter });
  assert.equal(page().description, 'João 1 · Pe. Figueiredo (1950). Um sumário completo com grafia própria.');
  chapter.sumario = 'UM SUMÁRIO INTEIRAMENTE EM MAIÚSCULAS.';
  assert.equal(page().description, 'João 1 · Pe. Figueiredo (1950). Um verso. Outra linha.');
  assert.match(metadata('douay-rheims', 'joao', 1).description, /^John 1 · Douay-Rheims, Challoner\. In the beginning/);
  assert.match(metadata('vulgata', 'joao', 1).description, /^Evangelium secundum Ioannem 1 · Vulgata Clementina\. In principio/);
});

test('um período longo termina na palavra inteira e preserva o sumário publicado', () => {
  const chapter = { sumario: 'palavra comprida '.repeat(15).trim() };
  const before = structuredClone(chapter);
  const { description } = metadata('figueiredo', 'joao', 1, { chapter });
  assert.ok(description.length <= 180);
  assert.match(description, / (palavra|comprida)…$/);
  assert.deepEqual(chapter, before);
});
