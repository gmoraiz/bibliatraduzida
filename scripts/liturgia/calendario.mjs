// Calendário romano para o Brasil, com as escolhas do Lecionário nacional.
// Toda a aritmética usa dias civis inteiros para não depender de horário de verão.
// Referências: Normas universais sobre o ano litúrgico e o calendário, nn. 17–61,
// e Introdução ao Lecionário, nn. 66–71, 93–105.
// https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf
// https://www.cnbb.org.br/missal-romano-calendario-proprio-dos-santos-brasil/

const diaMs = 86400000;
const iso = dia => new Date(dia * diaMs).toISOString().slice(0, 10);
const diaSemana = dia => ((dia + 4) % 7 + 7) % 7;
const domingoAPartirDe = dia => dia + (7 - diaSemana(dia)) % 7;
const dataCivil = (ano, mes, dia) => Date.UTC(ano, mes - 1, dia) / diaMs;
const nomes = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado'];

export function validarAno(ano) {
  if (!Number.isInteger(ano) || ano < 1583 || ano > 9999)
    throw new RangeError('Use um ano gregoriano entre 1583 e 9999');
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

// Somente a celebração e a data de referência. As passagens vivem no Lecionário.
// Uma memória com leituras feriais mantém a chave do dia da semana.
const santos = {
  '01-01': 'Solenidade de Santa Maria, Mãe de Deus',
  '01-02': 'São Basílio Magno e São Gregório Nazianzeno, bispos e doutores',
  '01-17': 'Santo Antão, abade',
  '01-21': 'Santa Inês, virgem e mártir',
  '01-24': 'São Francisco de Sales, bispo e doutor da Igreja',
  '01-25': 'Festa da Conversão de São Paulo, apóstolo',
  '01-26': 'Santos Timóteo e Tito, bispos',
  '01-28': 'São Tomás de Aquino, presbítero e doutor',
  '01-31': 'São João Bosco, presbítero',
  '02-02': 'Festa da Apresentação do Senhor',
  '02-05': 'Santa Águeda, virgem e mártir',
  '02-06': 'São Paulo Miki e companheiros, mártires',
  '02-10': 'Santa Escolástica, virgem',
  '02-14': 'Santos Cirilo, monge, e Metódio, bispo',
  '02-22': 'Festa da Cátedra de São Pedro, apóstolo',
  '02-23': 'São Policarpo, bispo e mártir',
  '03-07': 'Santas Perpétua e Felicidade, mártires',
  '03-19': 'Solenidade de São José, Esposo da Virgem Maria',
  '03-25': 'Solenidade da Anunciação do Senhor',
  '04-07': 'São João Batista de La Salle, presbítero',
  '04-11': 'Santo Estanislau, bispo e mártir',
  '04-25': 'Festa de São Marcos, evangelista',
  '04-29': 'Santa Catarina de Sena, virgem e doutora da Igreja',
  '05-02': 'Santo Atanásio, bispo e doutor da Igreja',
  '05-03': 'Festa dos Santos Apóstolos Filipe e Tiago',
  '05-14': 'Festa de São Matias, apóstolo',
  '05-26': 'São Filipe Néri, presbítero',
  '05-31': 'Festa da Visitação de Nossa Senhora',
  '06-01': 'São Justino, mártir',
  '06-03': 'São Carlos Lwanga e companheiros, mártires',
  '06-05': 'São Bonifácio, bispo e mártir',
  '06-09': 'São José de Anchieta, presbítero',
  '06-11': 'São Barnabé, apóstolo',
  '06-13': 'Santo Antônio de Pádua, presbítero e doutor',
  '06-21': 'São Luís Gonzaga, religioso',
  '06-24': 'Solenidade do Nascimento de São João Batista',
  '06-28': 'Santo Irineu, bispo, mártir e doutor da Igreja',
  '06-29': 'Solenidade dos Santos Apóstolos Pedro e Paulo',
  '07-03': 'Festa de São Tomé, apóstolo',
  '07-09': 'Santa Paulina do Coração Agonizante de Jesus, virgem',
  '07-11': 'São Bento, abade, padroeiro da Europa',
  '07-15': 'São Boaventura, bispo e doutor da Igreja',
  '07-16': 'Festa de Nossa Senhora do Carmo',
  '07-22': 'Festa de Santa Maria Madalena',
  '07-25': 'Festa de São Tiago, apóstolo',
  '07-26': 'São Joaquim e Sant\'Ana, pais da Virgem Maria',
  '07-29': 'Santa Marta, Maria e Lázaro',
  '07-31': 'Santo Inácio de Loiola, presbítero',
  '08-01': 'Santo Afonso Maria de Ligório, bispo e doutor',
  '08-04': 'São João Maria Vianney, presbítero',
  '08-06': 'Festa da Transfiguração do Senhor',
  '08-08': 'São Domingos, presbítero',
  '08-10': 'Festa de São Lourenço, diácono e mártir',
  '08-11': 'Santa Clara, virgem',
  '08-13': 'Santa Dulce dos Pobres, virgem',
  '08-14': 'São Maximiliano Maria Kolbe, presbítero e mártir',
  '08-15': 'Solenidade da Assunção da Virgem Maria',
  '08-20': 'São Bernardo, abade e doutor',
  '08-21': 'São Pio X, papa',
  '08-22': 'Nossa Senhora Rainha',
  '08-23': 'Festa de Santa Rosa de Lima, virgem, padroeira da América Latina',
  '08-24': 'Festa de São Bartolomeu, apóstolo',
  '08-27': 'Santa Mônica',
  '08-28': 'Santo Agostinho, bispo e doutor',
  '08-29': 'Martírio de São João Batista',
  '09-03': 'São Gregório Magno, papa e doutor da Igreja',
  '09-08': 'Festa da Natividade de Nossa Senhora',
  '09-13': 'São João Crisóstomo, bispo e doutor da Igreja',
  '09-14': 'Festa da Exaltação da Santa Cruz',
  '09-15': 'Nossa Senhora das Dores',
  '09-16': 'Santos Cornélio, papa, e Cipriano, bispo, mártires',
  '09-20': 'Santos André Kim Taegon, presbítero, Paulo Chong Hasang e companheiros, mártires',
  '09-21': 'Festa de São Mateus, apóstolo e evangelista',
  '09-23': 'São Pio de Pietrelcina, presbítero',
  '09-27': 'São Vicente de Paulo, presbítero',
  '09-29': 'Festa dos Santos Arcanjos Miguel, Gabriel e Rafael',
  '09-30': 'São Jerônimo, presbítero e doutor da Igreja',
  '10-01': 'Santa Teresa do Menino Jesus, virgem e doutora',
  '10-02': 'Santos Anjos da Guarda',
  '10-03': 'Santos André de Soveral e Ambrósio Francisco Ferro, presbíteros, Mateus Moreira e companheiros, mártires',
  '10-04': 'São Francisco de Assis',
  '10-07': 'Nossa Senhora do Rosário',
  '10-12': 'Solenidade de Nossa Senhora Aparecida, Padroeira do Brasil',
  '10-15': 'Santa Teresa de Jesus (de Ávila), virgem e doutora',
  '10-17': 'Santo Inácio de Antioquia, bispo e mártir',
  '10-18': 'Festa de São Lucas, evangelista',
  '10-25': 'São Antônio de Sant\'Ana Galvão (Frei Galvão), presbítero',
  '10-28': 'Festa dos Santos Apóstolos Simão e Judas',
  '11-01': 'Solenidade de Todos os Santos',
  '11-02': 'Comemoração de Todos os Fiéis Defuntos',
  '11-04': 'São Carlos Borromeu, bispo',
  '11-09': 'Festa da Dedicação da Basílica de Latrão',
  '11-10': 'São Leão Magno, papa e doutor da Igreja',
  '11-11': 'São Martinho de Tours, bispo',
  '11-12': 'São Josafá, bispo e mártir',
  '11-17': 'Santa Isabel da Hungria, religiosa',
  '11-19': 'Santos Roque González, Afonso Rodríguez e João de Castillo, presbíteros e mártires',
  '11-21': 'Apresentação de Nossa Senhora',
  '11-22': 'Santa Cecília, virgem e mártir',
  '11-24': 'Santos André Dung-Lac, presbítero, e companheiros, mártires',
  '11-30': 'Festa de Santo André, apóstolo',
  '12-03': 'São Francisco Xavier, presbítero',
  '12-07': 'Santo Ambrósio, bispo e doutor da Igreja',
  '12-08': 'Solenidade da Imaculada Conceição da Virgem Maria',
  '12-12': 'Festa de Nossa Senhora de Guadalupe, Padroeira da América',
  '12-13': 'Santa Luzia, virgem e mártir',
  '12-14': 'São João da Cruz, presbítero e doutor da Igreja',
  '12-26': 'Festa de Santo Estêvão, primeiro mártir',
  '12-27': 'Festa de São João, apóstolo e evangelista',
  '12-28': 'Festa dos Santos Inocentes, mártires',
};
// A precedência independe da grafia do título. Para a escolha das leituras,
// Finados tem a mesma prioridade das solenidades do calendário geral.
const solenidadesEFinados = new Set([
  '01-01', '03-19', '03-25', '06-24', '06-29', '08-15', '10-12', '11-01', '11-02', '12-08',
]);
const festasSantos = new Set([
  '01-25', '02-22', '04-25', '05-03', '05-14', '05-31', '07-03', '07-16', '07-22', '07-25',
  '08-10', '08-23', '08-24', '09-08', '09-21', '09-29', '10-18', '10-28', '11-30',
  '12-12', '12-26', '12-27', '12-28',
]);
// Aos domingos, acrescenta-se a segunda leitura àquela de uma festa ferial.
// https://liturgia.cancaonova.com/pb/liturgia/apresentacao-senhor-festa-domingo/
// https://liturgia.cancaonova.com/pb/liturgia/transfiguracao-senhor-festa-domingo/
// https://arquisp.org.br/wp-content/uploads/2025/06/Ano-49C-51-EXALTACAO-DA-SANTA-CRUZ.pdf#page=2
// https://arquisp.org.br/wp-content/uploads/2025/07/Ano-49C-59-DEDICACAO-DA-BASILICA-DO-LATRAO.pdf#page=2
const festasSenhor = {
  '02-02': 'Hb 2,14-18', '08-06': '2Pd 1,16-19',
  '09-14': 'Fl 2,6-11', '11-09': '1Cor 3,9c-11.16-17',
};
const memoriasComProprios = new Set([
  '01-26', '06-11', '07-26', '07-29', '08-22', '08-29', '09-15', '10-02', '10-07', '11-21',
]);

// Transferências aplicadas à data de celebração, preservando o identificador
// da data original no santoral. A data desocupada volta a seguir o temporal.
function calendarioAnual(ano) {
  const dia = (mes, d) => dataCivil(ano, mes, d);
  const p = domingoPascal(ano);
  const epifania = domingoAPartirDe(dia(1, 2));
  const inicioAdvento = domingoAPartirDe(dia(11, 27));
  const jose = dia(3, 19);
  const anunciacao = dia(3, 25);
  const todos = dia(11, 1);
  let joaoBatista = dia(6, 24);
  // Na coincidência com o Sagrado Coração aplica-se a orientação especial de 2022.
  // https://www.cnbb.org.br/comissao-liturgia-indicacoes-sobre-calendario-liturgico-2022/
  if (joaoBatista === p + 68) joaoBatista--;
  // Em anos como 2038, Corpus Christi ocupa 24/06. Projetar o primeiro dia
  // livre seguinte, sujeito a determinação específica da Igreja para o ano.
  // https://www.cultodivino.va/content/dam/cultodivino/pdf/nota-ptrcetto/2025-01-23-Nota-Precetto-PT.pdf#page=1
  else if (joaoBatista === p + 60) joaoBatista++;
  const transferencias = new Map([
    // São José vai para o sábado anterior a Ramos se coincidir com a Semana
    // Santa. A Anunciação impedida vai para a segunda-feira após a Oitava.
    ['03-19', jose >= p - 7 ? p - 8 : jose + Number(diaSemana(jose) === 0)],
    ['03-25', anunciacao >= p - 7 && anunciacao <= p + 7 ? p + 8 :
      anunciacao + Number(diaSemana(anunciacao) === 0)],
    ['06-24', joaoBatista],
    // São Pedro e São Paulo entre 28/06 e 04/07. Assunção entre 15 e 21/08.
    // https://www.sagradafamiliataubate.com.br/lista_assuntos.php?assunto_id=45&nome_assunto=DIRET
    // https://www.cnbb.org.br/sugestoes-de-musica-para-a-solenidade-da-assuncao-de-nossa-senhora/
    ['06-29', domingoAPartirDe(dia(6, 28))],
    ['08-15', domingoAPartirDe(dia(8, 15))],
    // https://www.cnbb.org.br/dia-2-de-novembro-todos-os-santos-ou-fieis-defuntos/
    ['11-01', diaSemana(todos) === 6 ? todos : domingoAPartirDe(todos)],
  ]);
  return {
    p, epifania, inicioAdvento, transferencias,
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

function aplicarProprio(t, d, md, { transferencias, p }) {
  const domingo = t.diaSemana === 0;
  const origem = [...transferencias].find(([, data]) => data === d)?.[0] ??
    (transferencias.has(md) ? null : md);
  const titulo = santos[origem];
  const memoriaMovel = d === p + 50 || d === p + 69;
  const senhor = festasSenhor[origem];
  const privilegiado = d === p - 46 || (d >= p - 7 && d <= p + 7) ||
    (domingo && t.tempo !== 'comum') || ['trindade', 'corpus-christi', 'sagrado-coracao', 'cristo-rei', 'sagrada-familia'].includes(t.chave);
  // A Imaculada Conceição é celebrada no próprio dia mesmo no Advento.
  // https://www.cnbb.org.br/imaculada-conceicao-2o-domingo-advento/
  if (privilegiado && origem !== '12-08' && origem !== '01-01') return t;
  if (solenidadesEFinados.has(origem) || senhor || (festasSantos.has(origem) && !domingo)) {
    const ciclo = origem === '08-06' ? t.anoDominical : '';
    const aposCorpusChristi = origem === '06-24' && md === '06-25';
    return { ...t, titulo, chave: 'santos.' + origem, ciclo,
      ...(aposCorpusChristi ? {
        previsaoTransferencia: 'Corpus Christi ocupa 24 de junho. A Natividade de São João Batista foi projetada para o primeiro dia livre seguinte, conforme a norma geral n. 60, sujeita a orientação específica para este ano.',
      } : {}),
      ...(senhor && domingo ? { segundaLeituraDominical: senhor } : {}) };
  }
  if (memoriaMovel) {
    return { ...t, titulo: d === p + 50 ? 'Bem-aventurada Virgem Maria, Mãe da Igreja' :
      'Imaculado Coração da Bem-aventurada Virgem Maria',
      chave: d === p + 50 ? 'mae-da-igreja' : 'imaculado-coracao', ciclo: '' };
  }
  if (!titulo || domingo || t.tempo === 'quaresma' || md >= '12-17') return t;
  const proprio = memoriasComProprios.has(origem);
  return { ...t, titulo, ...(proprio ? { chave: 'santos.' + origem, ciclo: '' } : {}) };
}

// A chave descreve o formulário de leituras da celebração. As chaves temporais
// permitem comparar o formulário do próprio dos santos com o que teria sido
// lido sem a festa. O ciclo vazio identifica leituras anuais.
export function calcularCalendario(data) {
  if (typeof data !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(data))
    throw new RangeError('Data civil esperada no formato AAAA-MM-DD');
  const [ano, mes, dia] = data.split('-').map(Number);
  validarAno(ano);
  const d = dataCivil(ano, mes, dia);
  if (iso(d) !== data) throw new RangeError('Data civil inválida');
  const md = data.slice(5);
  const anoBR = calendarioAnual(ano);
  const t = temporal(d, md, ano, anoBR);
  return { data, ...aplicarProprio(t, d, md, anoBR) };
}
