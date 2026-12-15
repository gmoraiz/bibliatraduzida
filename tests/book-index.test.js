import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { indexEntry } from '../src/utils/book-index.js';

function read(path) {
  return JSON.parse(readFileSync(new URL(`../edicoes/${path}.json`, import.meta.url), 'utf8'));
}

test('o índice preserva a grafia e a ênfase de cada edição', () => {
  for (const edition of ['figueiredo', 'figueiredo-original']) {
    const chapter = read(`${edition}/genesis/1`);
    assert.equal(indexEntry(1, chapter).summary, chapter.sumario);
  }
});

test('sumários ausentes não são substituídos por epígrafes ou versículos', () => {
  const chapter = read('vulgata/genesis/21');
  assert.equal(indexEntry(21, chapter).summary, '');
  assert.equal(indexEntry(1, { versiculos: [{ n: 0, texto: 'Epígrafe' }] }).summary, '');
  assert.equal(indexEntry(2, {}).summary, '');
});

test('Salmos conserva caixa alta, notas distintas e cabeçalhos de seções sem copiar versículos', () => {
  const first = read('figueiredo/salmos/1');
  const entry = indexEntry(1, first);
  assert.ok(entry.caps);
  assert.ok(entry.summary.startsWith(first.sumario));
  assert.ok(entry.summary.includes(first.notas[first.sumarioNota].texto));
  const ninth = read('figueiredo/salmos/9');
  const { section } = indexEntry(9, ninth);
  assert.equal(section.title, ninth.bis.titulo);
  assert.ok(section.summary.startsWith(ninth.bis.sumario));
  assert.ok(section.summary.includes(ninth.notas[ninth.bis.sumarioNota].texto));
  assert.ok(!section.summary.includes(ninth.bis.versiculos[0].texto));
});
