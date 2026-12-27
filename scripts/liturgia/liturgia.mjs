import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { gravar } from './arquivos.mjs';
import { validarAno } from './calendario.mjs';
import { compilar } from './compilar.mjs';
import { carregarAssinaturas, indiceCSV, pendencias, resolver } from './cruzar.mjs';
import { consultarData } from './lecionario.mjs';

const tabela = compilar();
const revisoes = carregarAssinaturas();

// O recorte pertence à passagem usada como modelo, inclusive quando a mesma
// referência abreviada designa estrofes diferentes em duas celebrações.
// A data pesquisada determina o formulário, nunca a redação de um modelo.
function preparar(tipo, modelo) {
  const { dataModelo } = modelo;
  const bloco = ([tipo, ref]) => ({ tipo, ...resolver(ref, dataModelo, revisoes) });
  if (tipo === 'segundas') {
    return { fonte: modelo.fonte, bloco: bloco(['2ª leitura', modelo.referencia]) };
  }
  const formularios = {};
  const { grupos, ...origem } = modelo;
  for (const [nome, leituras] of Object.entries(grupos)) formularios[nome] = leituras.map(bloco);
  return { ...origem, formularios };
}

export function obterLiturgia(data) {
  return consultarData(data, tabela, preparar);
}

// Os índices para a web usam o mesmo algoritmo e as mesmas referências.
// Não incluem o texto bíblico nem precisam de arquivos anuais no navegador.
export function prepararIndice() {
  const indice = {};
  for (const [tipo, entradas] of Object.entries(tabela)) {
    indice[tipo] = Object.fromEntries(Object.entries(entradas).map(([k, v]) => [k, preparar(tipo, v)]));
  }
  return indice;
}

export function gerarAno(ano) {
  validarAno(ano);
  const fim = Date.UTC(ano + 1, 0, 1);
  const dias = [];
  for (let t = Date.UTC(ano, 0, 1); t < fim; t += 86400000) {
    dias.push(obterLiturgia(new Date(t).toISOString().slice(0, 10)));
  }
  return dias;
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const arg = process.argv[2];
  if (arg === '--indice') {
    gravar('indice-ciclico.json', JSON.stringify(prepararIndice()) + '\n');
  } else if (/^\d{4}$/.test(arg)) {
    const dias = gerarAno(Number(arg));
    const fila = pendencias(dias);
    const conferirNoBrasil = dias.filter(d => d.conferenciaBrasilPendente)
      .map(({ data, titulo, fonteModelo, fontesComplementares }) => ({ data, titulo, fonteModelo, fontesComplementares }));
    const transferencias = dias.filter(d => d.previsaoTransferencia)
      .map(({ data, titulo, previsaoTransferencia }) => ({ data, titulo, previsaoTransferencia }));
    gravar('calculado-' + arg + '.json', dias);
    gravar('calculado-' + arg + '.csv', indiceCSV(dias));
    gravar('ressalvas-' + arg + '.json', { blocos: fila, conferirNoBrasil, transferencias });
    console.log(dias.length + ' dias, ' + fila.length + ' blocos com ressalvas e ' +
      conferirNoBrasil.length + ' celebrações a conferir no Lecionário brasileiro.');
  } else if (arg) {
    console.log(JSON.stringify(obterLiturgia(arg), null, 2));
  } else {
    console.error('Use node scripts/liturgia/liturgia.mjs AAAA-MM-DD, AAAA ou --indice');
    process.exitCode = 1;
  }
}
