// Vidro de fundo de cada janela. Salvo a iluminura do Pentateuco, tem 500 de altura.
// A parte de cima é cortada conforme a altura da tela.
import { pentateuco } from './pentateuco.js';
import { Vitral, circ, f, mover, poli, polar, ret, setor } from './vidro.js';

const X0 = 9.6;
const X1 = 90.4;
const L = X1 - X0;
const MIOLO = `M${X0} 0H${X1}V500H${X0}Z`;

// Vidros compridos dos dois lados, separados por contas.
function cercadura(v, [a, b]) {
  return v.juntar(() => {
    for (let y = 500, i = 0; y > 0; y -= 20, i++) {
      v.par(i % 2 ? b : a, ret(4, y - 16, X0 - 4, 16)).par('br', ret(4, y - 20, X0 - 4, 4));
    }
  });
}

const fora = pontos => pontos.every(([x]) => x < X0) || pontos.every(([x]) => x > X1) ||
  pontos.every(([, y]) => y < 0) || pontos.every(([, y]) => y > 500);

// Glória com 14 raios largos e um fio de luz entre eles, em anéis em torno de (50, cy).
function gloria(v, cy, cores, aneis) {
  const passo = 360 / 14;
  const fio = passo * .1;
  v.recorte(MIOLO, () => {
    for (let j = 0; j < aneis.length - 1; j++) for (let i = 0; i < 14; i++) {
      const g = 12.86 + i * passo;
      const raio = [g - passo / 2 + fio, g + passo / 2 - fio, cores[(i + j) % cores.length]];
      const luz = [g + passo / 2 - fio, g + passo / 2 + fio, 'ou'];
      for (const [a, b, cor] of [raio, luz]) {
        const cantos = [aneis[j], aneis[j + 1]].flatMap(r => [a, (a + b) / 2, b].map(x => polar(50, cy, r, x)));
        if (!fora(cantos)) v.vidro(cor, setor(50, cy, aneis[j], aneis[j + 1], a, b));
      }
    }
    v.vidro('ou', circ(50, cy, aneis[0]));
  });
  return v;
}

// A árvore de Jessé. Duas cepas sobem pelos lados, com parras, uvas e as coroas dos reis.
const PARRA = 'M0 0C-2 -2 -5 -1.6 -7.4 -3.6C-5.4 -5.4 -6.4 -7.4 -8 -9.4C-5.6 -9.6 -4.6 -10.8 -4.2 -13.2C-2.2 -12.6 -1 -14 0 -17' +
  'C1 -14 2.2 -12.6 4.2 -13.2C4.6 -10.8 5.6 -9.6 8 -9.4C6.4 -7.4 5.4 -5.4 7.4 -3.6C5 -1.6 2 -2 0 0Z';
const UVAS = [[0, 12.6], [-2.2, 9], [2.2, 9], [-4.4, 5.4], [0, 5.4], [4.4, 5.4], [-2.3, 1.8], [2.3, 1.8]];
function historicos() {
  const v = new Vitral(500, 22);
  const onda = 84;
  const cepa = y => 20.2 + 5.2 * Math.sin((500 - y) / onda * Math.PI * 2);
  function trecho(y0, y1) {
    const ida = [];
    const volta = [];
    for (let k = 0; k <= 8; k++) {
      const y = y0 + (y1 - y0) * k / 8;
      ida.push([cepa(y) - 1.5, y]);
      volta.unshift([cepa(y) + 1.5, y]);
    }
    return poli(...ida, ...volta);
  }
  v.recorte(MIOLO, () => {
    v.vidro('az2', MIOLO);
    for (let y = 500; y > -40; y -= 42) v.par('az', ret(X0, y - 42, 21.4, 42)).vidro('az', ret(31, y - 21, 38, 42));
    v.par('br', 'M50 500V494.4C40 494.4 29 492.6 20.6 481.6L17.4 484.6C25 496 36 500 50 500Z');
    for (let y = 484, i = 0; y > -40; y -= onda / 2, i++) {
      const meio = y - 26;
      const x = cepa(meio);
      // Onde a cepa vai para dentro sobra espaço fora dela, e o contrário.
      if (i % 4 === 0) {
        for (const [a, b] of UVAS) v.par('vi', circ(15.6 + a * .92, meio - 4 + b, 2.25));
      } else if (i % 2 === 0) {
        const coroa = d => mover(d, { x: 15.6, y: meio + 6, s: .34 });
        v.par('ou', coroa('M-15 0L-18 -17L-8 -9L0 -22L8 -9L18 -17L15 0Z')).par('ru', coroa('M-15 0H15V7H-15Z'));
      }
      if (i % 2 === 0) {
        const parra = d => mover(d, { x: x + .6, y: meio + 9, g: 58, s: .74 });
        v.par('ve', parra(PARRA)).parTinta(parra('M0 0V-11.4'));
      } else {
        const parra = d => mover(d, { x: x + 1, y: meio + 8, g: 52, s: .98 });
        v.par('ve', parra(PARRA), mover(PARRA, { x: x - .6, y: meio - 6, g: -70, s: .5 }));
        v.parTinta(parra('M0 0V-11.4M0 -4L-4.4 -8M0 -4L4.4 -8'));
      }
      v.par('br', trecho(y, y - onda / 2));
    }
  });
  return cercadura(v, ['ru', 'vi']);
}

// Losangos com os lírios do Cântico dos Cânticos.
const LIRIO = 'M-1.1 9L-1.7 2.6C-4 3.6 -7 1.6 -6.6 -1.6C-6.2 -4.2 -3 -4.4 -2.6 -2C-2.4 -3.8 -2.2 -6.4 0 -9.6' +
  'C2.2 -6.4 2.4 -3.8 2.6 -2C3 -4.4 6.2 -4.2 6.6 -1.6C7 1.6 4 3.6 1.7 2.6L1.1 9Z';
function poeticos() {
  const v = new Vitral(500, 23);
  const losango = (x, y, l, a) => poli([x, y - a], [x + l, y], [x, y + a], [x - l, y]);
  v.recorte(MIOLO, () => {
    for (let j = -1; j < 23; j++) for (let i = -1; i < 3; i++) {
      const x = X0 + L / 4 + i * L / 2 + (j % 2 ? L / 4 : 0);
      const y = 500 - j * 23;
      v.vidro(j % 2 ? 've' : 'az', losango(x, y, L / 4, 23));
      if (j % 2 === 0 && i >= 0 && i < 2) v.vidro('ou', mover(LIRIO, { x, y: y + .6 }));
      const no = y - 23;
      v.vidro('ru', poli([x, no - 3.4], [x + 3, no], [x, no + 3.4], [x - 3, no]));
    }
  });
  return cercadura(v, ['ru', 'az']);
}

// As rodas de Ezequiel ficam como marca-d'água no pergaminho de Isaías.
function maiores() {
  const v = new Vitral(500, 24);
  const r = L / 2;
  const h = r * Math.sqrt(3) / 2;
  const arco = (x, y) => `A${f(r)} ${f(r)} 0 0 1 ${f(x)} ${f(y)}`;
  v.recorte(MIOLO, () => {
    for (let k = 14; k >= 0; k--) v.vidro(k % 2 ? 'ru' : 'az', ret(X0, 460 - k * r - r / 2, L, r));
    for (let k = 0; k < 13; k++) {
      const y = 456 - k * r;
      v.par('vi', `M50 ${f(y + r)}${arco(X0, y)}L${X0} ${f(y + r)}Z`);
      v.vidro(k % 2 ? 'az' : 'ru', `M${f(50 - h)} ${f(y + r / 2)}${arco(50 + h, y + r / 2)}${arco(50 - h, y + r / 2)}Z`);
      v.contorno(circ(50, y, r));
    }
  });
  // Os brotos do V de Dijon sobem pelas duas margens.
  v.par('ou2', ret(4, 0, 5.6, 500));
  for (let y = 500; y > 0; y -= 32) {
    v.par('ve1', ret(4.8, y - 32, 4, 32));
    v.par('ou3', mover('M6.8 0Q2 -8 6.8 -16Q11.6 -24 6.8 -32Q9 -24 6.8 -16Q4.6 -8 6.8 0Z', { y }));
    v.par('ru2', circ(6.8, y - 16, 2.1));
  }
  return v;
}

// A mandorla de Dijon se repete na trama do vidro. Nas junções, rubis e folhas.
function menores() {
  const v = new Vitral(500, 25);
  const ogiva = (x, y, l, a) => `M${x} ${y - a}Q${x + 2 * l} ${y} ${x} ${y + a}Q${x - 2 * l} ${y} ${x} ${y - a}Z`;
  v.recorte(MIOLO, () => {
    v.vidro('ve1', MIOLO);
    for (let y = 480; y > -40; y -= 68) {
      v.par('ve2', ogiva(10, y, 12, 34));
      v.vidro('ou2', ogiva(50, y, 28, 34));
      v.vidro('ve3', ogiva(50, y, 24, 30));
      v.par('br2', ogiva(10, y + 34, 12, 21));
      v.par('ru2', ogiva(10, y + 34, 6, 12));
      v.par('ou2', circ(22, y, 3));
      v.vidro('ru2', poli([50, y - 42], [58, y - 34], [50, y - 26], [42, y - 34]));
    }
  });
  return cercadura(v, ['ve', 'ru']);
}

// O mesmo nicho para os Evangelhos, cada evangelista e Atos, com colunas douradas, losangos e piso de pedra.
// Os losangos são azul-claros, com poucas peças rosadas e douradas, para a figura e os nomes continuarem à frente.
export function nicho() {
  const v = new Vitral(500, 30);
  const x0 = 15;
  const x1 = 100 - x0;
  const l = (x1 - x0) / 5;
  const a = 20;
  const piso = 482;
  v.liso('ce2', MIOLO).juntar(() => {
    for (let j = 0; piso - j * a / 2 > -a; j++) for (let i = 0; i < 6; i++) {
      const x = x0 + (i + (j % 2 ? 0 : .5)) * l;
      const y = piso - j * a / 2;
      if (x > x1) continue;
      const lado = Math.round(Math.abs(x - 50) / l * 2); // distância do eixo, em meios losangos
      const cor = j % 12 === 6 && !(lado % 4) ? 'ro2' : j % 12 === 0 && lado === 2 ? 'am2' : ['ce1', 'ce2', 'ce3', 'ce2'][(j + lado) / 2 % 4];
      if (cor !== 'ce2') v.liso(cor, poli([x, y - a / 2], [x + l / 2, y], [x, y + a / 2], [x - l / 2, y]));
    }
  });
  // Cada linha da malha sobe em zigue-zague, de uma coluna à outra.
  const malha = [];
  for (let i = 0; i <= 5; i++) for (const s of [-1, 1]) {
    let losangos = s > 0 ? 5 - i : i;
    if (!losangos) continue;
    let d = `M${f(x0 + i * l)} ${piso}`;
    for (let y = piso, lado = s; y > 0; losangos = 5, lado = -lado) {
      y -= losangos * a;
      d += `L${lado > 0 ? x1 : x0} ${f(y)}`;
    }
    malha.push(d);
  }
  v.tinta(malha);
  v.vidro('gr3', ret(X0, piso, L, 500 - piso)).tinta(`M37 ${piso}L35 500`, `M63 ${piso}L65 500`);
  for (const x of [X0, x1]) v.liso('ou2', ret(x, 0, 5.4, 490)).liso('br3', ret(x, 0, 1.8, 490)).liso('ma3', ret(x + 4.2, 0, 1.2, 490));
  v.parTinta(`M${x0} 0V487`).par('ou', ret(X0, 487, 6.2, 3.4), ret(X0, 490.4, 7.2, 9.6));
  return cercadura(v, ['ve', 'ru']);
}

// A luz do caminho de Damasco fica como marca-d'água no pergaminho.
function paulinas() {
  const v = new Vitral(500, 27);
  const cy = -40;
  const aneis = [30, 110, 176, 236, 292, 344, 394, 442, 488, 560];
  v.recorte(MIOLO, () => {
    for (let j = 0; j < aneis.length - 1; j++) for (let i = -4; i <= 4; i++) {
      const g = i * 6.4;
      for (const [a, b, cor] of [[g - 2.6, g + 2.6, (i + j) % 2 ? 'ru' : 'vi'], [g + 2.6, g + 3.8, 'ou']]) {
        const cantos = [aneis[j], aneis[j + 1]].flatMap(r => [a, b].map(x => polar(50, cy, r, 180 - x)));
        if (cantos.every(([x]) => x < X0) || cantos.every(([x]) => x > X1)) continue;
        v.vidro(cor, setor(50, cy, aneis[j], aneis[j + 1], 180 - b, 180 - a));
      }
    }
  });
  // Um filete de ouro acompanha as lancetas de vidro até o peitoril.
  v.par('ou2', ret(4, 0, 5.6, 500));
  v.vidro('ou2', ret(X0, 496, L, 4));
  v.juntar(() => {
    for (let y = 500; y > 0; y -= 20) {
      v.par('az1', ret(4.3, y - 20, 4, 20));
      v.par('ru2', poli([4.3, y - 20], [8.3, y - 20], [8.3, y - 13], [6.3, y - 9], [4.3, y - 13]));
      v.par('ou3', poli([6.3, y - 14], [8.3, y - 10], [6.3, y - 6], [4.3, y - 10]));
    }
    for (let x = 10; x < 90; x += 10) {
      v.vidro('az1', ret(x, 497.5, 10, 2.5));
      v.vidro('ru2', poli([x + 2, 498], [x + 5, 496.5], [x + 8, 498], [x + 5, 500]));
    }
  });
  return v;
}

// A rede dos pescadores.
function catolicas() {
  const v = new Vitral(500, 28);
  const malha = L / 3;
  function porMalha(desenhar) {
    for (let j = 0; j < 25; j++) for (let i = -1; i < 4; i++) {
      desenhar(X0 + i * malha + (j % 2 ? malha / 2 : 0), 500 - j * 22, i + j);
    }
  }
  v.recorte(MIOLO, () => {
    v.vidro('az1', MIOLO);
    porMalha((x, y, n) => {
      const P = (t, a) => f(x + malha * t) + ' ' + f(y + 22 * a);
      v.vidro(['az', 'az', 've'][(n + 30) % 3],
        `M${P(0, -1)}C${P(0, -.2)} ${P(.22, .1)} ${P(.5, .34)}C${P(.78, .1)} ${P(1, -.2)} ${P(1, -1)}Z`);
    });
    porMalha((x, y) => v.vidro('ou', circ(x + malha / 2, y + 6.6, 1.7)));
  });
  return cercadura(v, ['ru', 'az']);
}

// A glória do Cordeiro.
function apocalipse() {
  const v = gloria(new Vitral(500, 29), 404, ['vi', 'az', 'vi'], [20, 58, 98, 144, 198, 262, 338, 430]);
  return cercadura(v, ['ru', 've']);
}

export const campos = {
  pentateuco, historicos, poeticos, maiores, menores,
  evangelhos: nicho, 'atos-dos-apostolos': nicho, paulinas, catolicas, apocalipse,
};
