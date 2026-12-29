// Figuras das janelas e de alguns livros, apoiadas no peitoril. São desenhos próprios,
// a partir da iconografia tradicional. A ordem das peças é a ordem de pintura.
import { Vitral, chama, circ, elip, escama, espelhar, f, folha, mecha, mover, pena, polar, poli, ret, setor } from './vidro.js';

// ── Peças comuns ──
function halo(v, x, y, r, { anel = ['br', 'ru'], n = 16 } = {}) {
  const passo = 360 / n;
  v.vidro('ou2', circ(x, y, r));
  for (let i = 0; i < n; i++) v.vidro(anel[i % 2], setor(x, y, r * .8, r, i * passo, (i + 1) * passo));
}

// Asas recolhidas em três fileiras: remígias, cobertas e braço.
function asas(v, [longas, curtas, braco]) {
  const remigias = [
    [8.2, 52, 8.6, 146], [12.4, 46, 14.2, 156], [17.2, 44, 20, 160], [22.4, 46, 25.8, 158],
    [27.6, 51, 31.4, 151], [32.4, 58, 36.6, 141], [36.6, 66, 41.2, 129],
  ];
  const cobertas = [[8.4, 48, 92], [13.6, 42, 101], [19, 41, 104], [24.4, 44, 103], [29.8, 51, 99], [34.8, 60, 93]];
  for (const p of remigias) v.par(longas, pena(...p, 7, { base: .7 }));
  cobertas.forEach(([x, y, fim], i) => v.par(curtas, pena(x, y, x + .4 + i * .35, fim, 7, { base: .8 })));
  v.par(braco, 'M41 66C39 46 31 26 18 23.5C9.5 22 5.4 32 5.6 52C5.7 57 7 60 8.6 61C9.5 50 12.5 42.5 18.5 43C26 43.8 32.5 55 35.4 71C38.6 71.4 41 69.4 41 66Z');
  v.parTinta('M9.6 40C11.5 33.5 15 31 19 32.4C27 35 34 47 37.4 62');
}

// Livro fechado, com encadernação de losango.
function livro(v, x, y, l, a, cor) {
  const cx = x + l / 2;
  const cy = y + a / 2;
  const w = l / 2 - 3.6;
  const h = a / 2 - 3.6;
  v.vidro(cor, ret(x, y, l, a)).vidro('ou', ret(x + 2.6, y + 2.6, l - 5.2, a - 5.2));
  v.vidro(cor, poli([cx, cy - h], [cx + w, cy], [cx, cy + h], [cx - w, cy])).vidro('br', circ(cx, cy, Math.min(h, w) * .42));
}
// Livro aberto, visto de frente. (cx, y) é o alto da lombada.
function livroAberto(v, cx, y, l, a, capa) {
  const w = l / 2;
  const P = (dx, dy) => f(cx + dx) + ' ' + f(y + dy);
  for (const s of [-1, 1]) {
    v.vidro(capa, `M${P(0, 2)}C${P(s * w * .3, -3)} ${P(s * w * .7, -3.4)} ${P(s * (w + 2.6), -1)}L${P(s * (w + 2.6), a + .6)}` +
      `C${P(s * w * .7, a - 1.6)} ${P(s * w * .3, a - .6)} ${P(0, a + 3.4)}Z`);
    v.vidro('br', `M${P(0, 2)}C${P(s * w * .3, -3)} ${P(s * w * .7, -3.4)} ${P(s * w, -1.4)}L${P(s * w, a - 2)}` +
      `C${P(s * w * .7, a - 4.2)} ${P(s * w * .3, a - 3.6)} ${P(0, a)}Z`);
    for (let i = 0; i < 4; i++) {
      const k = 3.4 + i * (a - 6) / 4;
      v.tinta(`M${P(s * w * .16, k + .1)}C${P(s * w * .4, k - 2)} ${P(s * w * .66, k - 2.4)} ${P(s * w * .84, k - 1.7)}`);
    }
  }
}

// Rosto e cabelo, com centro em (50, 42).
function rosto(v, ajuste = {}) {
  const t = d => mover(d, { cx: 50, cy: 42, ...ajuste });
  const dois = d => [t(d), t(espelhar(d))];
  v.vidro('pe', t('M46.4 50H53.6V58.6C52 61 48 61 46.4 58.6Z'));
  v.vidro('pe', t('M50 30.6C45.4 30.4 42.8 34 43 39.6C43.2 47.4 46 54.4 50 54.4C54 54.4 56.8 47.4 57 39.6C57.2 34 54.6 30.4 50 30.6Z'));
  v.vidro('ma', dois('M50 27C42.4 26.2 37.8 31 38 38.6C38.2 45 35.8 50 37.2 57C41.4 59 45.6 56.4 46 51.6C43.6 47.4 42.6 42.6 43.4 38C44.4 34.8 47.4 33.6 50 33.4Z'));
  v.tinta(dois('M45.6 29.6C41.6 32.4 41 37 41 41.6C41 47 39.8 51 40.4 55.4'), dois('M45 38.6C46.2 37.4 47.8 37.4 49 38.4'),
    dois('M45.2 41C46.4 39.8 47.8 39.8 48.8 41.2'));
  v.tinta(t('M50.8 39.4L51.2 45C50.6 46.2 49.4 46.2 48.8 45.4'), t('M47.6 48.8C49 49.8 51 49.8 52.4 48.8')).cheio(dois(circ(47.1, 41, .85)));
}

const olho = (x, y, g = 0, s = 1) => [
  mover('M-2.6 0C-1.4 -1.9 1.4 -1.9 2.6 0C1.4 1.9 -1.4 1.9 -2.6 0Z', { x, y, s, g }),
  circ(x, y, .95 * s),
];

// Ondas em escamas, com três arcos concêntricos.
function ondas(v, y, desvio) {
  for (let x = desvio; x <= 110; x += 20) for (const [k, cor] of [[10, 'az'], [6.8, 'br'], [3.6, 'az']]) {
    v.vidro(cor, `M${f(x - k)} ${f(y)}A${f(k)} ${f(k)} 0 0 1 ${f(x + k)} ${f(y)}Z`);
  }
}

// ── Antigo Testamento ──
// As tábuas da Lei na sarça que arde e não se consome.
function pentateuco() {
  const v = new Vitral(196, 7);
  v.par('ru', chama(15, 176, 88, 25, 1), chama(29, 172, 126, 34, -1));
  v.vidro('ru', chama(50, 166, 164, 44, 1));
  v.par('la', chama(20, 178, 72, 19, -1), chama(35, 172, 104, 25, 1));
  v.vidro('la', chama(50, 166, 132, 30, -1));
  v.par('ou', chama(25.6, 180, 50, 14, -1), chama(41, 166, 88, 17, 1));
  v.vidro('ou', chama(50, 160, 104, 18, 1));
  v.vidro('ma1', 'M44.6 196C46.4 187 45.6 179 40 170L45.4 167.6C48 172 49.4 175 50 179C50.6 175 52 172 54.6 167.6L60 170C54.4 179 53.6 187 55.4 196Z');
  v.contorno('M43 176C36 177.4 28 178 20 175.6', 'M45.4 184C39 185.6 33 187.4 27 190', 'M57 176C64 177.4 72 178 80 175.6', 'M54.6 184C61 185.6 67 187.4 73 190');
  const folhas = [
    [38, 176.6, 28.6, 166, 8.6], [30.6, 177.6, 18.6, 167.4, 9], [23, 176.6, 8.6, 173.4, 9],
    [27.6, 178, 14.6, 184.4, 9], [37, 179, 27.4, 184.6, 8], [36, 187, 24.6, 194.4, 8.6],
  ];
  for (const [x0, y0, x1, y1, l] of folhas) {
    v.par('ve', folha(x0, y0, x1, y1, l)).parTinta(`M${x0} ${y0}L${f(x0 + (x1 - x0) * .74)} ${f(y0 + (y1 - y0) * .74)}`);
  }
  v.par('ou3', 'M22.6 168V110C22.6 101.6 28.4 95.6 36 95.6C43.6 95.6 49.4 101.6 49.4 110V168Z');
  v.par('br', 'M25.8 165V110.4C25.8 103.4 30.2 98.9 36 98.9C41.8 98.9 46.2 103.4 46.2 110.4V165Z');
  // Cada algarismo tem largura e traços próprios.
  const letras = {
    I: [0, (x, y) => `M${f(x)} ${f(y)}V${f(y + 6.8)}`],
    V: [4, (x, y) => `M${f(x)} ${f(y)}L${f(x + 2)} ${f(y + 6.8)}L${f(x + 4)} ${f(y)}`],
    X: [4, (x, y) => `M${f(x)} ${f(y)}L${f(x + 4)} ${f(y + 6.8)}M${f(x + 4)} ${f(y)}L${f(x)} ${f(y + 6.8)}`],
  };
  function romano(numero, cx, y) {
    const largura = [...numero].reduce((soma, letra) => soma + letras[letra][0] + 2, -2);
    let x = cx - largura / 2;
    return [...numero].map(letra => {
      const [l, tracar] = letras[letra];
      const d = tracar(x, y);
      x += l + 2;
      return d;
    });
  }
  ['I', 'II', 'III', 'IV', 'V'].forEach((n, i) => v.tinta(romano(n, 36, 107.6 + i * 11)));
  ['VI', 'VII', 'VIII', 'IX', 'X'].forEach((n, i) => v.tinta(romano(n, 64, 107.6 + i * 11)));
  return v;
}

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

// O serafim de Isaías sobre a roda de Ezequiel, cheia de olhos.
function maiores() {
  const v = new Vitral(192, 19);
  const [cx, cy] = [50, 156];
  v.par('la', chama(12, 191, 34, 13, -1)).par('ou', chama(21, 191, 20, 9, 1));
  v.vidro('az', circ(cx, cy, 34));
  for (let i = 0; i < 16; i++) v.vidro(i % 2 ? 'az' : 'ou', setor(cx, cy, 26, 34, i * 22.5 - 11.25, i * 22.5 + 11.25));
  for (let i = 0; i < 8; i++) {
    const [branco, pupila] = olho(...polar(cx, cy, 30, i * 45), i * 45, 1.25);
    v.vidro('br3', branco).cheio(pupila);
  }
  for (let i = 0; i < 8; i++) v.vidro(i % 2 ? 'ru' : 'vi', setor(cx, cy, 15.6, 26, i * 45, i * 45 + 45));
  for (let i = 0; i < 16; i++) v.vidro(i % 2 ? 'ou' : 'br', setor(cx, cy, 12, 15.6, i * 22.5, i * 22.5 + 22.5));
  for (let i = 0; i < 8; i++) v.vidro('ve', setor(cx, cy, 5, 12, i * 45 + 22.5, i * 45 + 67.5));
  for (let i = 0; i < 8; i++) v.vidro('ou', pena(...polar(cx, cy, 6, i * 45), ...polar(cx, cy, 27, i * 45), 3.6, { base: .8, ponta: .9 }));
  v.vidro('ou', circ(cx, cy, 7)).vidro('ru', circ(cx, cy, 3.6));
  // Asas dos lados, em leque, e as de cima fechando em ogiva sobre a cabeça.
  function leque(cor, raio, larg, penas) {
    for (const [g, ate] of penas) v.par(cor, pena(...polar(38, 72, raio, g), ...polar(38, 72, ate, g), larg, { ponta: .22 }));
  }
  leque('ru', 6, 9.6, [[-78, 34], [-95, 34.6], [-112, 37], [-128, 42.6], [-143, 48], [-157, 51]]);
  leque('ou', 4, 8.4, [[-86, 20], [-106, 21], [-126, 23.4], [-145, 26]]);
  const ogiva = [
    [31, 66, 5.4, 52, 0], [30.6, 63, 7, 40, 0], [31, 60, 11, 28, .6], [32, 58, 17.6, 17.6, 1.2],
    [33.4, 57, 26.4, 8.8, 2], [35.6, 57, 37, 3, 3], [39, 58, 48.6, .6, 4],
  ];
  for (const [x0, y0, x1, y1, b] of ogiva) v.par('la', pena(x0, y0, x1, y1, 9.6, { ponta: .2, b, base: .6 }));
  for (const [x0, y0, x1, y1, b] of [[33, 65, 16.6, 50, 0], [33, 62, 20, 39.6, .6], [34, 60, 26, 31, 1.4]]) {
    v.par('ou', pena(x0, y0, x1, y1, 8.4, { ponta: .22, b }));
  }
  const olhos = [[13.4, 33.4, 57], [20, 23.6, 71], [28.4, 15.8, 82]];
  for (const [g, ate] of [[-112, 30], [-128, 35], [-143, 40]]) olhos.push([...polar(38, 72, ate, g), g + 90]);
  for (const [x, y, g] of olhos) {
    const [branco, pupila] = olho(x, y, g, 1.1);
    v.par('br3', branco).cheio(pupila, espelhar(pupila));
  }
  // Asas da frente, fechadas sobre o corpo.
  for (const [x0, x1, y] of [[40, 35.6, 117], [42.6, 40, 122.6], [45.4, 44.6, 126], [48, 49, 128]]) {
    v.par('ru', pena(x0, 72, x1, y, 7.2, { base: .7, ponta: .3 }));
  }
  for (const [x0, x1, y] of [[40.6, 37.4, 94], [43.6, 42, 98], [46.8, 46.6, 100.6]]) {
    v.par('ou', pena(x0, 68, x1, y, 6.6, { base: .8, ponta: .3 }));
  }
  halo(v, 50, 55, 18);
  rosto(v, { y: 13, s: .92 });
  return v;
}

// Jonas sai da boca do peixe.
function menores() {
  const v = new Vitral(86, 23);
  ondas(v, 72, 0);
  // Cauda e barbatana.
  v.vidro('ve', 'M82 38C86 31 84 20 76.6 11.6C85 10.6 90 14 91.6 20C93 13 96 9.4 99.4 8C100.4 22 98 37 91 48Z');
  v.tinta('M88.6 38C90.6 30 90 24 85.6 16.6', 'M91.4 38.6C94.4 30 96 22 96.6 14.6');
  v.vidro('ve', 'M50 24C54 12 66 8 75 12.4C71.4 17 71.6 24 76 31Z');
  v.tinta('M57 21.6C60 16.4 64 14 69 13.6', 'M63.4 24C64.6 19.6 67 17 70.6 15.4');
  const corpo = 'M21 40C26 29 38 21.4 52 21.4C66 21.4 76 29 84 36L91.6 46C86 61 70 71.4 52 71.4C38 71.4 27 67 21 59C27 58 34 56 38.6 50C34 45.4 27.6 42 21 40Z';
  v.vidro('az', corpo).recorte(corpo, () => {
    for (let k = 7; k >= 0; k--) for (let i = 0; i < 6; i++) {
      const y = 22 + i * 8.6 + (k % 2 ? 4.3 : 0);
      v.vidro(k % 3 === 1 ? 've' : 'az', mover(escama(0, 0, 8.6, 9.4), { x: 44 + k * 6, y, g: -90 }));
    }
    v.vidro('br', 'M20 60C40 63 70 62 92 48V80H20Z').tinta('M52 62V72', 'M61 61V71', 'M70 58.6V68', 'M79 54.6V63');
  }).contorno(corpo);
  v.vidro('ve2', 'M21 40C26 29 36 22 47 21.6C53 34 53.4 52 47.4 71.2C36 70.6 27 67 21 59C27 58 34 56 38.6 50C34 45.4 27.6 42 21 40Z');
  v.vidro('br3', circ(39, 34, 4.4)).cheio(circ(38.4, 34.2, 2.2));
  v.tinta('M33.6 29.6C36.6 26.6 41.4 26.4 44.4 29', 'M43 44C44.4 50 43.8 57 41.4 63.6');
  v.vidro('ve3', folha(53, 52, 70, 63, 9)).tinta('M55 53.4L66 60.4');
  // Jonas, em oração.
  v.vidro('ru', 'M26 59C20.6 52 16 45 14 38C15.6 33.6 21.4 32.6 24.6 34.6C27 40 31.6 45.6 37 50C33.6 55.4 30 58 26 59Z');
  v.tinta('M19 40C21.4 46 25 51.6 29.4 56', 'M23 38C26 44 29.4 48 33.4 51.6');
  v.vidro('ru', 'M16.4 37.4C11 36.4 7.4 32.6 5.6 26.6L9.4 25.2C11 29.6 13.6 32.2 18 33Z', 'M22 35C26.4 33 29 29.4 29.6 24.4L33.6 25.2C33 32 29.4 37.4 24.6 40Z');
  v.vidro('pe', folha(7.8, 27, 5.2, 18, 4.4), folha(31.2, 26, 34, 17, 4.4));
  halo(v, 19, 24.6, 8.4, { n: 10 });
  v.vidro('pe', elip(19, 24.4, 3.9, 4.9));
  v.vidro('ma', 'M14.8 25C13.6 18.4 24.4 18.4 23.2 25C22.4 22.4 20.8 21.4 19 21.4C17.2 21.4 15.6 22.4 14.8 25Z',
    'M15.6 26.4C16.6 28 21.4 28 22.4 26.4C22.6 30 20.8 32.2 19 32.2C17.2 32.2 15.4 30 15.6 26.4Z');
  v.cheio(circ(17.4, 24.6, .6), circ(20.6, 24.6, .6));
  ondas(v, 80, 10);
  ondas(v, 88, 0);
  return v;
}

// ── Novo Testamento ──
// A cruz gloriosa sobre o monte de onde descem quatro rios.
function evangelhos() {
  const v = new Vitral(186, 3);
  v.vidro('ve', 'M4 186C10 168 28 156 50 156C72 156 90 168 96 186Z');
  for (const [a, c, d] of [[43.6, 8, 20], [47.4, 30, 41]]) {
    v.par('az', `M${a} 158C${a - 4} 166 ${c + (a - c) * .42} 170 ${c} 186L${d} 186C${d + (a - d) * .5} 176 ${a + 1} 168 ${a + 3.4} 158Z`);
  }
  v.parTinta('M44 162C39 169 26 174 17 184', 'M48.4 163C46 171 40 177 36.6 184');
  // Resplendor entre os braços.
  for (let i = 0; i < 32; i++) v.vidro(i % 2 ? 'ou' : 'br', setor(50, 62, 24, 30, i * 11.25, (i + 1) * 11.25));
  for (const g of [45, 135, 225, 315]) for (const d of [-22, 0, 22]) v.vidro(d ? 'la' : 'ou', setor(50, 62, 8, 24, g + d - 11, g + d + 11));
  // Cruz com pedras.
  v.vidro('ou', 'M44.4 68L39.6 158H60.4L55.6 68L90 73.4C92.6 66 92.6 58 90 50.6L55.6 56L59.8 13.4C53.4 10.6 46.6 10.6 40.2 13.4L44.4 56L10 50.6C7.4 58 7.4 66 10 73.4Z');
  v.vidro('az', 'M46.8 72L43.4 154.8H56.6L53.2 72Z', 'M46.8 52L43.4 16C47.6 14.4 52.4 14.4 56.6 16L53.2 52Z');
  v.par('az', 'M40 58.8L12.4 54.6C11.2 59.4 11.2 64.6 12.4 69.4L40 65.2Z');
  const oval = (x, y, a, b) => v.vidro('br', elip(x, y, a, b));
  const losango = (x, y, a, b) => v.vidro('ru', poli([x, y - b], [x + a, y], [x, y + b], [x - a, y]));
  losango(50, 24, 4, 5.4);
  oval(50, 37, 2.6, 4);
  [88, 102.5, 117, 131.5, 146].forEach((y, i) => i % 2 ? oval(50, y, 3, 4.4) : losango(50, y, 4.2, 6));
  for (const s of [-1, 1]) {
    losango(50 + s * 31.6, 62, 5, 4.4);
    oval(50 + s * 19.4, 62, 3.8, 2.4);
  }
  // Monograma de Cristo no cruzamento.
  v.vidro('ru', circ(50, 62, 13.4)).vidro('br3', circ(50, 62, 10.6));
  v.contorno('M50 53.4V71', 'M50 53.6C56.4 52.4 56.4 61 50 60.4', 'M44 56.6L56 68.6', 'M56 56.6L44 68.6');
  // Alfa e ômega.
  v.tinta('M26 72V84', 'M74 72V84');
  v.vidro('ou', 'M24 84H28L36.4 108H31.6L30 102.6H22L20.4 108H15.6ZM26 90.6L23.4 98.6H28.6Z');
  v.vidro('ou', 'M64.4 108V103.6H68.6C64.6 100.6 62.6 97 62.8 93.2C63.2 87.4 67.8 83.8 74 83.8C80.2 83.8 84.8 87.4 85.2 93.2C85.4 97 83.4 100.6 79.4 103.6H83.6V108' +
    'H75.6V103C79 100.4 80.8 97.4 80.6 93.8C80.4 90.2 77.8 88 74 88C70.2 88 67.6 90.2 67.4 93.8C67.2 97.4 69 100.4 72.4 103V108Z');
  return v;
}

// Mateus: o homem alado.
function mateus() {
  const v = new Vitral(186, 9);
  asas(v, ['az', 'br', 'ou']);
  // Pés e túnica em pregas.
  for (const x of [43.4, 56.6]) v.vidro('ma', `M${x - 5.4} 178C${x - 5.6} 185.6 ${x + 5.6} 185.6 ${x + 5.4} 178Z`);
  const cintura = [33, 38, 42.6, 47.4, 52.6, 57.4, 62, 67];
  const barra = [25.4, 32, 39, 46.4, 53.6, 61, 68, 74.6];
  for (let i = 0; i < 7; i++) {
    const [a, b, c, d] = [cintura[i], cintura[i + 1], barra[i], barra[i + 1]];
    v.vidro('ve', `M${a} 104L${b} 104C${f(b + (d - b) * .3)} 130 ${d} 156 ${d} 177.6C${f(d - 1.6)} 181 ${f(c + 2)} 181.6 ${c} 177.6` +
      `C${c} 156 ${f(a + (c - a) * .3)} 130 ${a} 104Z`);
  }
  v.vidro('ve', 'M42 62H58L64 108H36Z');
  // Manto, dos ombros à cintura, com a ponta caída à frente.
  v.par('ru', 'M46.4 58.4C39.4 60 33.6 64 32.2 72C30.4 84 29.4 98 30.4 110C31 122 29 134 26.4 144L34.6 151C38.6 138 40.6 124 40.2 110C39.8 94 42 76 48 63.4Z');
  v.parTinta('M37 68C34.6 82 34.4 98 35 110C35.2 122 33.6 132 31 142');
  v.vidro('ru', 'M36.6 116C44 122 58 122 64.6 113C66 124 62 137 54.6 147C49 137 41.6 126.4 36.6 116Z');
  v.tinta('M42 120.4C48 127 52 133 54.4 141', 'M50 121.4C54 126 56 131 56.6 137');
  livro(v, 37.4, 80, 25.2, 32, 'vi');
  v.par('pe', 'M34.6 97C33.4 103 35.6 109 41.4 110.4C43.4 110 43.6 107.6 41.8 106.4C43.8 105.6 43.8 103.2 41.8 102.4C43.4 101.2 43 98.8 40.8 98.4C38.6 98.2 36.4 97.8 34.6 97Z');
  halo(v, 50, 42, 20);
  rosto(v);
  return v;
}

// Corpo e patas sobre o livro, para o leão e o boi.
function corpoAlado(v, patas, capa) {
  v.vidro('ma', 'M32 88C30 116 32 140 36 158H64C68 140 70 116 68 88Z');
  v.par(patas, 'M36 92C32.6 108 33.6 130 35.4 150L46.8 150C46.2 134 47.4 118 48.8 104Z');
  v.parTinta('M40.6 108C39.6 122 40 136 40.8 148');
  livroAberto(v, 50, 157, 46, 24, capa);
}

// Marcos: o leão alado.
function marcos() {
  const v = new Vitral(186, 13);
  asas(v, ['ve', 'az', 'ou']);
  corpoAlado(v, 'ou', 'ru');
  v.par('ou', 'M32.8 152C30.8 158.6 33.4 162.6 40.6 162.6C47.8 162.6 50 158.6 47.8 151.6C44 148.4 36.6 148.6 32.8 152Z');
  v.parTinta('M37.6 155.4V161.8', 'M43 155.2V161.8');
  // Juba no peito, de baixo para cima.
  for (const [y, n, l] of [[98, 1, 10], [89, 2, 10], [80, 3, 10], [71, 4, 9.6], [62, 5, 9.2]]) {
    for (let i = 0; i < n; i++) v.vidro(n % 2 ? 'la' : 'ma', mecha(50 + (i - (n - 1) / 2) * l, y, l, 20));
  }
  halo(v, 50, 46, 25, { n: 20 });
  for (let i = 0; i < 18; i++) {
    const g = i * 20 + 10;
    v.vidro(i % 2 ? 'la' : 'ma', folha(...polar(50, 47, 8, g), ...polar(50, 47, 19, g + 7), 7.8));
  }
  v.par('ma', 'M43.6 38.6C39 39.6 35.4 36.4 36.4 31.4C40.6 30.6 44.8 33 45.6 37Z');
  v.vidro('ou2', 'M50 33.6C43.6 32.8 38.8 36.4 38.6 42.6C38.6 47.8 40.6 51.6 42 55.6C43.4 60.8 46.2 64 50 64C53.8 64 56.6 60.8 58 55.6C59.4 51.6 61.4 47.8 61.4 42.6C61.2 36.4 56.4 32.8 50 33.6Z');
  v.parTinta('M41 42C43.4 39.2 47 39.8 47.6 43.4L46.4 52.4', 'M50 58.4C48.6 60.8 45.4 60.6 44.2 58', 'M48 34.6C47.6 36.6 47.8 38 48.6 39.4');
  v.vidro('ru', 'M45.6 52.2C47 51.4 53 51.4 54.4 52.2L50 57Z').tinta('M50 57V58.6');
  v.par('br', elip(44.4, 45.4, 2.3, 1.6));
  v.cheio(circ(44.8, 45.4, 1.1), circ(55.2, 45.4, 1.1), circ(45.6, 55.4, .5), circ(44.4, 56.6, .5), circ(54.4, 55.4, .5), circ(55.6, 56.6, .5));
  return v;
}

// Lucas: o boi alado.
function lucas() {
  const v = new Vitral(186, 17);
  asas(v, ['vi', 'az', 'ou']);
  corpoAlado(v, 'ma', 've');
  v.par('br', 'M34.4 149C32.2 154 31.8 159 32.6 162.4H40.4L41 157L41.8 162.4H49.4C49.8 158 49 153 47.4 149C43 147 38.6 147 34.4 149Z');
  // Pescoço e barbela.
  v.vidro('ma2', 'M37.4 54C31.6 66 30.6 82 34 96C38 108 44 116 50 121C56 116 62 108 66 96C69.4 82 68.4 66 62.6 54Z');
  v.par('ma', 'M42 72C38.6 84 41 100 50 112V121C42.6 115 37 106 34 96C31.6 86 32 72 35 62Z');
  v.parTinta('M44.6 78C43.4 87 45.6 96 50 103', 'M46.8 79C46.6 85 47.8 90 50 94');
  halo(v, 50, 44, 21.5, { n: 18 });
  // Chifres e orelhas.
  v.par('br', 'M42.6 35.4C34.4 37.4 27.6 32.6 26.6 23.4C26 17.6 28.4 13 32 10.6C31 18.6 34.4 27 45 29.6Z');
  v.parTinta('M29 20.6L31.6 19.8', 'M30.6 26L33.4 24', 'M35 31.4L37 28.4');
  v.par('ma', 'M41.6 39.6C36 35.8 28.8 37.4 24.4 43.4C30.6 47.6 37.8 47.6 42 44.8Z').parTinta('M39 41.6C34.6 40.6 31 41.4 28.2 43.4');
  v.vidro('ma3', 'M50 29.6C43.4 29 39.4 32.6 39.6 38.6C39.8 47 43 55 43.6 63C44.2 69.4 46.4 72.4 50 72.4C53.6 72.4 55.8 69.4 56.4 63C57 55 60.2 47 60.4 38.6C60.6 32.6 56.6 29 50 29.6Z');
  v.vidro('pe1', 'M43.4 61C44.6 58.4 55.4 58.4 56.6 61C57.8 66 55.4 72.6 50 72.6C44.6 72.6 42.2 66 43.4 61Z');
  for (const x of [45.2, 54.8, 50]) v.vidro('la', mecha(x, 28.4, 6.6, 9.6));
  v.par('br', elip(44.6, 43.2, 2.2, 1.6));
  v.parTinta('M42 40.4C43.6 39 46 39.2 47.4 40.8', 'M47.4 45C47 50 47 54 47.6 58').tinta('M46.4 68.8C48.6 70 51.4 70 53.6 68.8');
  v.cheio(circ(45, 43.2, 1.1), circ(55, 43.2, 1.1), elip(47, 63.6, 1.2, .8), elip(53, 63.6, 1.2, .8));
  return v;
}

// João: a águia.
function joao() {
  const v = new Vitral(186, 4);
  asas(v, ['az', 've', 'ou']);
  for (const [dx, y] of [[18, 170], [-18, 170], [9.4, 178], [-9.4, 178], [0, 182]]) v.vidro('az', pena(50 + dx * .22, 118, 50 + dx, y, 10.4, { base: .5 }));
  const corpo = 'M42.6 55C36.4 62 33.4 74 34.4 87C35.4 101 42.6 114 50 121C57.4 114 64.6 101 65.6 87C66.6 74 63.6 62 57.4 55Z';
  v.vidro('ma2', corpo).recorte(corpo, () => {
    for (let k = 8; k >= 0; k--) for (let i = -3; i <= 3; i++) {
      v.vidro(k % 3 === 1 ? 'ou' : 'ma', escama(50 + i * 8.4 + (k % 2 ? 4.2 : 0), 52 + k * 7.2, 8.4, 11));
    }
  }).contorno(corpo);
  halo(v, 50, 43, 18);
  v.vidro('ma2', 'M43.8 34.2C48.6 30.6 55.6 31.6 59 36.6C62.6 42 62.6 51 60 59.6L56.6 65.6L54 61.4L50.2 67L46.8 61.4L43.4 65.6L40.4 59C42.6 55.4 44.2 51 43.6 46.4C42.4 42.6 42.4 37.8 43.8 34.2Z');
  v.vidro('ou1', 'M44 34C39 32.8 33 35.4 31.4 42.8C31 45.2 31.6 47.2 32.8 48.2C33 45.6 34.8 44 37.4 44C38.6 46.4 41 47.4 44.2 47C42.8 42.8 42.8 38 44 34Z');
  v.tinta('M37.4 44L42.8 43.6', 'M36.6 38.6L38 38.2');
  v.tinta('M43.6 38.4L51 36.2', 'M57.6 42C58.8 47 58 52.4 56.2 57', 'M53.6 44.6C54.6 49 54 53.6 52.6 58', 'M49.6 47C50.4 50.6 50 54.6 49 58', 'M46.4 50C46.6 53 46 55.6 45 58');
  v.cheio(circ(47.8, 39.8, 1.5));
  livro(v, 32, 127, 36, 25, 'ru');
  for (const x of [41, 59]) {
    v.vidro('ou1', poli([x - 3, 112], [x + 3, 112], [x + 3.4, 123], [x - 3.4, 123]));
    for (const d of [-3.9, 0, 3.9]) v.vidro('ou1', pena(x + d * .7, 120, x + d, 131.5, 4.1, { base: .8 }));
  }
  return v;
}

// O Espírito desce em doze línguas de fogo.
function atos() {
  const v = new Vitral(186, 37);
  for (const [r, giros] of [[47, [-42, 0, 42]], [76, [-34, -11.4, 11.4, 34]], [104, [-24, -12, 0, 12, 24]]]) for (const g of giros) {
    const [x, y] = polar(50, 66, r, 180 - g);
    const sentido = g < 0 ? -1 : 1;
    v.vidro('ru', chama(x, y + 15, 30, 14, sentido)).vidro('ou', chama(x, y + 13.4, 18, 7.6, sentido));
  }
  // Cauda estreita, separada das asas.
  for (const [dx, y] of [[8.6, 10.6], [-8.6, 10.6], [4.6, 6], [-4.6, 6], [0, 4]]) v.vidro('br', pena(50 + dx * .3, 40, 50 + dx, y, 6.2, { base: .6, ponta: .35 }));
  // Asas erguidas. As penas da ponta são as mais longas.
  const longas = [
    [24, 57, 4, 55], [23.6, 56, 3.4, 45.6], [23.6, 55, 4.4, 35.6], [24, 54, 7.4, 25.6], [25.4, 53, 12.6, 17],
    [28, 53, 19.4, 21.4], [31.6, 53.6, 25.6, 28.6], [35.4, 54, 31.4, 35.4], [39.6, 54, 37, 41.4],
  ];
  const curtas = [[27.4, 57.6, 13.6, 52.4], [27.6, 56.6, 14.4, 43.6], [29, 55.6, 18, 36], [32, 55, 24, 38.4], [35.6, 55, 30, 42.6], [39.4, 55, 35.6, 46.4]];
  for (const p of longas) v.par('br', pena(...p, 7.6, { base: .6, ponta: .3 }));
  for (const p of curtas) v.par('az3', pena(...p, 7, { base: .7, ponta: .35 }));
  v.par('br1', 'M46 58.6C40.6 65.4 31.4 67 23.6 63.4C18.4 61 17 55 20.8 51.6C26.4 57 36 56.4 44.8 48.6Z');
  v.vidro('br3', 'M46.4 62C42 54.6 41.4 45 45.4 36H54.6C58.6 45 58 54.6 53.6 62Z').tinta('M47.6 40C46.4 45 46.6 51 47.8 55', 'M52.4 40C53.6 45 53.4 51 52.2 55');
  halo(v, 50, 67, 14.5, { anel: ['ou', 'br'] });
  for (const g of [90, 180, 270]) v.vidro('ru', setor(50, 67, 4, 14.5, g - 12, g + 12));
  v.vidro('br3', 'M46.2 55C44.2 61.6 44.6 69.4 50 74.8C55.4 69.4 55.8 61.6 53.8 55Z');
  v.vidro('ou1', 'M47.8 72.8L50 79L52.2 72.8C50.8 74.4 49.2 74.4 47.8 72.8Z').cheio(circ(47.6, 66, 1), circ(52.4, 66, 1));
  return v;
}

// A espada e o livro.
function paulinas() {
  const v = new Vitral(54, 29);
  v.vidro('br', 'M24 42.6L88 43.2L97 46L88 48.8L24 49.4Z').tinta('M28 46H90');
  v.vidro('ou', 'M20.4 38.4C20.4 36.4 25.4 36.4 25.4 38.4V53.6C25.4 55.6 20.4 55.6 20.4 53.6Z', circ(6.2, 46, 3.6));
  v.vidro('ru', 'M9.6 44L20.4 43.4V48.6L9.6 48Z').tinta('M13 44V48', 'M16.6 43.6V48.4');
  livroAberto(v, 54, 5.4, 60, 29, 'ru');
  return v;
}

// A barca, com as chaves de Pedro na vela.
const CHAVE = [
  'M-1.7 -22H10.4V-18H7V-15H10.4V-11H1.7V13H-1.7Z',
  'M-6.4 18.4A6.4 6.4 0 1 1 6.4 18.4A6.4 6.4 0 1 1 -6.4 18.4ZM-3 18.4A3 3 0 1 0 3 18.4A3 3 0 1 0 -3 18.4Z',
];
function catolicas() {
  const v = new Vitral(142, 31);
  v.tinta('M50 14L9 84', 'M50 14L91 84');
  v.vidro('ma', ret(48.3, 12, 3.4, 82)).vidro('ou', 'M48.4 0H51.6V4.6H56.4V7.8H51.6V14H48.4V7.8H43.6V4.6H48.4Z');
  // Vela inflada, em cinco panos.
  const alto = t => [16 + 68 * t, 24.6 - 2.6 * Math.sin(t * Math.PI)];
  const baixo = t => [15 + 70 * t, 79 + 6 * Math.sin(t * Math.PI)];
  const barriga = t => 8 * (1 - 2 * t);
  for (let i = 0; i < 5; i++) {
    const [p, q] = [i / 5, (i + 1) / 5];
    const P = ([x, y]) => f(x) + ' ' + f(y);
    v.vidro('ru', `M${P(alto(p))}C${f(alto(p)[0] + barriga(p))} 40 ${f(baixo(p)[0] + barriga(p))} 62 ${P(baixo(p))}` +
      `L${P(baixo(q))}C${f(baixo(q)[0] + barriga(q))} 62 ${f(alto(q)[0] + barriga(q))} 40 ${P(alto(q))}Z`);
  }
  v.vidro('ma', 'M11.4 21.4C30 17.4 70 17.4 88.6 21.4V25.4C70 21.6 30 21.6 11.4 25.4Z');
  for (const [cor, espelho] of [['br', true], ['ou', false]]) for (const d of CHAVE) {
    v.vidro(cor, mover(mover(d, { espelho }), { x: 50, y: 52, g: espelho ? -38 : 38, s: 1.08 }));
  }
  ondas(v, 124, 0);
  v.vidro('ma', 'M4 80C8 101 24 118 50 118C76 118 92 101 96 80C91 86 85 90 78 92C60 96 40 96 22 92C15 90 9 86 4 80Z');
  v.vidro('ou', 'M4 80C9 86 15 90 22 92C40 96 60 96 78 92C85 90 91 86 96 80L95 85.6C90.6 90.6 85 94 78 96C60 100 40 100 22 96C15 94 9.4 90.6 5 85.6Z');
  v.tinta('M9.4 96.6C20 106 34 109.4 50 109.4C66 109.4 80 106 90.6 96.6');
  for (const x of [26, 38, 50, 62, 74]) v.vidro('ru', circ(x, 103.4 - Math.abs(x - 50) * .1, 2.7));
  v.par('ou', circ(4.8, 77.6, 3.6)).parTinta('M4.8 77.6C5.8 76.4 7 77.6 6 79');
  ondas(v, 133, 10);
  ondas(v, 142, 0);
  return v;
}

// O Cordeiro de pé sobre o livro dos sete selos.
function apocalipse() {
  const v = new Vitral(144, 41);
  v.vidro('br', ret(13, 108, 74, 7)).tinta('M15 110.4H85', 'M15 112.8H85');
  v.vidro('ou', ret(10, 104.6, 80, 4.4)).vidro('vi', ret(10, 115, 80, 27)).vidro('ou', ret(10, 138.6, 80, 4.4));
  for (let x = 18.5; x < 87; x += 10.5) {
    v.vidro('ou', ret(x - 1.4, 104.6, 2.8, 18)).vidro('ru', circ(x, 126, 4.4));
    v.tinta(`M${x} 123.6V128.4M${f(x - 2.4)} 126H${f(x + 2.4)}`);
  }
  // Estandarte.
  v.vidro('ou', poli([22.6, 104.6], [25.4, 104.6], [60.4, 7], [57.8, 6]));
  v.vidro('br3', 'M57.4 11.4C67 7 75 15.6 85 11L95.6 14.6L88 21L93.8 28.6C80.6 32 70 24.6 51 30Z');
  v.vidro('ru', 'M66.6 9.8L71 10.8L67 27.6L62.4 27.6Z', 'M55 17.8C66 14.6 77 22 89 18.6L88 21L89.6 23C77 26.4 66 18.8 53.6 22.4Z');
  v.vidro('ou', 'M58.4 -.6L61.2 .4L60 3.8L63.4 5L62.4 7.8L58.9 6.6L57.8 9.8L55 8.8L56.2 5.6L52.8 4.4L53.8 1.6L57.2 2.8Z');
  // Patas, cauda e lã.
  v.vidro('br1', 'M63.4 88H70.4C70.8 94 69.6 98 70 104.6H65C65 99 63.6 94 63.4 88Z', 'M72 86L81 84C81.6 91 79.8 96 80.4 104.6H75.2C75.2 98 73 93 72 86Z',
    'M42 88L48.8 89C48.2 95 48.4 99 48.4 104.6H43.6C43.8 99 42 94 42 88Z');
  v.vidro('br2', 'M82.6 66C90 67.4 92.6 77 89 86C85.4 84 83 78 82 72Z');
  function la(contorno, linhas, porLinha, x, y, l) {
    v.vidro('br', contorno).recorte(contorno, () => {
      for (let k = linhas - 1; k >= 0; k--) for (let i = 0; i < porLinha; i++) {
        v.vidro('br', escama(x + i * l + (k % 2 ? l / 2 : 0), y + k * 7.4, l, 10.6));
      }
    }).contorno(contorno);
  }
  la('M34 62C42 54 60 53 72 57C81 60 86.4 68 85 77C83.8 85 79 90 73 91.4C62 93.6 52 93.6 42 91.4C34 89.4 29.6 82 30 74C30.4 69 31.6 65 34 62Z', 6, 8, 32, 50, 8);
  // Pata que segura a haste.
  v.vidro('br3', 'M33.6 77C31 83 27 85.4 21 85L20.4 90C26 91.4 28.4 90.8 31.6 89.6C36 88 39.6 85.6 42 82Z').tinta('M23.6 85.2L23 90.4');
  halo(v, 32, 46, 17, { anel: ['ou', 'br'] });
  for (const g of [0, 90, 270]) v.vidro('ru', setor(32, 46, 4, 17, g - 12, g + 12));
  la('M30.6 76C26.6 68 26 60 28.4 51L42.6 47C47.4 54 48.4 62 45.6 70C42 77 35.6 79.6 30.6 76Z', 4, 4, 26, 48, 7.6);
  v.vidro('br3', 'M37.6 38.6C32.4 36 26.4 37.8 21.8 43C18.8 46.6 15.6 49.4 16.2 52.6C17.2 56 22 55.8 26.2 55C31 56 36.6 55 39.4 50.6C41.4 46.4 41 41 37.6 38.6Z');
  v.vidro('br1', 'M36 40.4C41.6 38.6 46.8 42 49 47.8C44 49.4 38.4 47.6 35.8 43.8Z');
  v.tinta('M38.6 42.8C41.6 42.8 44.2 44.2 46 46.4', 'M16.8 51.6C18.8 52.6 21.4 52.2 23.4 50.6', 'M25.6 41.6C27.4 40.4 29.6 40.4 31 41.4');
  v.cheio(circ(28.6, 44.4, 1.45), circ(18.6, 48.8, .6));
  return v;
}

export const figuras = {
  pentateuco, poeticos, maiores, menores,
  evangelhos, mateus, marcos, lucas, joao, 'atos-dos-apostolos': atos, paulinas, catolicas, apocalipse,
};
