// Cena de uma janela: o vidro de fundo e, em quase todas, uma figura apoiada no peitoril.
import { campos, nicho } from './campos.js';
import { apostolos, medalhao } from './catolicas.js';
import { figuras } from './figuras.js';

// Os evangelistas têm muito mais traços que as outras figuras. Só chegam quando a janela deles é apontada.
const EVANGELISTAS = ['mateus', 'marcos', 'lucas', 'joao'];
const baixar = () => import('./evangelistas.js');
export function adiantar(janela) {
  if (janela === 'evangelhos') baixar().catch(() => {});
}

const porCarta = new Map(apostolos.flatMap(autor => autor.cartas.map(id => [id, autor])));
// Reutilizar a mesma cena evita reiniciar a transição entre cartas do mesmo autor.
export const idCena = id => porCarta.get(id)?.cartas[0] ?? id;
export const temCena = id => porCarta.has(id) || EVANGELISTAS.includes(id) || Object.hasOwn(campos, id);

const quadro = (classe, encaixe, { larg = 100, alt, svg }) =>
  `<svg class="${classe}" viewBox="0 0 ${larg} ${alt}" preserveAspectRatio="xMidYMax ${encaixe}">${svg}</svg>`;

// A fotografia fica fora do layout até a janela acender. Só então o navegador a baixa.
const fotografia = fonte => fonte ? `<img class="foto" alt="" loading="lazy" src="${fonte}">` : '';

export async function cena(id) {
  if (EVANGELISTAS.includes(id)) {
    const { LARGURA, ALTURA, evangelistas } = await baixar();
    return quadro('campo', 'slice', nicho()) + quadro('figura santo', 'meet', { larg: LARGURA, alt: ALTURA, svg: evangelistas[id] });
  }
  const autor = porCarta.get(id);
  if (id === 'catolicas' || autor) {
    const retratos = (autor ? [autor] : apostolos).map(santo =>
      `<div class="medalhao">${quadro('figura', 'meet', medalhao(santo))}${fotografia(santo.foto)}</div>`
    ).join('');
    return quadro('campo', 'slice', campos.catolicas()) + `<div class="apostolos">${retratos}</div>`;
  }
  const campo = campos[id]();
  const figura = figuras[id]?.();
  const florao = figura?.florao ? quadro('florao', 'meet', figura.florao) : '';
  const foto = fotografia(figura?.foto ?? campo.foto);
  return quadro('campo', 'slice', campo) + florao + (figura ? quadro('figura', 'meet', figura) : '') + foto;
}
