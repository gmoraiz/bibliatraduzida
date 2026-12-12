import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { renderChapterHtml, renderChapterSummary, renderChapterTitleNote } from '../src/utils/render.js';

const path = new URL('../edicoes/figueiredo-original/jeremias/52.json', import.meta.url);
const chapter = JSON.parse(readFileSync(path, 'utf8'));

test('a nota (a) de Jr 52 pertence ao título na leitura e na comparação', () => {
  const note = chapter.notas[chapter.tituloNota];
  assert.equal(note.rotulo, '(a)');
  assert.match(note.texto, /^Este Capitulo he meramente Historico/);
  for (const prefix of ['main', 'cg_figueiredo-original_52']) {
    const title = renderChapterTitleNote(chapter, prefix);
    const id = `popup_${prefix}_tituloNota`;
    assert.ok(title.includes(`aria-controls="${id}"><em>(a)</em></button>`));
    assert.ok(title.includes(`id="${id}"`));
    assert.ok(title.includes(note.texto));
    assert.equal(renderChapterSummary(chapter, prefix), chapter.sumario);
  }
  const verses = renderChapterHtml(chapter);
  assert.ok(!verses.includes(note.texto));
  assert.equal(verses.match(/<sup class="fnref/g).length, 6);
});

test('o título só mostra chamadas vinculadas e permite ênfase sem atributos', () => {
  assert.equal(renderChapterTitleNote({}, 'main'), '');
  assert.equal(renderChapterTitleNote({ ...chapter, tituloNota: 'ausente' }, 'main'), '');
  const html = renderChapterTitleNote({ ...chapter, tituloNotaSinal: '<img src=x><i>(a)</i>' }, 'main');
  assert.ok(html.includes('&lt;img src=x&gt;<i>(a)</i>'));
});
