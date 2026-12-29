// Ferramentas de desenho dos vitrais. Cada janela tem 100 unidades de largura.
// Vidro é a peça colorida com contorno de chumbo. Tinta é o traço pintado sobre ela.

// Uma casa decimal basta no tamanho em que as janelas aparecem.
export const f = v => String(+(+v).toFixed(1));
const rad = graus => graus * Math.PI / 180;

function ler(d) {
  return [...d.matchAll(/([MLCQAZHV])([^MLCQAZHV]*)/g)]
    .map(([, comando, numeros]) => [comando, ...(numeros.match(/-?\d*\.?\d+(?:e-?\d+)?/g) || []).map(Number)]);
}

// Gira g graus em torno de (cx, cy), escala, espelha e desloca um caminho.
export function mover(d, { x = 0, y = 0, s = 1, g = 0, cx = 0, cy = 0, espelho = false } = {}) {
  const co = Math.cos(rad(g));
  const se = Math.sin(rad(g));
  let ax = 0;
  let ay = 0;
  function ponto(px, py) {
    [ax, ay] = [px, py];
    const u = (px - cx) * (espelho ? -s : s);
    const v = (py - cy) * s;
    return [cx + u * co - v * se + x, cy + u * se + v * co + y];
  }
  return ler(d).map(([c, ...n]) => {
    const r = [];
    if (c === 'H') return 'L' + ponto(n[0], ay).map(f).join(' ');
    if (c === 'V') return 'L' + ponto(ax, n[0]).map(f).join(' ');
    if (c === 'A') {
      for (let i = 0; i < n.length; i += 7) {
        const [rx, ry, eixo, maior, sentido] = n.slice(i, i + 5);
        r.push(rx * s, ry * s, eixo, maior, espelho ? 1 - sentido : sentido, ...ponto(n[i + 5], n[i + 6]));
      }
    } else {
      for (let i = 0; i < n.length; i += 2) r.push(...ponto(n[i], n[i + 1]));
    }
    return c + r.map(f).join(' ');
  }).join('');
}
export const espelhar = d => mover(d, { espelho: true, cx: 50 });

// ── Formas ──
export const poli = (...pontos) => 'M' + pontos.map(([x, y]) => f(x) + ' ' + f(y)).join('L') + 'Z';
export const ret = (x, y, l, a) => poli([x, y], [x + l, y], [x + l, y + a], [x, y + a]);
export function elip(cx, cy, rx, ry) {
  const meia = x => `A${f(rx)} ${f(ry)} 0 1 1 ${f(x)} ${f(cy)}`;
  return `M${f(cx - rx)} ${f(cy)}${meia(cx + rx)}${meia(cx - rx)}Z`;
}
export const circ = (cx, cy, r) => elip(cx, cy, r, r);

// Ângulos em graus, com 0 para cima e sentido horário.
export const polar = (cx, cy, r, g) => [cx + r * Math.sin(rad(g)), cy - r * Math.cos(rad(g))];
export function setor(cx, cy, r1, r2, g1, g2) {
  const canto = (r, g) => polar(cx, cy, r, g).map(f).join(' ');
  const maior = g2 - g1 > 180 ? 1 : 0;
  const dentro = r1 ? `A${f(r1)} ${f(r1)} 0 ${maior} 0 ${canto(r1, g1)}` : '';
  return `M${canto(r2, g1)}A${f(r2)} ${f(r2)} 0 ${maior} 1 ${canto(r2, g2)}L${canto(r1, g2)}${dentro}Z`;
}

// Régua ao longo do segmento: t anda da base à ponta e n se afasta para o lado.
function regua(x0, y0, x1, y1) {
  const L = Math.hypot(x1 - x0, y1 - y0);
  const ux = (x1 - x0) / L;
  const uy = (y1 - y0) / L;
  return [L, (t, n) => f(x0 + ux * L * t - uy * n) + ' ' + f(y0 + uy * L * t + ux * n)];
}

// Pena da base (x0, y0) à ponta arredondada (x1, y1). b desloca a barriga para um lado.
export function pena(x0, y0, x1, y1, larg, { base = .55, b = 0, ponta = .5 } = {}) {
  const [L, P] = regua(x0, y0, x1, y1);
  const h = larg / 2;
  const r = h * 1.25 / L;
  return `M${P(0, -h * base)}C${P(.3, -h + b * .6)} ${P(.6, -h + b)} ${P(1 - r, -h + b * .4)}` +
    `C${P(1 - r * .35, -h * .98)} ${P(1, -h * ponta)} ${P(1, 0)}C${P(1, h * ponta)} ${P(1 - r * .35, h * .98)} ${P(1 - r, h + b * .4)}` +
    `C${P(.6, h + b)} ${P(.3, h + b * .6)} ${P(0, h * base)}Z`;
}
// Folha pontuda dos dois lados.
export function folha(x0, y0, x1, y1, larg) {
  const [, P] = regua(x0, y0, x1, y1);
  const h = larg * .68;
  return `M${P(0, 0)}C${P(.22, -h)} ${P(.62, -h)} ${P(1, 0)}C${P(.62, h)} ${P(.22, h)} ${P(0, 0)}Z`;
}
// Chama em S. O sentido 1 curva a ponta para a direita e o -1, para a esquerda.
export function chama(x, y, alt, larg, sentido = 1) {
  const P = (u, v) => f(x + larg * sentido * u) + ' ' + f(y - alt * v);
  return `M${P(0, 0)}C${P(-.52, .06)} ${P(-.62, .34)} ${P(-.3, .54)}C${P(-.08, .68)} ${P(-.12, .84)} ${P(.06, 1)}` +
    `C${P(.1, .86)} ${P(.34, .72)} ${P(.44, .5)}C${P(.58, .26)} ${P(.42, .05)} ${P(0, 0)}Z`;
}
// Escama presa pelo alto, com centro em cx.
export function escama(cx, y, l, a) {
  const P = (u, v) => f(cx + l * u) + ' ' + f(y + a * v);
  return `M${P(-.5, 0)}L${P(-.5, .45)}C${P(-.5, .85)} ${P(-.2, 1)} ${P(0, 1)}C${P(.2, 1)} ${P(.5, .85)} ${P(.5, .45)}L${P(.5, 0)}Z`;
}

// O sorteio parte sempre da mesma semente, para o vidro ter a mesma variação de tom.
function sorteio(semente) {
  let s = semente * 2654435761 >>> 0;
  return () => {
    s = s + 0x6D2B79F5 | 0;
    let t = Math.imul(s ^ s >>> 15, 1 | s);
    t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t;
    return ((t ^ t >>> 14) >>> 0) / 4294967296;
  };
}

// Duas cenas podem estar no documento ao mesmo tempo. Cada recorte tem o próprio id.
let recortes = 0;

// Junta as peças de um desenho. Os métodos aceitam caminhos soltos ou em listas.
// Cores: az azul, ru rubi, la laranja, ou ouro, ve verde, br branco, ma marrom,
// vi violeta, pe pele e gr cinza-claro. Um dígito no fim fixa um dos três tons.
export class Vitral {
  #pecas = [];
  #juntas = null;
  #sortear;

  constructor(alt, semente) {
    this.alt = alt;
    this.#sortear = sorteio(semente);
  }
  #riscar(classe, ds) {
    const d = ds.flat().join('');
    if (this.#juntas) this.#juntas.set(classe, (this.#juntas.get(classe) ?? '') + d);
    else this.#pecas.push(`<path class="${classe}" d="${d}"/>`);
    return this;
  }
  // Um caminho só por cor, para pesar menos na página. Serve quando nenhuma peça cobre outra.
  juntar(desenhar) {
    this.#juntas = new Map();
    desenhar();
    const juntas = this.#juntas;
    this.#juntas = null;
    for (const [classe, d] of juntas) this.#riscar(classe, [d]);
    return this;
  }
  vidro(cor, ...ds) {
    for (const d of ds.flat()) this.#riscar(/\d$/.test(cor) ? cor : cor + (1 + Math.floor(this.#sortear() * 3)), [d]);
    return this;
  }
  par(cor, ...ds) {
    for (const d of ds.flat()) this.vidro(cor, d, espelhar(d));
    return this;
  }
  // Tom dentro de uma peça, sem contorno de chumbo.
  liso(cor, ...ds) { return this.#riscar(cor + ' liso', ds); }
  tinta(...ds) { return this.#riscar('tinta', ds); }
  parTinta(...ds) { return this.tinta(ds.flat().flatMap(d => [d, espelhar(d)])); }
  cheio(...ds) { return this.#riscar('cheio', ds); }
  contorno(...ds) { return this.#riscar('contorno', ds); }
  recorte(d, desenhar) {
    const id = 'recorte-' + ++recortes;
    this.#pecas.push(`<clipPath id="${id}"><path d="${d}"/></clipPath><g clip-path="url(#${id})">`);
    desenhar();
    this.#pecas.push('</g>');
    return this;
  }
  get svg() { return this.#pecas.join(''); }
}
