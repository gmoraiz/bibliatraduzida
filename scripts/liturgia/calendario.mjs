// Calendário romano para o Brasil, com as escolhas do Lecionário nacional.
// Toda a aritmética usa dias civis inteiros para não depender de horário de verão.
// Referências: Normas universais sobre o ano litúrgico e o calendário, nn. 17–61,
// e Introdução ao Lecionário, nn. 66–71, 93–105.
// https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf
// https://www.cnbb.org.br/missal-romano-calendario-proprio-dos-santos-brasil/

import { santoral } from '../../shared/liturgia/santoral.mjs';
import { transferenciasExtraordinarias } from '../../shared/liturgia/excecoes.mjs';

// Mysterii paschalis, de Paulo VI. O limite superior é o formato AAAA-MM-DD.
export const ANO_MINIMO = 1970;
export const ANO_MAXIMO = 9999;
const diaMs = 86400000;
const iso = dia => new Date(dia * diaMs).toISOString().slice(0, 10);
const diaSemana = dia => ((dia + 4) % 7 + 7) % 7;
const domingoAPartirDe = dia => dia + (7 - diaSemana(dia)) % 7;
const dataCivil = (ano, mes, dia) => Date.UTC(ano, mes - 1, dia) / diaMs;
const nomes = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'];

export function validarAno(ano) {
  if (!Number.isInteger(ano) || ano < ANO_MINIMO || ano > ANO_MAXIMO)
    throw new RangeError(`O calendário litúrgico abrange os anos de ${ANO_MINIMO} a ${ANO_MAXIMO}.`);
}

export function dataValida(data) {
  if (typeof data !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(data)) return false;
  const ano = Number(data.slice(0, 4));
  const instante = Date.parse(data);
  return ano >= ANO_MINIMO && ano <= ANO_MAXIMO && Number.isFinite(instante) &&
    new Date(instante).toISOString().startsWith(data);
}

export function deslocarData(data, dias) {
  if (!dataValida(data) || !Number.isInteger(dias)) return null;
  const dia = new Date(Date.parse(data) + dias * diaMs);
  return dia.getUTCFullYear() >= ANO_MINIMO && dia.getUTCFullYear() <= ANO_MAXIMO
    ? dia.toISOString().slice(0, 10) : null;
}

// Computus gregoriano de Meeus/Jones/Butcher, sem aproximações astronômicas.
// https://aa.usno.navy.mil/faq/easter
function domingoPascal(ano) {
  const f = Math.floor;
  const a = ano % 19;
  const b = f(ano / 100);
  const c = ano % 100;
  const g = f((b - f((b + 8) / 25) + 1) / 3);
  const h = (19 * a + b - f(b / 4) - g + 15) % 30;
  const l = (32 + 2 * (b % 4) + 2 * f(c / 4) - h - c % 4) % 7;
  const n = h + l - 7 * f((a + 11 * h + 22 * l) / 451) + 114;
  return dataCivil(ano, f(n / 31), n % 31 + 1);
}

export function pascoa(ano) {
  validarAno(ano);
  return iso(domingoPascal(ano));
}

export function advento(ano) {
  validarAno(ano);
  return iso(domingoAPartirDe(dataCivil(ano, 11, 27)));
}

// O mesmo calendário anual atende às consultas consecutivas e à exportação.
// O registro de exceções não interfere no cálculo dos demais anos.
let ultimoAno;
function calendarioAnual(ano) {
  if (ultimoAno?.ano !== ano) ultimoAno = montarAno(ano);
  return ultimoAno;
}

// Transferências aplicadas à data de celebração, preservando o identificador
// da data original no santoral. A data desocupada volta a seguir o temporal.
function montarAno(ano) {
  const dia = (mes, d) => dataCivil(ano, mes, d);
  const p = domingoPascal(ano);
  const epifania = domingoAPartirDe(dia(1, 2));
  const inicioAdvento = domingoAPartirDe(dia(11, 27));
  const jose = dia(3, 19);
  const anunciacao = dia(3, 25);
  const todos = dia(11, 1);
  const joaoBatista = dia(6, 24);
  const impedimento = joaoBatista === p + 60 ? 'Corpus Christi' :
    joaoBatista === p + 68 ? 'O Sagrado Coração de Jesus' : null;
  const transferencias = new Map([
    // São José vai para o sábado anterior a Ramos se coincidir com a Semana
    // Santa. A Anunciação impedida vai para a segunda-feira após a Oitava.
    ['03-19', jose >= p - 7 ? p - 8 : jose + Number(diaSemana(jose) === 0)],
    ['03-25', anunciacao >= p - 7 && anunciacao <= p + 7 ? p + 8 :
      anunciacao + Number(diaSemana(anunciacao) === 0)],
    // Nos dois casos o dia seguinte é sexta ou sábado, sem festa do Senhor.
    ['06-24', impedimento ? joaoBatista + 1 : joaoBatista],
    // São Pedro e São Paulo entre 28/06 e 04/07. Assunção entre 15 e 21/08.
    // https://www.sagradafamiliataubate.com.br/lista_assuntos.php?assunto_id=45&nome_assunto=DIRET
    // https://www.cnbb.org.br/sugestoes-de-musica-para-a-solenidade-da-assuncao-de-nossa-senhora/
    ['06-29', domingoAPartirDe(dia(6, 28))],
    ['08-15', domingoAPartirDe(dia(8, 15))],
    // https://www.cnbb.org.br/dia-2-de-novembro-todos-os-santos-ou-fieis-defuntos/
    ['11-01', diaSemana(todos) === 6 ? todos : domingoAPartirDe(todos)],
  ]);
  const excecoes = new Map();
  for (const decisao of transferenciasExtraordinarias) {
    if (!decisao.origem.startsWith(ano + '-')) continue;
    const origem = decisao.origem.slice(5);
    const destino = Date.parse(decisao.destino) / diaMs;
    transferencias.set(origem, destino);
    const original = Date.parse(decisao.origem) / diaMs;
    excecoes.set(destino, { decisao, outraData: original });
    if (decisao.inversaoLocal) excecoes.set(original, { decisao, outraData: destino });
  }
  const celebradas = new Map();
  for (const [origem, destino] of transferencias) {
    if (celebradas.has(destino)) throw new Error('Transferências conflitantes em ' + iso(destino));
    celebradas.set(destino, origem);
  }
  return {
    ano, p, epifania, inicioAdvento, transferencias, celebradas, excecoes, impedimento,
    batismo: epifania + (epifania >= dia(1, 7) ? 1 : 7),
    familia: diaSemana(dia(12, 25)) === 0 ? dia(12, 30) : domingoAPartirDe(dia(12, 26)),
  };
}

function temporal(d, md, ano, { p, epifania, inicioAdvento, batismo, familia }) {
  const ds = diaSemana(d);
  const domingo = ds === 0;
  const anoLiturgico = ano + Number(d >= inicioAdvento);
  const anoDominical = ['C', 'A', 'B'][anoLiturgico % 3];
  const anoFerial = anoLiturgico % 2 ? 'I' : 'II';
  const dia = nomes[ds];
  const dist = d - p;
  let tempo, semana, chave, titulo, ciclo = '';

  if (d <= batismo || md >= '12-25') {
    tempo = 'natal';
    semana = 1 + Math.floor((d - dataCivil(ano - Number(d <= batismo), 12, 25)) / 7);
    chave = 'natal.' + md;
    titulo = dia + ' do Tempo do Natal';
    if (md === '12-25') titulo = 'Solenidade da Natividade do Senhor';
    if (d === familia) {
      chave = 'sagrada-familia';
      titulo = 'Sagrada Família de Jesus, Maria e José';
      ciclo = anoDominical;
    } else if (d === epifania) {
      chave = 'epifania';
      titulo = 'Solenidade da Epifania do Senhor';
    } else if (d === batismo) {
      chave = 'batismo';
      titulo = 'Batismo do Senhor';
      ciclo = anoDominical;
    } else if (d > epifania && d < batismo) {
      chave = 'epifania.' + ds;
      titulo = dia + ' depois da Epifania';
    }
  } else if (d >= inicioAdvento) {
    tempo = 'advento';
    semana = 1 + Math.floor((d - inicioAdvento) / 7);
    if (!domingo && md >= '12-17') {
      chave = 'advento.' + md;
      titulo = dia + ', ' + md.slice(3) + ' de dezembro';
    }
  } else if (dist >= -46 && dist < 0) {
    tempo = 'quaresma';
    semana = 7 + Math.floor(dist / 7);
    if (dist === -46) titulo = 'Quarta-feira de Cinzas';
    else if (semana === 0) titulo = dia + ' depois das Cinzas';
    else if (semana === 6) {
      titulo = [
        'Domingo de Ramos da Paixão do Senhor',
        'Segunda-feira Santa', 'Terça-feira Santa', 'Quarta-feira Santa',
        'Quinta-feira Santa — Missa da Ceia do Senhor',
        'Sexta-feira Santa — Paixão do Senhor', 'Vigília Pascal',
      ][ds];
      if (domingo || ds === 6) ciclo = anoDominical;
    }
  } else if (dist >= 0 && dist <= 49) {
    tempo = 'pascoa';
    semana = 1 + Math.floor(dist / 7);
    if (dist === 0) titulo = 'Domingo de Páscoa da Ressurreição do Senhor';
    else if (dist < 7) titulo = dia + ' da Oitava de Páscoa';
    else if (dist === 7) {
      titulo = '2º Domingo da Páscoa ou da Divina Misericórdia';
      ciclo = anoDominical;
    }
    else if (dist === 42 || dist === 49) {
      chave = dist === 42 ? 'ascensao' : 'pentecostes';
      titulo = dist === 42 ? 'Ascensão do Senhor' : 'Pentecostes';
      ciclo = anoDominical;
    }
  } else {
    tempo = 'comum';
    // Após Pentecostes contamos de trás para frente a partir de Cristo Rei.
    // Se o Batismo for segunda-feira, a terça já é a terça da 1ª semana.
    semana = d < p ? 1 + Math.floor((d - batismo + diaSemana(batismo)) / 7)
      : 35 + Math.floor((d - inicioAdvento) / 7);
    ciclo = domingo ? anoDominical : anoFerial;
    if (dist === 56) {
      chave = 'trindade';
      titulo = 'Solenidade da Santíssima Trindade';
    } else if (dist === 60) {
      chave = 'corpus-christi';
      titulo = 'Solenidade do Santíssimo Corpo e Sangue de Cristo';
      ciclo = anoDominical;
    } else if (dist === 68) {
      chave = 'sagrado-coracao';
      titulo = 'Solenidade do Sagrado Coração de Jesus';
      ciclo = anoDominical;
    } else if (d === inicioAdvento - 7) {
      chave = 'cristo-rei';
      titulo = 'Solenidade de Nosso Senhor Jesus Cristo Rei do Universo';
    }
  }
  if (!titulo) {
    const periodo = { comum: 'do Tempo Comum', pascoa: 'da Páscoa', quaresma: 'da Quaresma', advento: 'do Advento' }[tempo];
    if (domingo) ciclo = anoDominical;
    titulo = domingo ? semana + 'º Domingo ' + periodo + ' — Ano ' + ciclo :
      dia + ' da ' + semana + 'ª semana ' + periodo;
  }
  if (!chave) chave = [tempo, semana, ds].join('.');
  return { tempo, semana, diaSemana: ds, anoDominical, anoFerial, titulo, chave, ciclo,
    chaveTemporal: chave, cicloTemporal: ciclo };
}

// Uma escolha explícita pode ter leituras sugeridas, mesmo quando a
// memória, celebrada em dia útil, normalmente acompanha a féria.
function opcaoDoSanto(md, santo, tempo) {
  const id = 'santos.' + md;
  const propria = santo.grau === 'festa' || santo.leiturasProprias;
  const ciclo = santo.consultaPascal && tempo === 'pascoa' ? 'pascoa' : '';
  return { id, titulo: santo.titulo, grau: santo.grau, chave: propria ? id : 'consulta.' + md, ciclo };
}

const memoriasMoveis = {
  50: { id: 'mae-da-igreja', chave: 'mae-da-igreja', ciclo: '', grau: 'memoria',
    titulo: 'Bem-aventurada Virgem Maria, Mãe da Igreja' },
  69: { id: 'imaculado-coracao', chave: 'imaculado-coracao', ciclo: '', grau: 'memoria',
    titulo: 'Imaculado Coração da Bem-aventurada Virgem Maria' },
};

function comOpcoes(t, principal, ...outras) {
  const feria = { id: 'dia', titulo: t.titulo, chave: t.chave, ciclo: t.ciclo, grau: 'feria' };
  const opcoes = principal ? [principal, ...outras, feria] : [feria, ...outras];
  return { ...t, ...opcoes[0], opcoes };
}

function aplicarProprio(t, d, md, anoBR) {
  const { celebradas, transferencias, impedimento, p } = anoBR;
  const domingo = t.diaSemana === 0;
  const origem = celebradas.get(d) ?? (transferencias.has(md) ? null : md);
  const santo = santoral[origem];
  const privilegiado = d === p - 46 || (d >= p - 7 && d <= p + 7) ||
    (domingo && t.tempo !== 'comum') || ['trindade', 'corpus-christi', 'sagrado-coracao', 'cristo-rei', 'sagrada-familia'].includes(t.chave);
  // A Imaculada Conceição é celebrada no próprio dia mesmo no Advento.
  // https://www.cnbb.org.br/imaculada-conceicao-2o-domingo-advento/
  if (privilegiado && origem !== '12-08' && origem !== '01-01') return t;
  const grau = santo?.grau;
  if (grau === 'solenidade' || grau === 'finados' || grau === 'festa-do-senhor' || (grau === 'festa' && !domingo)) {
    const ciclo = origem === '08-06' ? t.anoDominical : '';
    const resultado = { ...t, titulo: santo.titulo, chave: 'santos.' + origem, grau, ciclo };
    if (domingo && santo.segundaLeitura) resultado.segundaLeituraDominical = santo.segundaLeitura;
    if (origem === '06-24' && impedimento && !anoBR.excecoes.has(d)) {
      resultado.previsaoTransferencia = impedimento + ' ocupa 24 de junho. A Natividade de São João Batista foi projetada para o primeiro dia livre seguinte, conforme a norma geral n. 60, sujeita a orientação específica para este ano.';
    }
    return resultado;
  }

  // Notificação de 24/03/2018. A Mãe da Igreja prevalece sobre as outras
  // memórias. Solenidades e festas já foram resolvidas acima.
  if (d === p + 50) return { ...t, ...memoriasMoveis[50] };
  if (domingo || t.tempo === 'quaresma' || md >= '12-17') return t;
  const fixa = santo && opcaoDoSanto(origem, santo, t.tempo);
  if (d === p + 69) {
    const coracao = memoriasMoveis[69];
    // Prot. 2671/98/L. Na coincidência de duas memórias obrigatórias
    // ambas se tornam facultativas, e também se pode celebrar a féria.
    if (grau === 'memoria') return comOpcoes(t, { ...coracao, grau: 'facultativa' }, { ...fixa, grau: 'facultativa' });
    return { ...t, ...coracao };
  }
  if (!fixa) return t;
  if (grau === 'a-confirmar') return { ...t, memoriaEmRevisao: santo.titulo };
  if (grau === 'facultativa') return comOpcoes(t, null, fixa);
  if (santo.leiturasProprias) return { ...t, ...fixa };
  return { ...t, id: fixa.id, titulo: fixa.titulo, grau };
}

function celebracaoNacional(d, anoBR, md = iso(d).slice(5)) {
  const t = temporal(d, md, anoBR.ano, anoBR);
  return aplicarProprio(t, d, md, anoBR);
}

// Consultar o dia civil original depois de resolver as transferências.
// Uma solenidade transferida pode ter ocupado a data de outra festa.
// Não reintroduzir a solenidade na data que ficou livre.
function incluirConsultas(dia, md, distanciaPascoa) {
  const santo = santoral[md];
  const extras = [];
  if (santo && ['memoria', 'facultativa', 'festa'].includes(santo.grau)) {
    const opcao = opcaoDoSanto(md, santo, dia.tempo);
    if (opcao.id !== dia.id && opcao.id !== dia.chave && !dia.opcoes?.some(o => o.id === opcao.id)) {
      if (santo.solenidadeLocal && dia.chave.startsWith('comum.') && dia.diaSemana === 0) {
        opcao.chave = 'local.' + md;
        opcao.grau = 'solenidade';
        opcao.ambito = 'Solenidade onde é padroeiro principal ou titular da igreja';
      }
      extras.push(opcao);
    }
  }
  const movel = memoriasMoveis[distanciaPascoa];
  if (movel && dia.chave !== movel.chave) extras.push(movel);
  if (!extras.length) return dia;
  const { id = 'dia', titulo, chave, ciclo, grau } = dia;
  const opcoes = dia.opcoes ?? [{ id, titulo, chave, ciclo, ...(grau && { grau }) }];
  return { ...dia, id, opcoes: [...opcoes, ...extras.map(o => ({ ...o, somenteConsulta: true }))] };
}

// A inversão troca os formulários das duas solenidades, sem trocar a
// data civil, o dia da semana ou a precedência dos demais dias.
function decidirExcecao(dia, { decisao, outraData }, anoBR) {
  const excecao = { ...decisao };
  if (!decisao.inversaoLocal) return { ...dia, excecao };
  const local = celebracaoNacional(outraData, anoBR);
  const opcao = ({ titulo, chave, ciclo }, ambito) => ({
    id: chave, titulo, chave, ciclo, grau: 'solenidade', ambito,
  });
  const opcoes = [opcao(dia, 'Calendário nacional'), opcao(local, decisao.inversaoLocal.condicao)];
  return { ...dia, ...opcoes[0], opcoes, excecao };
}

// A chave descreve o formulário de leituras. Só uma das alternativas
// efetivamente disponíveis nesta data pode substituir a seleção principal.
export function calcularCalendario(data, celebracao) {
  if (!dataValida(data)) throw new RangeError('Data civil inválida ou fora do calendário — ' + data);
  const d = Date.parse(data) / diaMs;
  const ano = Number(data.slice(0, 4));
  const anoBR = calendarioAnual(ano);
  const md = data.slice(5);
  const nacional = celebracaoNacional(d, anoBR, md);
  const decisao = anoBR.excecoes.get(d);
  const dia = incluirConsultas(decisao ? decidirExcecao(nacional, decisao, anoBR) : nacional, md, d - anoBR.p);
  if (!celebracao) return { data, ...dia };
  const opcao = dia.opcoes?.find(o => o.id === celebracao);
  if (!opcao) throw new RangeError('Celebração indisponível nesta data');
  if (opcao.somenteConsulta) {
    const { segundaLeituraDominical, previsaoTransferencia, ambito, ...contexto } = dia;
    return { data, ...contexto, ...opcao };
  }
  return { data, ...dia, ...opcao };
}
