import { calcularCalendario, deslocarData } from './calendario.mjs';

// Algumas férias mudam por causa da passagem já proclamada no domingo.
// A chave expõe apenas os ciclos que efetivamente alteram o formulário.
export function chaveLecionario({ chave, ciclo, anoDominical, data }) {
  let sufixo = ciclo;
  if (chave === 'advento.1.1' || chave === 'pascoa.4.1') {
    if (anoDominical === 'A') sufixo = 'A';
  } else if (chave === 'quaresma.5.1' && anoDominical === 'C') {
    sufixo = 'C';
  } else if (anoDominical === 'A' && ['comum.18.1', 'comum.18.2'].includes(chave)) {
    // Mt 14,13-21 adianta a sequência apenas se o domingo e os dias
    // anteriores desta semana mantiveram seus respectivos formulários.
    const ds = chave === 'comum.18.1' ? 1 : 2;
    const anterior = n => calcularCalendario(deslocarData(data, n - ds)).chave;
    if (anterior(0) === 'comum.18.0' && (ds === 1 || anterior(1) === 'comum.18.1')) sufixo += '.A';
  }
  return [chave, sufixo].filter(Boolean).join('.');
}

// Formulários preparados uma única vez podem ser consultados no navegador
// sem calendário anual, acesso ao disco ou chamada a um serviço externo.
export function consultarData(data, indice, { celebracao, preparar = (_, modelo) => modelo } = {}) {
  const calendario = calcularCalendario(data, celebracao);
  const id = chaveLecionario(calendario);
  if (!indice.celebracoes[id]) throw new Error('Formulário ausente no Lecionário — ' + id);
  const base = preparar('celebracoes', indice.celebracoes[id], id);
  const { chave, diaSemana, segundaLeituraDominical } = calendario;
  const formularios = { ...base.formularios };
  let fonteSegunda;
  if (segundaLeituraDominical) {
    const extra = indice.segundas[chave] && preparar('segundas', indice.segundas[chave], chave);
    if (!extra || extra.bloco.referencia !== segundaLeituraDominical)
      throw new Error('Segunda leitura dominical ausente — ' + chave);
    fonteSegunda = extra.fonte;
    const blocos = formularios.dia.slice();
    blocos.splice(2, 0, extra.bloco);
    formularios.dia = blocos;
  } else if (diaSemana !== 0 && ['batismo', 'sagrada-familia'].includes(chave)) {
    formularios.dia = formularios.dia.filter(b => b.tipo !== '2ª leitura');
  }
  for (const [nome, blocos] of Object.entries(formularios)) {
    formularios[nome] = blocos.map((bloco, i) => ({ ...bloco, ordem: i + 1 }));
  }
  return { ...calendario, chaveLecionario: id, ...base, ...(fonteSegunda ? { fonteSegunda } : {}), formularios };
}
