import assert from 'node:assert/strict';
import test from 'node:test';
import { calcularCalendario } from '../scripts/liturgia/calendario.mjs';
import { ano, pendencias, recortar } from '../scripts/liturgia/cruzar.mjs';
import { chaveLecionario, consultarData } from '../scripts/liturgia/lecionario.mjs';
import { gerarAno, obterLiturgia, prepararIndice } from '../scripts/liturgia/liturgia.mjs';

const dia = data => obterLiturgia(data).formularios.dia;
const evangelho = data => dia(data).at(-1).referencia;
const blocos = d => Object.values(d.formularios).flat();
const indice = JSON.parse(JSON.stringify(prepararIndice()));

test('o índice gerado preserva as fontes e os cortes de cada celebração e ciclo', () => {
  assert.equal(Object.keys(indice.celebracoes).length, 758);
  assert.equal(Object.keys(indice.segundas).length, 4);
  for (const [k, modelo] of Object.entries(indice.celebracoes)) {
    assert.equal(chaveLecionario(calcularCalendario(modelo.dataModelo)), k);
    assert.match(modelo.fonteModelo, /^https:\/\//);
    for (const b of blocos(modelo)) {
      assert.ok(b.livro, k + ' ' + b.referencia);
      assert.equal(b.partesPendentes?.length ?? 0, 0, k + ' ' + b.referencia);
      if (b.estado === 'pendente' || b.estado === 'parcial') {
        assert.ok(b.lacunas?.length, k + ' ' + b.referencia);
      }
      if (b.estado === 'pendente') {
        assert.ok(b.avisos.length, b.referencia);
        assert.equal(b.versiculos.length, 0);
      } else {
        assert.ok(b.versiculos.length, b.referencia);
        for (const v of b.versiculos) assert.ok(recortar(b.livro, v).trim(), b.referencia);
      }
    }
  }
  assert.throws(() => consultarData('2050-02-27', { celebracoes: {} }), /Formulário ausente/);
});

test('o índice preserva as ressalvas da fonte e distingue lacunas de mudanças de numeração', () => {
  const modelos = Object.values(indice.celebracoes);
  assert.equal(modelos.filter(m => m.conferenciaBrasilPendente).length, 7);
  const dias = gerarAno(2050);
  assert.deepEqual(dias.filter(d => d.conferenciaBrasilPendente).map(d => d.data),
    ['2050-06-26', '2050-08-14', '2050-10-30']);
  assert.deepEqual(pendencias(dias).map(b => [b.data, b.estado]),
    [['2050-03-03', 'pendente'], ['2050-06-09', 'ampliado']]);
  const [ester, salmo, evangelho] = consultarData('2050-03-03', indice).formularios.dia;
  assert.equal(ester.versiculos.length, 0);
  assert.equal(ester.lacunas[0].origem, '4,17p');
  assert.ok(salmo.versiculos.length && evangelho.versiculos.length);
  const joao = dia('2050-06-09').at(-1);
  assert.equal(joao.referencia, 'Jo 6,51-58');
  assert.equal(joao.versiculos.at(-1).versiculo, 59);
});

test('400 anos civis completos exercitam todas as entradas da tabela', () => {
  const usadas = new Set();
  for (let t = Date.UTC(2000, 0, 1); t < Date.UTC(2400, 0, 1); t += 86400000) {
    const data = new Date(t).toISOString().slice(0, 10);
    const id = chaveLecionario(calcularCalendario(data));
    assert.ok(indice.celebracoes[id]?.formularios.dia.length, data + ' ' + id);
    usadas.add(id);
  }
  assert.deepEqual(usadas, new Set(Object.keys(indice.celebracoes)));
});

test('as 730 datas originais preservam todos os formulários, trechos, cortes e avisos', () => {
  for (const y of [2026, 2027]) {
    const calculado = gerarAno(y);
    const publicado = ano(y);
    assert.equal(calculado.length, publicado.length);
    for (const [i, d] of publicado.entries()) {
      assert.equal(calculado[i].data, d.data);
      assert.deepEqual(calculado[i].formularios, d.formularios, d.data);
    }
  }
});

test('projeção de 2050 usa o formulário do ano A, preservando capítulos e 6a', () => {
  const data = '2050-02-27';
  const d = obterLiturgia(data);
  assert.equal(d.chaveLecionario, 'quaresma.1.0.A');
  assert.equal(d.dataModelo, '2026-02-22');
  const [gn, sl, rm, mt] = d.formularios.dia;
  assert.deepEqual(gn.versiculos.map(v => v.capitulo), [2, 2, 2, 3, 3, 3, 3, 3, 3, 3]);
  assert.deepEqual(gn.versiculos.map(v => v.versiculo), [7, 8, 9, 1, 2, 3, 4, 5, 6, 7]);
  assert.equal(sl.versiculos.find(v => v.versiculo === 6).parte, 'a');
  assert.equal(rm.referencia, 'Rm 5,12-19');
  assert.equal(mt.referencia, 'Mt 4,1-11');
  assert.equal(gerarAno(2050).length, 365);
  assert.equal(gerarAno(2028).length, 366);
  assert.throws(() => obterLiturgia('2050-02-29'), RangeError);
});

test('o índice para navegador e a resolução direta concordam, inclusive nos cortes por celebração', () => {
  for (const data of ['2025-11-09', '2028-08-06', '2034-01-07', '2050-02-27', '2050-04-09',
    '2050-04-10', '2050-06-09', '2050-12-25', '2050-12-30', '2100-03-01']) {
    assert.deepEqual(consultarData(data, indice), JSON.parse(JSON.stringify(obterLiturgia(data))), data);
  }
  assert.equal(dia('2050-04-09').length, 17);
  assert.deepEqual(Object.keys(obterLiturgia('2050-12-25').formularios), ['vigilia', 'noite', 'aurora', 'dia']);
  const marcos = dia('2050-04-25')[1];
  assert.deepEqual(marcos.versiculos.map(v => v.versiculo), [2, 3, 6, 7, 16, 17]);
});

test('variantes de dias úteis evitam repetir a leitura do domingo anterior', () => {
  assert.equal(dia('2025-12-01')[0].referencia, 'Is 4,2-6');
  assert.equal(dia('2027-11-29')[0].referencia, 'Is 2,1-5');
  assert.equal(evangelho('2028-04-03'), 'Jo 8,12-20');
  assert.equal(evangelho('2026-03-23'), 'Jo 8,1-11');
  assert.equal(evangelho('2026-04-27'), 'Jo 10,11-18');
  assert.equal(evangelho('2025-05-12'), 'Jo 10,1-10');
  assert.equal(evangelho('2026-08-03'), 'Mt 14,22-36');
  assert.equal(evangelho('2024-08-05'), 'Mt 14,13-21');
  assert.equal(evangelho('2011-08-02'), 'Mt 15,1-2.10-14');
  assert.equal(evangelho('2023-08-08'), 'Mt 14,22-36');
  assert.equal(evangelho('2029-08-07'), 'Mt 14,22-36');
});

test('festas do Senhor ajustam a segunda leitura sem modificar o modelo compartilhado', () => {
  for (const [dom, util, ref] of [
    ['2025-02-02', '2026-02-02', 'Hb 2,14-18'],
    ['2028-08-06', '2025-08-06', '2Pd 1,16-19'],
    ['2025-09-14', '2026-09-14', 'Fl 2,6-11'],
    ['2025-11-09', '2026-11-09', '1Cor 3,9c-11.16-17'],
  ]) {
    assert.equal(consultarData(dom, indice).formularios.dia[2].referencia, ref);
    assert.equal(consultarData(util, indice).formularios.dia.length, 3);
    assert.deepEqual(consultarData(dom, indice).formularios.dia.map(b => b.ordem), [1, 2, 3, 4]);
  }
  assert.equal(dia('2024-01-08').length, 3);
  assert.equal(dia('2050-12-30').length, 3);
  assert.equal(dia('2026-12-27').length, 4);
});
