import assert from 'node:assert/strict';
import { existsSync, readdirSync, readFileSync } from 'node:fs';
import test from 'node:test';

const raiz = new URL('../', import.meta.url);
const css = readFileSync(new URL('src/styles/global.css', raiz), 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
const faces = [...css.matchAll(/@font-face\s*\{([^}]*)\}/g)].map(([, corpo]) => {
  const valor = nome => corpo.match(new RegExp(nome + ':\\s*([^;]+);'))?.[1].trim();
  return { url: corpo.match(/url\('([^']+)'\)/)[1], estilo: valor('font-weight') + ' ' + valor('font-style'), faixa: valor('unicode-range') };
});
const latinas = faces.filter(f => f.url.endsWith('.woff2'));
const completas = faces.filter(f => f.url.endsWith('.ttf'));
const contem = faixa => {
  const trechos = faixa.split(',').map(t => t.trim().slice(2).split('-').map(n => parseInt(n, 16)));
  return ponto => trechos.some(([de, ate = de]) => ponto >= de && ponto <= ate);
};

test('cada estilo da Literata tem o recorte latino declarado depois da fonte completa', () => {
  assert.deepEqual(latinas.map(f => f.estilo), ['400 normal', '600 normal', '400 italic']);
  assert.deepEqual(completas.map(f => f.estilo), latinas.map(f => f.estilo));
  // Nas faixas em comum o navegador usa a última declaração.
  assert.ok(faces.indexOf(completas.at(-1)) < faces.indexOf(latinas[0]));
  for (const { url } of faces) assert.ok(existsSync(new URL(url, new URL('src/styles/', raiz))), url);
});

test('o CSS anuncia a mesma faixa que o script recorta', () => {
  const script = readFileSync(new URL('scripts/gerar_fontes.py', raiz), 'utf8');
  const latino = [...script.match(/LATINO = \(([\s\S]*?)\)/)[1].matchAll(/"([^"]*)"/g)].map(m => m[1]).join('');
  for (const { url, faixa } of latinas) assert.equal(faixa, latino, url);
});

test('as letras latinas e a pontuação do acervo cabem no recorte', () => {
  const noRecorte = contem(latinas[0].faixa);
  const naCompleta = contem(completas[0].faixa);
  const pasta = new URL('edicoes/', raiz);
  const usados = new Map();
  for (const arquivo of readdirSync(pasta, { recursive: true })) {
    if (!arquivo.endsWith('.json')) continue;
    for (const letra of new Set(readFileSync(new URL(arquivo.replaceAll('\\', '/'), pasta), 'utf8'))) {
      if (!usados.has(letra)) usados.set(letra, arquivo);
    }
  }
  for (const [letra, arquivo] of usados) {
    const ponto = letra.codePointAt(0);
    if (ponto < 0x20) continue;
    // Os sobrescritos fonéticos não existem na Literata e já usavam outra fonte.
    const latina = /[\p{Script=Latin}\p{P}\p{N}]/u.test(letra) && !(ponto >= 0x1d00 && ponto < 0x1e00);
    if (latina) assert.ok(noRecorte(ponto), `${letra} em ${arquivo} baixaria a fonte completa`);
    if (/\p{Script=Greek}/u.test(letra)) assert.ok(naCompleta(ponto), `${letra} em ${arquivo} ficaria sem a Literata`);
  }
});
