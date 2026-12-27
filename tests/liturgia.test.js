import assert from 'node:assert/strict';
import test from 'node:test';
import {
  ajustes, ano, carregarAssinaturas, conferirCortes, cortes, localizar, recortar, resolver,
} from '../scripts/liturgia/cruzar.mjs';
import { prepararIndice } from '../scripts/liturgia/liturgia.mjs';
import { chave, interpretar } from '../scripts/liturgia/referencias.mjs';

const revisoes = carregarAssinaturas();
const dias = [2026, 2027].flatMap(y => ano(y, revisoes));
const blocos = dias.flatMap(d => Object.values(d.formularios).flat());
const dia = data => dias.find(d => d.data === data).formularios.dia;
const numeros = bloco => bloco.versiculos.map(v => v.versiculo);
const trecho = (b, i) => recortar(b.livro, b.versiculos.at(i));

test('os dois calendários cobrem as datas brasileiras sem misturar missas', () => {
  assert.equal(new Set(dias.map(d => d.data)).size, 730);
  assert.equal(blocos.length, 2414);
  assert.equal(dias.flatMap(d => d.ambo).length, 2356);
  assert.equal(dia('2026-06-28')[0].referencia, 'At 12,1-11');
  assert.equal(dia('2026-07-05')[0].referencia, 'Zc 9,9-10');
  for (const data of ['2026-04-04', '2027-03-27']) assert.equal(dia(data).length, 17);
  for (const d of dias.filter(d => d.data.endsWith('-12-25'))) {
    assert.deepEqual(Object.keys(d.formularios), ['vigilia', 'noite', 'aurora', 'dia']);
  }
  for (const d of dias) for (const lista of Object.values(d.formularios)) {
    assert.deepEqual(lista.map(b => b.ordem), lista.map((_, i) => i + 1));
  }
});

test('Sagrada Família usa a numeração de 1950 e para antes da segunda parte e da nota', () => {
  const [primeira, salmo, segunda, evangelho] = dia('2026-12-27');
  assert.deepEqual(numeros(primeira), [3, 4, 5, 6, 7, 14, 15, 16, 17]);
  assert.deepEqual(primeira.versiculos.filter(v => v.saltoAntes).map(v => v.versiculo), [14]);
  assert.equal(trecho(primeira, -1), 'e no esteio desta justiça te será edificada a tua casa,');
  assert.equal(salmo.versiculos[0].capitulo, 127);
  assert.match(trecho(salmo, 0), /^Bem-aventurados/);
  assert.deepEqual(salmo.versiculos.map(v => v.grupo), [1, 1, 2, 3, 3]);
  assert.equal(salmo.refrao, '(R. cf. 1)');
  assert.equal(segunda.referencia, 'Cl 3,12-21');
  assert.equal(evangelho.referencia, 'Lc 2,22-40');
});

test('a passagem muda de capítulo, de versículo ou de limite conforme a edição', () => {
  const atos = resolver('At 7,51-8,1a');
  assert.equal(atos.versiculos.at(-1).capitulo, 7);
  assert.equal(numeros(atos).at(-1), 59);
  assert.match(trecho(atos, -1), /Saulo/);
  assert.equal(resolver('At 8,1b-8').versiculos[0].capitulo, 8);
  assert.equal(numeros(resolver('Mc 4,35-41')).at(-1), 40);
  assert.equal(numeros(resolver('1Cor 15,20-27a')).at(-1), 26);
  assert.match(trecho(resolver('2Tm 4,6-8.17-18'), 2), /a sua vinda\.$/);
  assert.deepEqual(resolver('Ml 3,1-4.23-24').versiculos.slice(-2).map(v => [v.capitulo, v.versiculo]),
    [[4, 5], [4, 6]]);
  const dois = interpretar('Sl 41(42),2.3 e 42(43),3.4 (R. cf. Sl 41(42),3a)');
  assert.deepEqual(dois.trechos.map(t => t.salmo), [42, 42, 43, 43]);
  assert.equal(interpretar('Jd 17.20b-25').trechos[1].de[0], 1);
});

test('a mesma citação pode ter estrofes diferentes e um cabeçalho truncado não vira regra global', () => {
  const sl = 'Sl 145(146),7.8-9a.9bc-10';
  assert.equal(resolver(sl, '2026-02-01').versiculos[0].inicio, undefined);
  assert.ok(resolver(sl, '2026-11-12').versiculos[0].inicio > 0);
  const abril = dia('2026-04-25')[1];
  assert.equal(abril.referencia, 'Sl 88(89),2-3');
  assert.deepEqual(numeros(abril), [2, 3, 6, 7, 16, 17]);
  assert.equal(abril.refrao, '(R. cf. 2a)');
  assert.deepEqual(numeros(resolver(abril.referencia, '2026-01-01')), [2, 3]);
});

test('os ajustes e cortes acompanham a celebração em outros anos e nas transferências', () => {
  const marcos = 'Sl 88(89),2-3';
  assert.deepEqual(resolver(marcos, '2050-04-25'), resolver(marcos, '2026-04-25'));
  assert.deepEqual(numeros(resolver(marcos, '2025-04-25')), [2, 3]); // Oitava da Páscoa
  const joao = 'Sl 138(139),1-3.13-14ab.14c-15';
  assert.deepEqual(resolver(joao, '2038-06-25'), resolver(joao, '2026-06-24'));
  assert.notEqual(resolver(joao, '2038-06-24').destino, resolver(joao, '2038-06-25').destino);
  const salmo = 'Sl 24(25),4ab-5ab.6-7bc.8-9';
  assert.deepEqual(resolver(salmo, '2042-01-26'), resolver(salmo, '2027-01-24'));
});

test('cada restrição de ajuste ou corte encontra sua passagem no índice cíclico', () => {
  const { celebracoes } = prepararIndice();
  for (const regra of [...ajustes, ...cortes]) {
    assert.ok(!('datas' in regra));
    if (!regra.chaves) continue;
    assert.ok(regra.chaves.length && new Set(regra.chaves).size === regra.chaves.length);
    for (const id of regra.chaves) {
      const blocos = Object.values(celebracoes[id].formularios).flat();
      assert.ok(blocos.some(b => {
        if (b.livro !== regra.livro || (regra.referenciaBR && chave(b.referencia) !== chave(regra.referenciaBR))) return false;
        if (regra.destino) return b.destino === regra.destino;
        return b.versiculos.some(v => v.capitulo === regra.capitulo &&
          v.versiculo === regra.versiculo && v.parte === regra.parte);
      }), id);
    }
  }
});

test('partes descontínuas preservam a lacuna dentro do versículo', () => {
  const salmo = blocos.find(b => b.referencia.includes('24ac'));
  const partes = salmo.versiculos.filter(v => v.versiculo === 24);
  assert.deepEqual(partes.map(v => v.parte), ['a', 'c']);
  assert.ok(partes[0].fim < partes[1].inicio && partes[1].saltoAntes);
  const mc = resolver('Mc 12,28b-34');
  assert.deepEqual(numeros(mc).slice(0, 3), [28, 28, 29]);
  assert.equal(mc.versiculos[1].saltoAntes, true);
  assert.doesNotMatch(trecho(mc, 0) + trecho(mc, 1), /disputar/);
  const dt = resolver('Dt 8,2-3.14b-16a');
  assert.equal(dt.estado, 'ampliado');
  assert.equal(trecho(dt, 2), 'Não suceda que');
  assert.equal(dt.versiculos[3].saltoAntes, true);
  assert.match(trecho(dt, 3), /^te não lembres/);
});

test('as quatro exceções de agrupamento e corte prevalecem sobre a referência de destino', () => {
  for (const [ref, data, grupos] of [
    ['Dt 8,2-3.14b-16a', undefined, ['2 3', '12a 14b 15 16a']],
    ['Sl 148,1-2.11-13a.13c-14', undefined, ['1corpo 2', '11 12', '14corpo']],
    ['Sl 115(116B),12-13.15-16bc.17-18', '2026-04-02', ['12 13', '15 16a 16c', '', '17 18']],
    ['Sl 95(96),1.2a.3.4-5.7-8.9-10a.c', undefined, ['1b', '3', '4 5', '7 8', '9 10a 10c']],
  ]) {
    const blocos = grupos.map(() => []);
    for (const v of resolver(ref, data).versiculos) {
      blocos[v.grupo - 1].push(v.versiculo + (v.parte || ''));
    }
    assert.deepEqual(blocos.map(g => g.join(' ')), grupos, ref);
  }
});

test('uma parte desconhecida não gera corte arbitrário, duplicação nem substituição por outro livro', () => {
  const semLimite = resolver('Gn 1,1a.1b');
  assert.deepEqual(numeros(semLimite), [1]);
  assert.equal(semLimite.estado, 'ampliado');
  assert.deepEqual(semLimite.partesPendentes, ['1,1a', '1,1b']);
  assert.equal(resolver('Gn 1,999').estado, 'pendente');
  assert.equal(resolver('Gn 1,4-1').estado, 'pendente');
  const est = dia('2026-02-26')[0];
  assert.equal(est.estado, 'pendente');
  assert.deepEqual(est.versiculos, []);
  assert.equal(est.correspondenciasParciais[0].contexto1950, '14,1');
  assert.ok(est.lacunas.some(l => l.origem === '4,17hh'));
});

test('âncoras e assinaturas invalidam recortes obsoletos, ambíguos ou com HTML incompleto', () => {
  assert.deepEqual(conferirCortes(), revisoes);
  assert.throws(() => localizar('eco eco', { de: 'eco' }), /repetida/);
  assert.throws(() => localizar('um <em>dois</em>', { ate: 'dois' }), /marcação/);
  assert.throws(() => localizar('um dois', { de: 'dois', ate: 'um' }), /invertido/);
  const eclo = dia('2026-12-27')[0];
  const invalido = resolver(eclo.referencia, '2026-12-27', { ...revisoes, 'eclesiastico/3/17': 'antiga' });
  assert.equal(invalido.estado, 'pendente');
  assert.match(invalido.avisos[0], /alterada/);
  assert.throws(() => recortar(eclo.livro, { ...eclo.versiculos.at(-1), revisao: 'antiga' }), /desatualizado/);
});

test('cada bloco tem referências válidas ou uma lacuna documentada, sem sobreposição nem perda de partes', () => {
  for (const b of blocos) {
    assert.ok(b.livro, b.referencia);
    assert.ok(['numerico', 'conferido', 'ampliado', 'pendente', 'parcial'].includes(b.estado));
    if (b.estado === 'pendente' || b.estado === 'parcial') assert.ok(b.lacunas?.length, b.referencia);
    if (b.estado === 'pendente') assert.equal(b.versiculos.length, 0);
    else assert.ok(b.versiculos.length, b.referencia);
    assert.equal(Boolean(b.avisos.length), !['numerico', 'conferido'].includes(b.estado));
    assert.equal(b.partesPendentes?.length ?? 0, 0, b.referencia);
    if (b.estado !== 'numerico' || b.versiculos.some(v => v.parte)) assert.ok(b.fontes.length, b.referencia);
    for (const [i, v] of b.versiculos.entries()) {
      assert.ok(recortar(b.livro, v).trim(), b.referencia);
      if (v.parte) assert.equal(v.revisao, revisoes[[b.livro, v.capitulo, v.versiculo].join('/')]);
      for (const w of b.versiculos.slice(i + 1)) {
        if (w.capitulo === v.capitulo && w.versiculo === v.versiculo)
          assert.ok(v.fim <= w.inicio || w.fim <= v.inicio, b.referencia);
      }
    }
  }
});
