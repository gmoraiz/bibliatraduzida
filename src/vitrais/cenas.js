// Cena de uma janela: o vidro de fundo e, em quase todas, uma figura apoiada no peitoril.
import { campos, nicho } from './campos.js';
import { figuras } from './figuras.js';

// Os evangelistas têm muito mais traços que as outras figuras. Só chegam quando a janela deles é apontada.
const EVANGELISTAS = ['mateus', 'marcos', 'lucas', 'joao'];
const baixar = () => import('./evangelistas.js');
export function adiantar(janela) {
  if (janela === 'evangelhos') baixar().catch(() => {});
}

export const temCena = id => EVANGELISTAS.includes(id) || Object.hasOwn(campos, id);

const quadro = (classe, encaixe, { larg = 100, alt, svg }) =>
  `<svg class="${classe}" viewBox="0 0 ${larg} ${alt}" preserveAspectRatio="xMidYMax ${encaixe}">${svg}</svg>`;

export async function cena(id) {
  if (EVANGELISTAS.includes(id)) {
    const { LARGURA, ALTURA, evangelistas } = await baixar();
    return quadro('campo', 'slice', nicho()) + quadro('figura santo', 'meet', { larg: LARGURA, alt: ALTURA, svg: evangelistas[id] });
  }
  const campo = campos[id]();
  const figura = figuras[id]?.();
  const florao = figura?.florao ? quadro('florao', 'meet', figura.florao) : '';
  // A fotografia fica fora do layout até a janela acender. Só então o navegador a baixa.
  const fonte = figura?.foto ?? campo.foto;
  const foto = fonte ? `<img class="foto" alt="" loading="lazy" src="${fonte}">` : '';
  return quadro('campo', 'slice', campo) + florao + (figura ? quadro('figura', 'meet', figura) : '') + foto;
}
