// Catálogo offline do Android. O APK contém as mesmas referências da web,
// sem copiar os versículos e sem executar JavaScript no aparelho.
import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { ANO_MINIMO, ANO_MAXIMO, pascoa } from '../../../scripts/liturgia/calendario.mjs';
import { consultarData } from '../../../scripts/liturgia/lecionario.mjs';
import { prepararIndice } from '../../../scripts/liturgia/liturgia.mjs';
import { transferenciasExtraordinarias } from '../../../shared/liturgia/excecoes.mjs';

const pasta = join(process.argv[2], 'liturgia');
mkdirSync(join(pasta, 'dias'), { recursive: true });
mkdirSync(join(pasta, 'leituras'), { recursive: true });
const indice = prepararIndice();

// Com a mesma Páscoa e o mesmo número de dias, os dias da semana coincidem.
// A divisão por seis preserva os dois ciclos (A/B/C e I/II). Uma determinação
// extraordinária sempre ganha calendário próprio, como a de 2022.
const excecoes = new Set(transferenciasExtraordinarias.map(t => Number(t.origem.slice(0, 4))));
const modelos = new Map();
const anos = [];
for (let ano = ANO_MINIMO; ano <= ANO_MAXIMO; ano++) {
  const bissexto = new Date(Date.UTC(ano, 1, 29)).getUTCMonth() === 1;
  const chave = excecoes.has(ano) ? ano : [pascoa(ano).slice(5), bissexto, ano % 6].join('/');
  if (!modelos.has(chave)) modelos.set(chave, { ano, id: modelos.size });
  anos.push(modelos.get(chave).id);
}
writeFileSync(join(pasta, 'anos.json'), JSON.stringify(anos));

// Guardar cada conjunto de leituras uma única vez, já com os ajustes
// dominicais e a ordem dos blocos aplicados pelo próprio Lecionário.
const leituras = new Map();
const cadernos = [];
function resumo(dia) {
  const { titulo, chave, id, anoDominical, grau, ambito, somenteConsulta, selecao,
    conferenciaBrasilPendente, memoriaEmRevisao, previsaoTransferencia, formularios } = dia;
  const texto = JSON.stringify(formularios);
  if (!leituras.has(texto)) {
    if (leituras.size % 32 === 0) cadernos.push([]);
    const caderno = cadernos[cadernos.length - 1];
    leituras.set(texto, { arquivo: cadernos.length - 1, linha: caderno.length });
    caderno.push(texto);
  }
  return { titulo, chave, id, anoDominical, grau, ambito, somenteConsulta, selecao,
    conferenciaBrasilPendente, memoriaEmRevisao, previsaoTransferencia,
    fonte: somenteConsulta || selecao ? dia.fonteModelo : undefined, leituras: leituras.get(texto) };
}

// Os títulos ficam separados dos formulários para a abertura do aplicativo.
const dias = new Map();
for (const { ano, id } of modelos.values()) {
  for (let t = Date.UTC(ano, 0, 1); t < Date.UTC(ano + 1, 0, 1); t += 86400000) {
    const data = new Date(t).toISOString().slice(0, 10);
    const chave = data.slice(5);
    const dia = consultarData(data, indice);
    const opcoes = [resumo(dia)];
    for (const opcao of dia.opcoes?.slice(1) ?? []) {
      opcoes.push(resumo(consultarData(data, indice, { celebracao: opcao.id })));
    }
    if (!dias.has(chave)) dias.set(chave, { modelos: [], opcoes: new Map() });
    const tabela = dias.get(chave);
    const texto = JSON.stringify(opcoes);
    if (!tabela.opcoes.has(texto)) tabela.opcoes.set(texto, tabela.opcoes.size);
    tabela.modelos[id] = tabela.opcoes.get(texto);
  }
}
// Em vez de criar mais de mil arquivos no APK, agrupar por mês e em
// cadernos de até 32 formulários. Só a linha consultada precisa de parse.
const meses = {};
for (const [chave, { modelos, opcoes }] of dias) {
  const [mes, dia] = chave.split('-');
  if (!meses[mes]) meses[mes] = [];
  meses[mes][Number(dia) - 1] = JSON.stringify({
    modelos, opcoes: Array.from(opcoes.keys(), texto => JSON.parse(texto)),
  });
}
for (const [mes, linhas] of Object.entries(meses)) {
  writeFileSync(join(pasta, 'dias', mes + '.jsonl'), linhas.join('\n'));
}
for (const [numero, linhas] of cadernos.entries()) {
  writeFileSync(join(pasta, 'leituras', numero + '.jsonl'), linhas.join('\n'));
}
