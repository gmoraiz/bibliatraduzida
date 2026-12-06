import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { numberedNotes, readingVerses, renderChapterHtml, renderVerseHtml } from '../src/utils/render.js';

function chapter(edition, number) {
  const path = new URL(`../edicoes/${edition}/salmos/${number}.json`, import.meta.url);
  return JSON.parse(readFileSync(path, 'utf8'));
}

test('a segunda parte mantém a numeração impressa e tem âncoras próprias', () => {
  const data = chapter('figueiredo', 9);
  const verses = readingVerses(data);
  const first = verses.find(verse => verse.secao);
  assert.equal(first.numeroImpresso, 1);
  assert.equal(first.n, data.versiculos.at(-1).n + 1);
  assert.equal(verses.length, new Set(verses.map(verse => verse.n)).size);
  const html = renderVerseHtml(first, data.notas, numberedNotes(data), 'cg1', true);
  assert.ok(html.includes(data.bis.titulo));
  assert.ok(html.includes(data.notas[data.bis.sumarioNota].texto));
  assert.ok(html.includes(`name="v${first.n}_cg1"`));
});

test('as 22 estrofes do Salmo 118 conservam as chamadas na posição de cada edição', () => {
  for (const edition of ['figueiredo', 'figueiredo-original']) {
    const data = chapter(edition, 118);
    const verses = readingVerses(data);
    const headings = verses.filter(verse => verse.headings?.length);
    assert.deepEqual(headings.map(verse => verse.n), Array.from({ length: 22 }, (_, i) => 8 * i + 1));
    const html = renderChapterHtml(data);
    const ids = [...html.matchAll(/ id="([^"]+)"/g)].map(match => match[1]);
    assert.equal(ids.length, new Set(ids).size);
    for (const verse of headings) {
      const heading = verse.headings[0];
      const row = renderVerseHtml(verse, data.notas, numberedNotes(data), 'cg2', true);
      const title = row.indexOf(`<em>${heading.titulo}</em>`);
      const call = row.indexOf('class="fn-toggle"');
      assert.ok(title >= 0 && call >= 0);
      assert.equal(call < title, Boolean(heading.chamadaAntes));
    }
  }
});
