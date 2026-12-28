// Seleções para leitura pessoal, separadas das amostras do calendário brasileiro.
// A data é a do cadastro brasileiro, mesmo quando difere da fonte estrangeira.
// O índice de Felix Just identifica os textos sugeridos no Lecionário romano
// dos EUA. Usamos somente as referências, com numeração litúrgica dos salmos.
const elenco = 'https://www.catholic-resources.org/Lectionary/2002USL-Sanctoral.htm';
const snl = 'https://liturgia.pt/leccionarios/santoral/';
const indicada = (primeira, salmo, evangelho) => ({
  selecao: 'Leituras sugeridas · Lecionário dos EUA', fonteModelo: elenco, leituras: [primeira, salmo, evangelho],
});
// Usar a seção “Santoral” da paróquia, separada das leituras do dia.
const santoralBR = (data, ...leituras) => ({
  selecao: 'Leituras do Santoral', fonteModelo: 'https://paroquiadatrindade.com/liturgia/?h=' + data, leituras,
});
const comum = (nome, pdf) => (primeira, salmo, evangelho) => ({
  selecao: 'Comum ' + nome, fonteModelo: snl + pdf, leituras: [primeira, salmo, evangelho],
});
const pastores = comum('dos Pastores', '7_16_Pastores.pdf');
const santos = comum('dos Santos e das Santas', '7_19_Santos.pdf');
const martires = comum('dos Mártires', '7_15_Martires.pdf');
const virgens = comum('das Virgens', '7_18_Virgens.pdf');
const doutores = comum('dos Doutores da Igreja', '7_17_Doutores.pdf');

const sl1 = 'Sl 1,1-2.3.4 e 6';
const sl15 = 'Sl 15(16),1-2a e 5.7-8.11';
const sl22 = 'Sl 22(23),1-3a.4.5.6';
const sl30 = 'Sl 30(31),3cd-4.6 e 8ab.16bc e 17';
const sl33 = 'Sl 33(34),2-3.4-5.6-7.8-9';
const sl36 = 'Sl 36(37),3-4.5-6.30-31';
const sl44 = 'Sl 44(45),11-12.14-15.16-17';
const sl88 = 'Sl 88(89),2-3.4-5.21-22.25 e 27';
const sl95 = 'Sl 95(96),1-2a.2b-3.7-8a.10';
const sl102 = 'Sl 102(103),1-2.3-4.8-9.13-14.17-18a';
const sl111 = 'Sl 111(112),1-2.3-4.5-6.7-8.9';
const sl116 = 'Sl 116(117),1.2';
const sl118 = 'Sl 118(119),9-10.11-12.13-14';
const sl123 = 'Sl 123(124),2-3.4-5.7b-8';
const sl125 = 'Sl 125(126),1-2ab.2cd-3.4-5.6';
const sl130 = 'Sl 130(131),1.2.3';
const magnificat = 'Lc 1,46-47.48-49.50-51.52-53.54-55';

export const consultas = {
  '01-02': indicada('Ef 4,1-7.11-13', sl22, 'Mt 23,8-12'),
  '01-03': indicada('Fl 2,1-11', 'Sl 8,4-5.6-7.8-9', 'Lc 2,21-24'),
  '01-17': {
    selecao: 'Leituras do Santoral', fonteModelo: 'https://paroquiasantoantonio.net/liturgia/?h=20260117',
    leituras: ['Ef 6,10-13.18', sl15 + ' (R. cf. 5a)', 'Mt 19,16-26'],
  },
  '01-21': indicada('1Cor 1,26-31', sl22, 'Mt 13,44-46'),
  '01-24': indicada('Ef 3,8-12', sl36, 'Jo 15,9-17'),
  '01-28': indicada('Sb 7,7-10.15-16', sl118, 'Mt 23,8-12'),
  '01-31': indicada('Fl 4,4-9', sl102, 'Mt 18,1-5'),
  '02-05': indicada('1Cor 1,26-31', sl30, 'Lc 9,23-26'),
  '02-06': indicada('Gl 2,19-20', sl125, 'Mt 28,16-20'),
  '02-08': indicada('1Cor 7,25-35', sl44, 'Mt 25,1-13'),
  '02-10': indicada('Ct 8,6-7', 'Sl 148,1-2.11-13a.13c-14', 'Lc 10,38-42'),
  '02-14': indicada('At 13,46-49', sl116, 'Lc 10,1-9'),
  '02-23': indicada('Ap 2,8-11', sl30, 'Jo 15,18-21'),
  '02-27': indicada('Sb 7,7-10.15-16', sl36, 'Mt 7,21-29'),
  '03-07': indicada('Rm 8,31b-39', sl123, 'Mt 10,34-39'),
  '04-07': indicada('2Tm 1,13-14;2,1-3', sl1, 'Mt 18,1-5'),
  '04-11': indicada('Ap 12,10-12a', sl33, 'Jo 17,11b-19'),
  '04-29': indicada('1Jo 1,5-2,2', sl102, 'Mt 11,25-30'),
  '05-02': indicada('1Jo 5,1-5', sl36, 'Mt 10,22-25'),
  '05-10': indicada('At 13,46-49', 'Sl 22(23),1-3.4.5.6', 'Mt 5,13-19'),
  '05-13': {
    selecao: 'Nossa Senhora de Fátima · Lecionário de Portugal', fonteModelo: snl + '7_05_Mai.pdf#page=12',
    leituras: ['Ap 11,19a;12,1-6a.10ab', sl44, 'Lc 11,27-28'],
  },
  '05-21': indicada('Ap 7,9-17', sl33, 'Jo 12,24-26'),
  '05-22': indicada('Fl 4,4-9', sl1, 'Lc 6,27-38'),
  '05-26': indicada('Fl 4,4-9', sl33 + '.10-11', 'Jo 17,20-26'),
  '05-29': indicada('1Cor 9,16-19.22-23', sl95, 'Mt 16,13-19'),
  '06-01': indicada('1Cor 1,18-25', sl33, 'Mt 5,13-19'),
  '06-03': santoralBR('20260603', '2Mc 7,1-2.9-14', sl123 + ' (R. 7ab)', 'Mt 5,1-12a'),
  '06-05': indicada('At 26,19-23', sl116, 'Jo 10,11-16'),
  '06-09': santoralBR('20260609', '1Cor 9,16-19.22-23', 'Sl 97(98),1.2-3a.3b-4.5-6 (R. 2b ou 3d)', 'Jo 17,11b.17-23'),
  '06-13': santoralBR('20260613', 'Is 61,1-3a', sl88 + ' (R. cf. 2a)', 'Lc 10,1-9'),
  '06-21': indicada('1Jo 5,1-5', sl15, 'Mt 22,34-40'),
  '06-28': santoralBR('20260628', '2Tm 2,22b-26', sl36 + ' (R. 30a)', 'Jo 17,20-26'),
  '07-08': indicada('1Jo 5,1-5', sl125, 'Jo 12,24-26'),
  '07-09': virgens('Os 2,16b.17b.21-22', sl44, 'Lc 10,38-42'),
  '07-11': santoralBR('20260711', 'Pr 2,1-9', sl33 + '.10-11 (R. 2a ou 9a)', 'Mt 19,27-29'),
  '07-15': indicada('Ef 3,14-19', sl118, 'Mt 23,8-12'),
  '07-24': pastores('Jr 1,4-9', sl95, 'Lc 5,1-11'),
  '07-31': indicada('1Cor 10,31-11,1', sl33 + '.10-11', 'Lc 14,25-33'),
  '08-01': indicada('Rm 8,1-4', sl118, 'Mt 5,13-19'),
  '08-04': indicada('Ez 3,17-21', sl116, 'Mt 9,35-10,1'),
  '08-08': indicada('1Cor 2,1-10a', sl95, 'Lc 9,57-62'),
  '08-09': indicada('Os 2,16b.17b.21-22', sl44, 'Mt 25,1-13'),
  '08-11': indicada('Fl 3,8-14', sl15, 'Mt 19,27-29'),
  '08-12': indicada('1Pd 4,12-19', sl123, 'Jo 15,18-21'),
  '08-13': santos('Is 58,6-11', sl111, 'Mt 25,31-40'),
  '08-14': santoralBR('20260814', 'Sb 3,1-9', 'Sl 115(116B),10-11.12-13.16-17 (R. 15)', 'Jo 15,12-16'),
  '08-20': indicada('Eclo 15,1-6', sl118, 'Jo 17,20-26'),
  '08-21': indicada('1Ts 2,2b-8', sl88, 'Jo 21,15-17'),
  '08-27': santoralBR('20260827', 'Eclo 26,1-4.16-21 (gr. 1-4.13-16)', sl130, 'Lc 7,11-17'),
  '08-28': indicada('1Jo 4,7-16', sl118, 'Mt 23,8-12'),
  '09-03': santoralBR('20260903', '2Cor 4,1-2.5-7', sl95 + ' (R. 3)', 'Lc 22,24-30'),
  '09-05': {
    selecao: 'Leituras de Santa Teresa de Calcutá',
    fonteModelo: 'https://www.vatican.va/content/dam/wss/archive/aas/documents/2025/acta-marzo2025.pdf#page=37',
    leituras: ['Is 58,6-11', sl33 + '.10-11', 'Mt 25,31-40'],
  },
  '09-12': indicada('Gl 4,4-7', magnificat, 'Lc 1,39-47'),
  '09-13': indicada('Ef 4,1-7.11-13', 'Sl 39(40),2 e 4ab.7-8a.8b-9.10', 'Mc 4,1-9'),
  '09-16': indicada('2Cor 4,7-15', sl125, 'Jo 17,11b-19'),
  '09-17': indicada('Ct 8,6-7', sl44, 'Mt 25,1-13'),
  '09-20': indicada('Sb 3,1-9', sl125, 'Lc 9,23-26'),
  '09-23': indicada('Gl 2,19-20', 'Sl 127(128),1-2.3.4-5', 'Mt 16,24-27'),
  '09-27': santoralBR('20240927', '1Cor 1,26-31', 'Sl 111(112),1-2.3-4.5-7a.7b-8.9 (R. 1a)', 'Mt 9,35-38'),
  '09-30': indicada('2Tm 3,14-17', sl118, 'Mt 13,47-52'),
  '10-01': santoralBR('20261001', 'Is 66,10-14c', sl130, 'Mt 18,1-5'),
  '10-03': martires('Sb 3,1-9', sl125, 'Mt 10,17-22'),
  '10-04': santoralBR('20261004', 'Gl 6,14-18', sl15 + ' (R. cf. 5a)', 'Mt 11,25-30'),
  '10-05': santoralBR('20261005', '1Cor 1,26-31', sl15 + ' (R. cf. 5a)', 'Mt 11,25-30'),
  '10-06': indicada('Ef 3,14-19', sl102, 'Mt 11,25-30'),
  '10-09': doutores('Eclo 39,8-14', sl36, 'Mt 13,47-52'),
  '10-11': indicada('Ez 34,11-16', 'Sl 22(23),1-3a.3b-4.5.6', 'Jo 21,15-17'),
  '10-15': indicada('Rm 8,22-27', 'Sl 18(19),8.9.10.11', 'Jo 15,1-8'),
  '10-17': indicada('Fl 3,17-4,1', sl33, 'Jo 12,24-26'),
  '10-19': santos('Dt 10,8-9', sl15, 'Mt 13,44-46'),
  '10-22': indicada('Is 52,7-10', sl95, 'Jo 21,15-17'),
  '10-25': pastores('Is 61,1-3a', sl88, 'Lc 10,1-9'),
  '11-04': indicada('Rm 12,3-13', sl88, 'Jo 10,11-16'),
  '11-10': doutores('Eclo 39,8-14', sl36, 'Mt 5,13-19'),
  '11-11': indicada('Is 61,1-3a', sl88, 'Mt 25,31-40'),
  '11-12': indicada('Ef 4,1-7.11-13', sl1, 'Jo 17,20-26'),
  '11-17': indicada('1Jo 3,14-18', sl30, 'Mt 25,1-13'),
  '11-19': santoralBR('20261119', 'Fl 2,12-18', 'Sl 26(27),1.2.3.4 (R. 1a)', 'Jo 15,18-21.26-16,4'),
  '11-22': indicada('Os 2,16b.17b.21-22', sl44, 'Mt 25,1-13'),
  '11-24': indicada('Sb 3,1-9', sl125, 'Mt 10,17-22'),
  '11-25': indicada('Ap 21,5-7', sl123, 'Mt 10,28-33'),
  '12-03': indicada('1Cor 9,16-19.22-23', sl116, 'Mc 16,15-20'),
  '12-07': indicada('Ef 3,8-12', sl88, 'Jo 10,11-16'),
  '12-09': indicada('1Cor 1,26-31', sl130, 'Mt 11,25-30'),
  '12-10': indicada('Is 7,10-14;8,10c', magnificat, 'Lc 1,26-38'),
  '12-13': indicada('2Cor 10,17-11,2', sl30, 'Mt 25,1-13'),
  '12-14': indicada('1Cor 2,1-10a', sl36, 'Lc 14,25-33'),
};

// Quando Pentecostes cai em junho, o Comum fornece a leitura pascal
// em lugar do Antigo Testamento. Mantemos o par leitura e salmo.
export const consultasPascais = {
  '06-03': martires('Ap 21,5-7', sl125, 'Jo 15,18-21'),
  '06-13': doutores('At 13,26-33', sl36, 'Mt 5,13-19'),
};

// O subsídio distingue explicitamente o domingo B da solenidade local.
// A segunda leitura só pertence a esta última.
export const solenidadesLocais = {
  '06-13': {
    selecao: 'Solenidade local · Arquidiocese de Olinda e Recife',
    fonteModelo: 'https://www.arquidioceseolindarecife.org/wp-content/uploads/2021/06/Solenidade-de-Santo-Ant%C3%B4nio-2021.pdf#page=4',
    leituras: ['Is 61,1-3a', 'Sl 88(89),2-3.4-5.21-22.25.27', '1Cor 2,1-10a', 'Lc 10,1-9'],
  },
};
