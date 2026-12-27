import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { mapPsalm, mapPsalmRange } from '../scripts/liturgia/salmos.mjs';
import { chave, interpretar } from '../scripts/liturgia/referencias.mjs';
import { resolver, resolverPorChave } from '../scripts/liturgia/cruzar.mjs';
import { readingVerses } from '../src/utils/render.js';

function readPsalm(chapter) {
  const path = new URL(`../edicoes/figueiredo/salmos/${chapter}.json`, import.meta.url);
  return readingVerses(JSON.parse(readFileSync(path, 'utf8'))).filter(item => item.n > 0);
}

test('o número hebraico dá a âncora de 1950, inclusive em seções e salmos partidos', () => {
  const cases = [
    [9, 21, 9, 21], [10, 1, 9, 22], [10, 18, 9, 39], [11, 4, 10, 5],
    [19, 8, 18, 8], [113, 9, 112, 9], [114, 8, 113, 8], [115, 3, 113, 11],
    [116, 9, 114, 9], [116, 10, 115, 10], [117, 1, 116, 1],
    [119, 176, 118, 176], [128, 1, 127, 1], [146, 10, 145, 10],
    [147, 11, 146, 11], [147, 12, 147, 12], [148, 1, 148, 1], [150, 6, 150, 6],
  ];
  for (const [ps, n, chapter, verse] of cases) {
    assert.deepEqual(mapPsalm(ps, n), { chapter, verse }, `${ps},${n}`);
  }
  assert.equal(readPsalm(9).find(v => v.n === 22).numeroImpresso, 1);
  assert.equal(readPsalm(113).find(v => v.n === 9).numeroImpresso, 1);
});

test('intervalos atravessam arquivos, reúnem versos e respeitam limites internos', () => {
  const cases = [
    [116, 8, 12, 114, 8, 115, 12], [147, 11, 12, 146, 11, 147, 12],
    [2, 12, 12, 2, 12, 2, 13], [4, 9, 9, 4, 9, 4, 10],
    [16, 10, 11, 15, 10, 15, 10], [44, 22, 25, 43, 22, 43, 24],
    [56, 11, 14, 55, 11, 55, 13], [115, 1, 2, 113, 9, 113, 10],
  ];
  for (const [ps, a, b, c1, v1, c2, v2] of cases) {
    assert.deepEqual(mapPsalmRange(ps, a, b), {
      start: { chapter: c1, verse: v1 }, end: { chapter: c2, verse: v2 },
    }, `${ps},${a}-${b}`);
  }
  for (const [ps, verse] of [[2, 12], [4, 9], [16, 10], [16, 11], [44, 23], [56, 12], [115, 1]]) {
    assert.equal(mapPsalm(ps, verse), null);
  }
  assert.equal(mapPsalmRange(16, 9, 10), null);
  assert.equal(mapPsalmRange(44, 23, 25), null);
});

test('um valor inválido não transborda para outro salmo ou para uma epígrafe', () => {
  const cases = [[0, 1], [151, 1], [1, 0], [1, -1], [1.5, 2], [10, 1.1], [9, 22],
    [10, 19], [114, 9], [115, 19], [116, 20], [147, 21], ['1', 1], [1, '1a']];
  for (const [ps, n] of cases) assert.equal(mapPsalm(ps, n), null);
  assert.equal(mapPsalmRange(24, 5, 2), null);
});

test('todos os limites possíveis na numeração de origem apontam para números lógicos existentes', () => {
  const available = new Set();
  for (let chapter = 1; chapter <= 150; chapter++) {
    for (const { n } of readPsalm(chapter)) available.add(`${chapter}/${n}`);
  }
  let count = 0;
  for (let ps = 1; ps <= 150; ps++) {
    let max = 0;
    for (let from = 1; from <= 176; from++) {
      for (let to = from; to <= 176; to++) {
        const range = mapPsalmRange(ps, from, to);
        if (!range) continue;
        max = Math.max(max, to);
        const { start, end } = range;
        assert.ok(available.has(`${start.chapter}/${start.verse}`));
        assert.ok(available.has(`${end.chapter}/${end.verse}`));
        assert.ok(start.chapter < end.chapter || (start.chapter === end.chapter && start.verse <= end.verse));
      }
    }
    assert.ok(max > 0 && mapPsalmRange(ps, 1, max));
    count += max;
  }
  assert.equal(count, 2527);
});

function readData(name) {
  return JSON.parse(readFileSync(new URL(`../shared/liturgia/${name}.json`, import.meta.url), 'utf8'));
}

test('os limites dos cortes são literais, únicos e ordenados em Figueiredo 1950', () => {
  const cuts = [
    ...readData('cortes-salmos'),
    ...readData('ajustes-salmos').flatMap(item => item.cortes),
    ...readData('cortes-iniciais'),
    ...readData('ajustes-iniciais').flatMap(item => item.cortes),
  ];
  for (const { capitulo, versiculo, parte, de, ate } of cuts) {
    const id = `Sl ${capitulo},${versiculo}${parte}`;
    const { texto } = readPsalm(capitulo).find(v => v.n === versiculo);
    assert.ok(de || ate, id);
    for (const marker of [de, ate].filter(Boolean)) {
      assert.equal(marker.trim(), marker, id);
      assert.equal(texto.split(marker).length, 2, id);
    }
    if (de && ate) assert.ok(texto.indexOf(de) < texto.indexOf(ate), id);
  }
});

test('citações incompletas só ganham a continuação documentada nas respectivas celebrações', () => {
  for (const { referenciaBR, destino, chaves } of readData('ajustes-iniciais')) {
    const result = resolverPorChave(referenciaBR, chaves?.[0]);
    assert.equal(result.destino, destino, referenciaBR);
    assert.equal(result.estado, 'conferido', referenciaBR);
    assert.deepEqual(result.partesPendentes, []);
    if (chaves) assert.notEqual(resolver(referenciaBR).destino, destino);
  }
  const stephen = resolver('Sl 30(31),3c', '2026-12-26');
  assert.deepEqual(stephen.versiculos.map(v => v.versiculo), [3, 4, 6, 8, 16, 17]);
});

test('a mesma parte de um verso depende da estrofe brasileira', () => {
  const short = resolver('Sl 21(22),26b-27.28-30a.31-32', '2026-11-03');
  const full = resolver('Sl 21(22),26b-27.28.30.31-32', '2027-04-25');
  assert.equal(short.versiculos[0].parte, 'b');
  assert.ok(short.versiculos[0].inicio > 0);
  assert.equal(full.versiculos[0].versiculo, 26);
  assert.equal(full.versiculos[0].inicio, undefined);
});

test('os ajustes preservam estrofes e identificam cada recorte na linha de destino', () => {
  for (const { referenciaBR, destino, cortes } of readData('ajustes-salmos')) {
    const source = interpretar(referenciaBR).trechos;
    const { trechos } = interpretar(destino);
    assert.deepEqual(trechos.map(t => t.grupo), source.map(t => t.grupo), chave(referenciaBR));
    const grupos = resolver(referenciaBR).versiculos.map(v => v.grupo);
    assert.deepEqual([...new Set(grupos)], [...new Set(trechos.map(t => t.grupo))], destino);
    for (const [capitulo, versiculo, parte] of trechos.flatMap(t => [t.de, t.ate])) {
      assert.ok(readPsalm(capitulo).some(v => v.n === versiculo), destino);
      if (parte) {
        const found = cortes.filter(c =>
          c.capitulo === capitulo && c.versiculo === versiculo && c.parte === parte);
        assert.equal(found.length, 1, destino);
      }
    }
  }
});
