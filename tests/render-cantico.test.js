import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { renderVerseHtml } from '../src/utils/render.js';

test('as 42 indicações de voz do Cântico ficam visíveis na leitura e na comparação', () => {
  let count = 0;
  for (let n = 1; n <= 8; n++) {
    const path = new URL(`../edicoes/vulgata/cantico-dos-canticos/${n}.json`, import.meta.url);
    const chapter = JSON.parse(readFileSync(path, 'utf8'));
    for (const verse of chapter.versiculos) {
      const voices = [...verse.texto.matchAll(/<([^>]+)>/g)];
      count += voices.length;
      for (const prefix of ['main', 'cg2']) {
        const html = renderVerseHtml(verse, chapter.notas, [], prefix, prefix === 'cg2');
        for (const [tag, name] of voices) {
          assert.ok(html.includes(`&lt;${name}&gt;`));
          assert.ok(!html.includes(tag));
        }
      }
    }
  }
  assert.equal(count, 42);
});

test('o nome da voz não interfere no itálico editorial', () => {
  const verse = { n: 1, texto: '<Sponsa><em>Osculetur</em>' };
  assert.match(renderVerseHtml(verse, {}, [], 'main'), /&lt;Sponsa&gt;<em>Osculetur<\/em>/);
});
