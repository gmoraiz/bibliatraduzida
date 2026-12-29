// Figuras das janelas e de alguns livros, apoiadas no peitoril.
// A ordem das peças é a ordem de pintura.
import { evangelhos } from './evangelhos.js';
import { menores } from './profetas.js';
import { Vitral, chama, circ, escama, espelhar, f, folha, mover, pena, polar, poli, ret, setor } from './vidro.js';

// ── Peças comuns ──
function halo(v, x, y, r, { anel = ['br', 'ru'], n = 16 } = {}) {
  const passo = 360 / n;
  v.vidro('ou2', circ(x, y, r));
  for (let i = 0; i < n; i++) v.vidro(anel[i % 2], setor(x, y, r * .8, r, i * passo, (i + 1) * passo));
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

// ── Novo Testamento ──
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
  evangelhos, 'atos-dos-apostolos': atos, paulinas, catolicas, apocalipse,
};
