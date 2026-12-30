// Figuras das janelas e de alguns livros, apoiadas no peitoril.
// A ordem das peças é a ordem de pintura.
import { atos } from './atos.js';
import { evangelhos } from './evangelhos.js';
import { historicos } from './historicos.js';
import { maiores } from './isaias.js';
import { paulinas } from './paulinas.js';
import { menores } from './profetas.js';
import { apocalipse } from './apocalipse.js';
import { Vitral, circ, f, mover, poli } from './vidro.js';

// ── Antigo Testamento ──
// A harpa e a coroa de Davi.
const FLORAO = 'M-2 0C-2 -3 -2.4 -4.4 -3.6 -5C-6.6 -4.2 -7.2 -8.8 -4.4 -9.5C-3 -9.8 -2.2 -9.2 -1.8 -8.6C-2.7 -11.4 -1.5 -13.8 0 -16' +
  'C1.5 -13.8 2.7 -11.4 1.8 -8.6C2.2 -9.2 3 -9.8 4.4 -9.5C7.2 -8.8 6.6 -4.2 3.6 -5C2.4 -4.4 2 -3 2 0Z';
function coroa(v, x, y, s) {
  const p = (d, ajuste = {}) => mover(mover(d, ajuste), { x, y, s });
  for (const dx of [-8.2, 8.2]) {
    v.vidro('ou', p(poli([dx - 1.3, -6], [dx, -13.4], [dx + 1.3, -6]))).vidro('br', p(circ(dx, -14.6, 1.7)));
  }
  v.vidro('ou', p(FLORAO, { y: -6 }), p(FLORAO, { x: -15, y: -6, g: -9 }), p(FLORAO, { x: 15, y: -6, g: 9 }));
  v.vidro('ru', p('M-17.4 -7H17.4L16.4 0H-16.4Z'));
  for (const dx of [-10, 0, 10]) v.vidro('br', p(poli([dx, -5.7], [dx + 2.6, -3.5], [dx, -1.3], [dx - 2.6, -3.5])));
}
function poeticos() {
  const v = new Vitral(162, 11);
  // Vidro entre as cordas, do braço curvo à caixa inclinada.
  const braco = x => 50 + 13 * Math.sin((x - 20) / 62 * Math.PI) ** 1.2 - 3 * (x - 20) / 62;
  const caixa = x => x < 33 ? 148 - (33 - x) * 5.5 : 148 - (x - 33) * 1.88;
  for (let i = 0; i < 10; i++) {
    const a = 24 + i * 5.4;
    const b = a + 5.4;
    v.vidro(['br', 'az', 'br', 'vi'][i % 4], poli([a, braco(a)], [b, braco(b)], [b, caixa(b)], [a, caixa(a)]));
  }
  v.vidro('ma', 'M29 152L77.6 48.6L89.6 51.4L42.4 157.6C38 160 31.6 158 29 152Z').vidro('ou', 'M36.4 150.6L79.4 58.4L83.4 59.4L40.8 153Z');
  v.vidro('ru', 'M29 152C17 128 9.6 98 12.4 60L20.4 58C18.4 94 25 124 37.6 148.4C36.4 154 32 156 29 152Z');
  v.tinta('M12 76L19.8 75.4', 'M12.2 82L20 81', 'M15.4 106L22.4 103.8', 'M16.8 112L23.8 109.4', 'M22.6 134.4L29 130.8', 'M25 140L31.6 136');
  v.vidro('ou', 'M10.4 60C7 48 13 36.6 23.6 38C31 39 35.6 45.4 43 49.4C54 55.4 66 52 76.4 41.6C80.4 38 89 39.4 90.4 45C91.4 49.4 88 52.6 83.6 53' +
    'C70 65.6 54 67.4 41 60C34.6 56.4 30 51.4 25 51.2C20.6 51 19.6 54.4 20.8 58.6C17.6 61.8 13 62 10.4 60Z');
  for (const [x, y] of [[33, 49.6], [40, 54], [47.6, 57.4], [55.6, 58.2], [63.4, 56.4], [70.6, 52.4]]) v.vidro('ru', circ(x, y, 2));
  v.tinta('M24.6 43.6C19.6 41.8 15.4 45 15.6 49.6C15.8 52.8 19.4 53.6 20.4 51');
  coroa(v, 50, 34, 1.12);
  return v;
}

export const figuras = {
  historicos, poeticos, maiores, menores,
  evangelhos, 'atos-dos-apostolos': atos, paulinas, apocalipse,
};
