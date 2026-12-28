import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { GET } from '../src/pages/liturgia/indice.json.js';
import { consultarData } from '../scripts/liturgia/lecionario.mjs';
import { capitulosDoBloco, dataLocal, dataValida, deslocarData, lerBloco, prepararCapitulo } from '../src/utils/liturgia.js';

const indice = await (await GET()).json();
const dia = data => consultarData(data, indice).formularios.dia;
const ler = (livro, n) => JSON.parse(readFileSync(`edicoes/figueiredo/${livro}/${n}.json`));
const carregar = (livro, numero) => prepararCapitulo(ler(livro, numero));

test('o dia civil vem do relógio local e o índice do site não contém transcrições', () => {
  assert.equal(dataLocal(new Date(2026, 0, 9, 23, 59)), '2026-01-09');
  assert.equal(dataLocal(new Date(2026, 0, 10, 0, 0)), '2026-01-10');
  assert.equal(Object.keys(indice.celebracoes).length, 848);
  for (const modelo of Object.values(indice.celebracoes)) assert.match(modelo.fonteModelo, /^https:\/\//);
  assert.doesNotMatch(JSON.stringify(indice), /"texto":/);
  assert.equal(consultarData('2050-06-26', indice).conferenciaBrasilPendente, true);
});

test('calendário aceita datas civis reais e rejeita dias inexistentes e parâmetros incompletos', () => {
  for (const data of ['1970-01-01', '2028-02-29', '9999-12-31']) {
    assert.equal(dataValida(data), true);
    assert.ok(dia(data).length);
  }
  for (const data of ['', 'hoje', '1969-12-31', '2026-02-29', '2026-04-31', '2027-13-01', '10000-01-01']) {
    assert.equal(dataValida(data), false);
  }
});

test('setas atravessam a virada do ano e fevereiro sem ultrapassar o calendário', () => {
  assert.equal(deslocarData('2026-12-31', 1), '2027-01-01');
  assert.equal(deslocarData('2027-01-01', -1), '2026-12-31');
  assert.equal(deslocarData('2027-03-01', -1), '2027-02-28');
  assert.equal(deslocarData('2028-03-01', -1), '2028-02-29');
  assert.equal(deslocarData('2028-02-29', 1), '2028-03-01');
  assert.equal(deslocarData('1970-01-01', -1), null);
  assert.equal(deslocarData('1969-12-31', 1), null);
  assert.equal(deslocarData('2027-02-29', 1), null);
  assert.equal(deslocarData('9999-12-31', 1), null);
});

test('a solenidade de São Pedro e São Paulo oferece duas missas e a segunda-feira seguinte tem uma', () => {
  const domingo = consultarData('2026-06-28', indice);
  assert.deepEqual(domingo.opcoes.map(o => o.id), ['dia', 'santos.06-28']);
  const irineu = consultarData('2026-06-28', indice, { celebracao: 'santos.06-28' });
  assert.deepEqual(Object.keys(irineu.formularios), ['dia']);
  assert.equal(irineu.formularios.dia[0].referencia, '2Tm 2,22b-26');
  assert.deepEqual(Object.keys(domingo.formularios), ['vigilia', 'dia']);
  assert.equal(domingo.formularios.vigilia[0].referencia, 'At 3,1-10');
  assert.equal(domingo.formularios.dia[0].referencia, 'At 12,1-11');
  const segunda = consultarData('2026-06-29', indice);
  assert.equal(segunda.opcoes, undefined);
  assert.deepEqual(Object.keys(segunda.formularios), ['dia']);
});

test('Sagrada Família preserva salto, limite, estrofes e notas dos trechos selecionados', async () => {
  const [primeira, salmo] = dia('2026-12-27');
  const linhas = await lerBloco(primeira, carregar);
  assert.deepEqual(linhas.map(l => l.versiculo), [3, 4, 5, 6, 7, 14, 15, 16, 17]);
  assert.deepEqual(linhas.filter(l => l.salto).map(l => l.versiculo), [14]);
  assert.match(linhas.at(-1).html, /te será edificada a tua casa,$/);
  const versos = await lerBloco(salmo, carregar);
  assert.equal(versos.filter(l => l.novaEstrofe).length, 3);
  assert.doesNotMatch(versos[0].html, /Cântico gradual|fn-toggle/);
  assert.match(versos[2].html, /NO RETIRO DE TUA CASA/);
  assert.match(versos[2].html, /COMO REBENTOS/);
  assert.match(versos[2].html, /href="\/figueiredo\/salmos\/127\/\?v=3"/);
});

test('uma versão anterior não recebe limites de outra redação', async () => {
  const capitulo = ler('eclesiastico', 3);
  capitulo.versiculos.find(v => v.n === 17).texto += ' ';
  const dados = prepararCapitulo(capitulo);
  const linhas = await lerBloco(dia('2026-12-27')[0], () => dados);
  assert.equal(linhas.at(-1).erro, 'revisao');
  assert.equal(linhas.at(-1).html, undefined);
  assert.ok(linhas.slice(0, -1).every(l => l.html));
});

test('as notas legadas de 1Sm 8,22a e 10,1a continuam disponíveis após o corte', async () => {
  for (const [data, rotulo] of [['2026-01-16', 'E O SENHOR DISSE'], ['2026-01-17', 'TE UNGIU']]) {
    const linhas = await lerBloco(dia(data)[0], carregar);
    assert.ok(linhas.at(-1).html.includes(rotulo));
  }
});

test('a tela resolve todos os trechos do índice e mantém os cinco pendentes sem texto', async () => {
  const capitulos = new Map();
  function abrir(livro, n) {
    const id = livro + '/' + n;
    if (!capitulos.has(id)) capitulos.set(id, carregar(livro, n));
    return capitulos.get(id);
  }
  const blocos = Object.values(indice.celebracoes).flatMap(d => Object.values(d.formularios).flat());
  blocos.push(...Object.values(indice.segundas).map(s => s.bloco));
  let pendentes = 0;
  for (const bloco of blocos) {
    const linhas = await lerBloco(bloco, abrir);
    assert.ok(linhas.every(l => l.html && !l.erro), bloco.referencia);
    assert.ok(capitulosDoBloco(bloco).size, bloco.referencia);
    if (!linhas.length) {
      pendentes++;
      assert.equal(bloco.estado, 'pendente');
    }
  }
  assert.equal(pendentes, 5);
});

test('uma falha de acesso mantém o outro capítulo e as âncoras da leitura', async () => {
  const evangelho = dia('2026-04-03').at(-1);
  assert.deepEqual([...capitulosDoBloco(evangelho)], [[18, 1], [19, 1]]);
  const dados = carregar('joao', 19);
  const linhas = await lerBloco(evangelho, (_, n) => n === 19 ? dados : null);
  assert.equal(linhas[0].erro, 'acesso');
  assert.ok(linhas.at(-1).html);
});

test('as setas de 1 João remetem ao primeiro versículo de cada capítulo no dia dos Santos Inocentes', async () => {
  const primeira = dia('2026-12-28')[0];
  const linhas = await lerBloco(primeira, carregar);
  assert.equal(primeira.livro, '1-joao');
  const destinos = linhas.filter(l => l.novoCapitulo).map(l => [l.capitulo, l.versiculo]);
  assert.deepEqual(destinos, [[1, 5], [2, 1]]);
  assert.deepEqual(destinos, [...capitulosDoBloco(primeira)]);
});

test('uma lacuna de Ester não autoriza buscar o capítulo 4 nem inventar um versículo', async () => {
  const bloco = dia('2050-03-03')[0];
  assert.deepEqual([...capitulosDoBloco(bloco)], [[14, null]]);
  assert.deepEqual(await lerBloco(bloco, assert.fail), []);
});

test('notas legadas usam a numeração integral e as âncoras preservam o número lógico', async () => {
  const dados = prepararCapitulo({
    versiculos: [{ n: 1, texto: 'Primeiro', nota: 'a' }],
    bis: { versiculos: [{ n: 1, texto: 'Segundo', nota: 'b' }] },
    notas: { a: { texto: 'Antes' }, b: { texto: 'Depois' } },
  });
  const bloco = { livro: 'salmos', ordem: 2, versiculos: [{ capitulo: 9, versiculo: 2 }] };
  const [{ html }] = await lerBloco(bloco, () => dados);
  assert.match(html, /\?v=2"[^>]*>1<\/a>/);
  assert.match(html, />\[2\]<\/button>/);
  assert.match(html, /Depois/);
  assert.doesNotMatch(html, /Antes|onVerseNumberClick/);
});
