// Inicial de Gênesis, Cleveland Museum of Art, 2008.2.1.a (CC0).
// No JPEG de 2492 × 3400, a faixa dos sete dias começa em (831, 331).
import { Vitral, circ, mover, ret } from './vidro.js';

const FOTO = new URL('./pentateuco.webp', import.meta.url).href;

// Traço para o repouso e para a leitura sem a reprodução em cache.
function rosto(v, x, y, angulo, nimbo = true) {
  const p = d => mover(d, { x, y, g: angulo });
  if (nimbo) v.vidro('ou2', circ(x, y, 29)).tinta(p('M-29 0H29M0 -29V0'));
  v.vidro('br2', p('M-18 20Q-29 -19 -7 -22Q16 -27 18 -5L15 14L5 25L-8 24Z'));
  v.vidro('br3', p('M-10 -5Q-6 -5 4 -15L17 -6L15 10Q13 24 5 24Q-9 20 -10 -5Z'));
  v.tinta(p('M-5 0H0M10 0H13M6 1L8 7H4M2 13H9'));
}

export function pentateuco() {
  const v = new Vitral(1840, 21);
  const larg = 430;
  for (const x of [0, 356]) {
    for (let i = 0; i < 13; i++) {
      const y = i * 144;
      v.vidro(i % 2 ? 'ru2' : 'az1', ret(x, y, 74, 144));
      for (const cy of [y + 36, y + 108]) {
        v.tinta(circ(x + 37, cy, 15), `M${x} ${cy - 36}l74 72m0 -72l-74 72`);
      }
    }
  }
  v.vidro('ru1', ret(74, 0, 282, v.alt));
  const centros = [130, 390, 652, 915, 1179, 1440, 1704];
  for (const [i, y] of centros.entries()) {
    const p = d => mover(d, { x: 215, y });
    v.vidro(i % 2 ? 'az1' : 'ru2', ret(85, y - 132, 260, 264));
    v.vidro('ou1', circ(215, y, 130)).vidro('ou3', circ(215, y, 119));
    if (i === 6) {
      // O repouso. Trono, bênção e globo.
      v.vidro('ma2', p('M-101 6H101V58L85 80V26H-85V80L-101 58Z'));
      v.vidro('ru2', p('M-60 101L-42 32L-60 -27Q-47 -61 -21 -59H20Q46 -57 57 -13L43 26L63 99Q6 135 -60 101Z'));
      v.vidro('br2', p('M-39 0Q-53 10 -75 4L-78 -42L-59 -44Q-57 -23 -35 -22Z'),
        p('M-76 -42L-83 -69L-78 -81L-73 -59L-70 -78L-65 -76L-65 -61L-58 -65L-61 -43Z'),
        p('M35 -31Q49 -13 67 -9L84 -10L88 -4Q64 19 35 15Z'));
      v.tinta(p('M-36 -48Q-16 -14 34 13L-33 27L-12 98M13 36L36 78M20 -48Q10 -6 -11 0'),
        p('M-75 34L-72 87M-62 36L-61 70M-81 14H81M29 41L43 59M-54 81L-42 43'));
      rosto(v, 214, y - 85, 0);
    } else {
      const x = [198, 194, 207, 190, 196, 193][i];
      v.vidro(i % 2 ? 'ru2' : 'az2', p('M-53 104L-44 12Q-54 -37 -31 -58L5 -64L34 -18L18 26L23 115Q-14 126 -53 104Z'));
      v.tinta(p('M-38 -34L-18 8L-42 73M-23 98L5 12L-1 109M-36 81L-29 46M8 36L17 68'));
      rosto(v, x, y - 84, i === 2 ? 26 : 12);
      const mao = [-40, -54, -26, -72, -42, -62][i];
      v.vidro('br2', p(`M30 ${mao + 9}L39 ${mao - 9}L51 ${mao - 17}L53 ${mao - 12}L47 ${mao - 3}L58 ${mao - 6}L51 ${mao + 5}L36 ${mao + 14}Z`));
      v.vidro('br2', p(`M-31 -39Q0 -4 31 ${mao}L45 ${mao + 13}Q10 44 -40 -12Z`));
      v.tinta(p(`M-27 -21Q-6 1 28 ${mao + 14}`));
    }
    if (i < 3 || i === 6) {
      const cy = y + (i === 6 ? -11 : [-28, -48, -55][i]);
      v.vidro('br1', circ(289, cy, 22)).tinta(`M267 ${cy}H311M289 ${cy - 22}V${cy}`);
    } else if (i === 3) {
      v.vidro('br1', p('M-12 -117Q72 -128 104 -54Q58 -82 -12 -59Z'));
      v.tinta(circ(255, y - 92, 11), circ(282, y - 83, 9));
    } else if (i === 4) {
      // Ave à esquerda e animais à direita.
      v.vidro('ve2', p('M-89 45Q-62 16 -86 -16Q-101 -54 -60 -51Q-85 -41 -68 -16Q-44 22 -89 45Z'));
      v.tinta(p('M-81 19L-76 -4M-65 -46L-56 -39'));
      for (const [dx, dy] of [[66, -50], [83, -19], [85, 13], [72, 45], [51, 76]]) {
        const animal = d => mover(d, { x: 215 + dx, y: y + dy });
        v.vidro('ve3', animal('M21 13Q10 18 -3 0L-19 -3L-22 -11L-11 -13Q-6 -23 4 -20L13 -28L12 -14Q23 -7 21 13Z'));
        v.tinta(animal('M-6 -12H0M-17 -7L-11 -6'));
      }
    } else {
      v.vidro('br2', p('M-9 117Q-13 54 34 17L69 -24L94 -5L82 45Q53 99 -9 117Z'));
      rosto(v, 291, y - 42, -31, false);
      v.vidro('br3', p('M76 4Q60 -13 47 -9L34 -25L23 -19L34 3L60 23Z'));
      v.tinta(p('M52 28L16 70L13 96M65 39L46 80M32 15L39 24M51 33L56 36'));
    }
  }
  return { larg, alt: v.alt, svg: v.svg, foto: FOTO };
}
