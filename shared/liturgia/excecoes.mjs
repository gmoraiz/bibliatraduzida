// Somente determinações pontuais documentadas para o calendário nacional.
// As datas são civis. A origem identifica a solenidade no santoral, e o
// destino substitui a projeção somente para esta ocorrência.
export const transferenciasExtraordinarias = [
  {
    origem: '2022-06-24',
    destino: '2022-06-23',
    motivo: 'Antecipação da Natividade de São João Batista por coincidência com o Sagrado Coração de Jesus.',
    fonte: 'https://www.cnbb.org.br/comissao-liturgia-indicacoes-sobre-calendario-liturgico-2022/',
    inversaoLocal: {
      condicao: 'Onde São João Batista é padroeiro',
      fonte: 'https://www.aves.org.br/coincidencias-alteram-datas-de-solenidades/',
    },
  },
];
