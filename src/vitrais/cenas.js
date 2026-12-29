// Cena de uma janela: o vidro de fundo e, em quase todas, uma figura apoiada no peitoril.
import { campos } from './campos.js';
import { figuras } from './figuras.js';

// Estes livros mostram a própria figura sobre o fundo dos Evangelhos, com outras duas cores.
const CORES = {
  mateus: ['ve', 'az'],
  marcos: ['ru', 'vi'],
  lucas: ['la', 'ru'],
  joao: ['vi', 'ru'],
  'atos-dos-apostolos': ['az', 'vi'],
};

export const temCena = id => Object.hasOwn(CORES, id) || Object.hasOwn(campos, id);

const quadro = (classe, encaixe, vitral) =>
  `<svg class="${classe}" viewBox="0 0 100 ${vitral.alt}" preserveAspectRatio="xMidYMax ${encaixe}">${vitral.svg}</svg>`;

export function cena(id) {
  const campo = CORES[id] ? campos.evangelhos(...CORES[id]) : campos[id]();
  const figura = figuras[id]?.();
  return quadro('campo', 'slice', campo) + (figura ? quadro('figura', 'meet', figura) : '');
}
