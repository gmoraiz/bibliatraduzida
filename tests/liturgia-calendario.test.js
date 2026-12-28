import assert from 'node:assert/strict';
import test from 'node:test';
import { readFileSync } from 'node:fs';
import { advento, calcularCalendario, pascoa } from '../scripts/liturgia/calendario.mjs';
import { transferenciasExtraordinarias } from '../shared/liturgia/excecoes.mjs';
import { santoral } from '../shared/liturgia/santoral.mjs';

function conferirChave(data, chave, ciclo = '') {
  const d = calcularCalendario(data);
  assert.equal(d.chave, chave, data);
  assert.equal(d.ciclo, ciclo, data);
  return d;
}

test('a data é civil e estrita, inclusive nos anos seculares e bissextos', () => {
  for (const invalida of [
    null, new Date(), '2050-2-27', '2050-02-27T12:00Z', '2027-02-29', '2100-02-29',
    '2050-04-31', '2050-01-00', '2050-13-01', '1969-12-31',
  ]) assert.throws(() => calcularCalendario(invalida), RangeError);
  for (const ano of [1969, 10000, '2026', 2026.1, NaN]) {
    assert.throws(() => pascoa(ano), RangeError);
    assert.throws(() => advento(ano), RangeError);
  }
  assert.equal(calcularCalendario('2000-02-29').diaSemana, 2);
  assert.equal(calcularCalendario('2028-02-29').diaSemana, 2);
});

test('Páscoa e Advento calculados nos dois extremos e na projeção para 2050', () => {
  // https://www.census.gov/data/software/x13as/genhol/easter-dates.html
  assert.equal(pascoa(2285), '2285-03-22');
  assert.equal(pascoa(2038), '2038-04-25');
  assert.equal(pascoa(2026), '2026-04-05');
  assert.equal(pascoa(2027), '2027-03-28');
  assert.equal(pascoa(2050), '2050-04-10');
  assert.equal(advento(2050), '2050-11-27');
  assert.equal(advento(2028), '2028-12-03');
  conferirChave('2050-02-27', 'quaresma.1.0', 'A');
  conferirChave('2050-04-03', 'quaresma.6.0', 'A');
  conferirChave('2050-04-09', 'quaresma.6.6', 'A');
  conferirChave('2050-04-10', 'pascoa.1.0');
  conferirChave('2050-05-22', 'ascensao', 'A');
  conferirChave('2050-05-29', 'pentecostes', 'A');
  conferirChave('2050-06-09', 'corpus-christi', 'A');
});

test('o ciclo dominical muda no Advento e a retomada do Tempo Comum recua a partir de Cristo Rei', () => {
  conferirChave('2026-02-17', 'comum.6.2', 'II');
  conferirChave('2026-02-18', 'quaresma.0.3');
  const maria = conferirChave('2026-05-25', 'mae-da-igreja');
  assert.equal(maria.chaveTemporal, 'comum.8.1');
  assert.equal(maria.cicloTemporal, 'II');
  conferirChave('2026-05-26', 'comum.8.2', 'II');
  conferirChave('2027-05-18', 'comum.7.2', 'I');
  conferirChave('2026-11-22', 'cristo-rei', 'A');
  conferirChave('2026-11-28', 'comum.34.6', 'II');
  conferirChave('2026-11-29', 'advento.1.0', 'B');
  conferirChave('2027-11-28', 'advento.1.0', 'C');
  conferirChave('2026-12-17', 'advento.12-17');
  conferirChave('2026-12-20', 'advento.4.0', 'B');
});

test('Brasil transfere solenidades e libera as datas de origem para o temporal', () => {
  conferirChave('2026-06-28', 'santos.06-29');
  conferirChave('2026-06-29', 'comum.13.1', 'II');
  conferirChave('2026-07-05', 'comum.14.0', 'A');
  conferirChave('2027-06-29', 'comum.13.2', 'I');
  conferirChave('2027-07-04', 'santos.06-29');
  conferirChave('2022-08-21', 'santos.08-15');
  conferirChave('2027-08-15', 'santos.08-15');
  conferirChave('2025-11-01', 'santos.11-01');
  conferirChave('2025-11-02', 'santos.11-02');
  conferirChave('2027-11-07', 'santos.11-01');
  conferirChave('2024-12-08', 'santos.12-08');
  conferirChave('2025-10-12', 'santos.10-12');
});

test('precedência de Cinzas, da Semana Santa, da Oitava e do Sagrado Coração', () => {
  conferirChave('2023-02-22', 'quaresma.0.3');
  conferirChave('2027-02-22', 'santos.02-22');
  conferirChave('2023-03-19', 'quaresma.4.0', 'A');
  conferirChave('2023-03-20', 'santos.03-19');
  conferirChave('2008-03-15', 'santos.03-19');
  conferirChave('2008-03-19', 'quaresma.6.3');
  conferirChave('2027-03-25', 'quaresma.6.4');
  conferirChave('2027-04-05', 'santos.03-25');
  conferirChave('2024-04-08', 'santos.03-25');
  conferirChave('2025-04-25', 'pascoa.1.5');
  assert.equal(conferirChave('2022-06-23', 'santos.06-24').previsaoTransferencia, undefined);
  conferirChave('2022-06-24', 'sagrado-coracao', 'C');
});

test('2038 projeta a Natividade de João Batista após Corpus Christi com ressalva explícita', () => {
  assert.equal(pascoa(2038), '2038-04-25');
  conferirChave('2038-06-24', 'corpus-christi', 'A');
  const transferida = conferirChave('2038-06-25', 'santos.06-24');
  assert.match(transferida.previsaoTransferencia, /Corpus Christi.*norma geral n\. 60/);
});

test('Natal, Epifania e Batismo seguem a posição do domingo no calendário brasileiro', () => {
  conferirChave('2022-12-25', 'natal.12-25');
  conferirChave('2022-12-30', 'sagrada-familia', 'A');
  conferirChave('2023-01-01', 'santos.01-01');
  conferirChave('2023-01-08', 'epifania');
  conferirChave('2023-01-09', 'batismo', 'A');
  conferirChave('2023-01-10', 'comum.1.2', 'I');
  conferirChave('2024-01-07', 'epifania');
  conferirChave('2024-01-08', 'batismo', 'B');
  conferirChave('2026-01-04', 'epifania');
  conferirChave('2026-01-05', 'epifania.1');
  conferirChave('2026-01-11', 'batismo', 'A');
  conferirChave('2026-12-27', 'sagrada-familia', 'B');
  conferirChave('2027-12-27', 'santos.12-27');
});

test('festas do Senhor aos domingos incluem a segunda leitura e memórias só substituem a série quando há próprio', () => {
  for (const [data, ref] of [
    ['2025-02-02', 'Hb 2,14-18'], ['2023-08-06', '2Pd 1,16-19'],
    ['2025-09-14', 'Fl 2,6-11'], ['2025-11-09', '1Cor 3,9c-11.16-17'],
  ]) assert.equal(calcularCalendario(data).segundaLeituraDominical, ref);
  assert.equal(calcularCalendario('2026-08-06').segundaLeituraDominical, undefined);
  conferirChave('2026-01-17', 'comum.1.6', 'II');
  conferirChave('2026-01-26', 'santos.01-26');
  conferirChave('2026-07-29', 'santos.07-29');
  conferirChave('2027-03-07', 'quaresma.4.0', 'B');
});

test('as diferenças frente às amostras são títulos atualizados ou uma celebração alternativa', () => {
  const diferentes = [];
  for (const ano of [2026, 2027]) {
    const arquivo = new URL('../shared/liturgia/fontes/br-' + ano + '.json', import.meta.url);
    const dias = JSON.parse(readFileSync(arquivo, 'utf8'));
    assert.equal(dias.length, 365);
    for (const d of dias) {
      const calculado = calcularCalendario(d.data);
      if (d.titulo !== calculado.titulo && !calculado.opcoes?.some(o => o.titulo === d.titulo))
        diferentes.push(calculado.id ?? calculado.chave);
    }
  }
  const atualizados = ['pascoa.2.0', 'santos.07-29', 'santos.10-12', 'santos.11-19'];
  assert.deepEqual(diferentes, [...atualizados, ...atualizados]);
  conferirChave('2026-06-13', 'imaculado-coracao');
});

test('decisões extraordinárias têm fonte e só alteram a ocorrência documentada', () => {
  for (const decisao of transferenciasExtraordinarias) {
    const { origem, destino, motivo, fonte } = decisao;
    assert.equal(origem.slice(0, 4), destino.slice(0, 4));
    assert.equal(santoral[origem.slice(5)].grau, 'solenidade');
    assert.ok(motivo);
    assert.match(fonte, /^https:\/\//);
    assert.deepEqual(calcularCalendario(destino).excecao, decisao);
    assert.notEqual(calcularCalendario(origem).chave, 'santos.' + origem.slice(5));
  }
  assert.ok(calcularCalendario('2022-06-23').excecao);
  assert.notEqual(calcularCalendario('2033-06-23').chave, 'santos.06-24');
  conferirChave('2033-06-24', 'sagrado-coracao', 'B');
  assert.match(conferirChave('2033-06-25', 'santos.06-24').previsaoTransferencia, /Sagrado Coração/);
});

test('celebrações móveis distinguem coincidência facultativa de precedência obrigatória', () => {
  for (const [data, outra] of [['2026-06-13', 'santos.06-13'], ['2027-06-05', 'santos.06-05'], ['2067-06-11', 'santos.06-11']]) {
    const { opcoes } = calcularCalendario(data);
    assert.deepEqual(opcoes.map(o => o.id), ['imaculado-coracao', outra, 'dia']);
    assert.deepEqual(opcoes.map(o => o.grau), ['facultativa', 'facultativa', 'feria']);
  }
  for (const [data, principal, consulta] of [
    ['2020-06-01', 'mae-da-igreja', 'santos.06-01'],
    ['2028-06-24', 'santos.06-24', 'imaculado-coracao'],
    ['2066-05-31', 'santos.05-31', 'mae-da-igreja'],
  ]) {
    const dia = conferirChave(data, principal);
    assert.equal(dia.opcoes[1].id, consulta);
    assert.equal(calcularCalendario(data, consulta).somenteConsulta, true);
    assert.ok(!dia.somenteConsulta);
  }
  assert.match(conferirChave('2050-04-17', 'pascoa.2.0', 'A').titulo, /Divina Misericórdia/);
});

test('facultativas respeitam o calendário do Brasil, os domingos e os dias privilegiados', () => {
  const titulo = data => calcularCalendario(data).opcoes?.[1].titulo;
  assert.match(titulo('2026-09-05'), /Teresa de Calcutá/);
  assert.match(titulo('2026-10-05'), /Benedito/);
  assert.match(titulo('2026-10-06'), /Faustina/);
  assert.match(titulo('2026-10-09'), /Newman/);
  assert.match(titulo('2027-09-05'), /Teresa de Calcutá/);
  assert.match(titulo('2026-02-27'), /Gregório de Narek/);
  for (const data of ['2027-09-05', '2026-02-27']) {
    const dia = calcularCalendario(data);
    assert.equal(dia.chave, dia.chaveTemporal);
    assert.equal(dia.opcoes[1].somenteConsulta, true);
  }
  assert.equal(titulo('2026-07-17'), undefined);
  assert.match(calcularCalendario('2026-07-17').memoriaEmRevisao, /Inácio/);
});
