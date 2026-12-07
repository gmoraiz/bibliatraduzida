import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { renderVerseHtml } from '../src/utils/render.js';

const path = new URL('../edicoes/figueiredo-original/romanos/6.json', import.meta.url);
const { versiculos, notas } = JSON.parse(readFileSync(path, 'utf8'));

test('cada lacuna de Rm 6:1 abre sua própria evidência na leitura e na comparação', () => {
  const verso = versiculos[0];
  for (const prefix of ['main', 'cg1']) {
    const html = renderVerseHtml(verso, notas, [], prefix, prefix === 'cg1');
    const links = [...html.matchAll(/class="fn-toggle fn-direct-toggle"[^>]*aria-controls="([^"]+)">([^<]+)<\/button>/g)];
    const correcoes = notas[verso.notaEditorial].correcoes;
    assert.deepEqual(links.map(match => match[2]), correcoes.map(c => `[${c.sugestao}]`));
    assert.equal(new Set(links.map(match => match[1])).size, links.length);
    for (const [i, [, id]] of links.entries()) {
      const start = html.indexOf(`class="fn-popup" id="${id}"`, links[i].index);
      assert.ok(start >= 0);
      const panel = html.slice(start, links[i + 1]?.index);
      assert.ok(panel.includes(`src="${correcoes[i].imagem}"`));
      assert.ok(panel.includes(correcoes[i].fonte.titulo));
    }
    assert.ok(!html.includes('[ed.]'));
  }
});

test('a chamada editorial antiga dá lugar ao trecho, e a chamada impressa mantém seu rodapé', () => {
  const verso = { n: 1, texto: '[Que diremos p]ois? Permane[ceremos no] peccado, para [que abunde] a graça?<sup data-nota="ed6_1">[ed.]</sup> <sup data-nota="fn6_a"><em>(a)</em></sup>' };
  const html = renderVerseHtml(verso, notas, [], 'main');
  assert.ok(!html.includes('[ed.]'));
  assert.equal(html.match(/class="fn-toggle fn-direct-toggle"/g).length, 3);
  assert.ok(html.includes('><em>(a)</em></button>'));
  assert.ok(html.includes(notas.fn6_a.texto));
});
