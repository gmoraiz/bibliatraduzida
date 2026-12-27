// Abreviações do Lecionário brasileiro. As dos índices de 1950 não são unívocas.
const livros = {
  Gn: 'genesis', Ex: 'exodo', Lv: 'levitico', Nm: 'numeros', Dt: 'deuteronomio',
  Js: 'josue', Jz: 'juizes', Rt: 'rute', '1Sm': '1-samuel', '2Sm': '2-samuel',
  '1Rs': '1-reis', '2Rs': '2-reis', '1Cr': '1-cronicas', '2Cr': '2-cronicas',
  Esd: 'esdras', Ne: 'neemias', Tb: 'tobias', Jt: 'judite', Est: 'ester',
  '1Mc': '1-macabeus', '2Mc': '2-macabeus', Jó: 'jo', Sl: 'salmos',
  Pr: 'proverbios', Prv: 'proverbios', Ecl: 'eclesiastes', Ct: 'cantico-dos-canticos',
  Sb: 'sabedoria', Eclo: 'eclesiastico', Is: 'isaias', Jr: 'jeremias', Lm: 'lamentacoes',
  Br: 'baruc', Ez: 'ezequiel', Dn: 'daniel', Os: 'oseias', Jl: 'joel',
  Am: 'amos', Ab: 'abdias', Jn: 'jonas', Mq: 'miqueias', Na: 'naum',
  Hab: 'habacuc', Hc: 'habacuc', Sf: 'sofonias', Ag: 'ageu', Zc: 'zacarias', Ml: 'malaquias',
  Mt: 'mateus', Mc: 'marcos', Lc: 'lucas', Jo: 'joao', At: 'atos-dos-apostolos',
  Rm: 'romanos', '1Cor': '1-corintios', '2Cor': '2-corintios', Gl: 'galatas',
  Ef: 'efesios', Fl: 'filipenses', Cl: 'colossenses', '1Ts': '1-tessalonicenses',
  '2Ts': '2-tessalonicenses', '1Tm': '1-timoteo', '2Tm': '2-timoteo', Tt: 'tito',
  Fm: 'filemon', Hb: 'hebreus', Tg: 'tiago', '1Pd': '1-pedro', '2Pd': '2-pedro',
  '1Jo': '1-joao', '2Jo': '2-joao', '3Jo': '3-joao', Jd: 'judas', Ap: 'apocalipse',
};

export function separarReferencia(texto) {
  const inicio = texto.search(/\(\s*R\s*[.:]|\s+\(\d+[a-z]+\)$/i);
  const base = (inicio < 0 ? texto : texto.slice(0, inicio)).trim();
  return {
    base: base.replace(/\s*\((?:gr|hebr)\..*?\)\s*$/i, '').trim(),
    refrao: inicio < 0 ? null : texto.slice(inicio).trim(),
  };
}

export function chave(texto) {
  return separarReferencia(texto).base.replace(/[–—]/g, '-').replace(/\s+/g, '');
}

function limite(texto, anterior) {
  const m = texto.match(/^(?:(\d+),)?(\d+)([a-z]*)$/);
  if (!m) throw new Error('Limite não reconhecido em ' + texto);
  const capitulo = Number(m[1] || anterior);
  const versiculo = Number(m[2]);
  if (!capitulo || !versiculo) throw new Error('Capítulo ou versículo ausente em ' + texto);
  return m[3] ? [capitulo, versiculo, m[3]] : [capitulo, versiculo];
}

// Os grupos conservam a ordem, mesmo em "3ac-4.3b". O ponto indica
// uma divisão da citação, que nem sempre coincide com uma estrofe.
export function interpretar(texto) {
  const { base, refrao } = separarReferencia(texto);
  const m = base.match(/^(\d?\s*[\p{L}]+)\s*(\d.*)$/u);
  const sigla = m?.[1].replace(/\s/g, '');
  const livro = livros[sigla];
  if (!livro) throw new Error('Livro desconhecido em ' + texto);
  const trechos = [];
  let grupo = 0;
  const series = m[2].replace(/[–—]/g, '-').replace(/\s+e\s+(?=\d+\(\d+\),)/g, ';');
  for (let serie of series.split(';')) {
    serie = serie.trim();
    let salmo;
    if (livro === 'salmos') {
      const s = serie.match(/^(?:Sl\s*)?(\d+)([AB])?\s*(?:\((\d+)[AB]?\))?\s*,\s*(.*)$/);
      if (!s) throw new Error('Numeração de salmo ambígua em ' + texto);
      const n = Number(s[1]);
      const equivalente = n === 9 && s[2] === 'B' ? 10 :
        n === 113 && s[2] === 'B' ? 115 :
        n <= 9 || n >= 147 ? n : n === 114 ? 116 : n + 1;
      // O primeiro número é o litúrgico. A designação B nem sempre é
      // a segunda metade de um arquivo, p.ex. Sl 18B(19).
      salmo = Number(s[3]) || equivalente;
      if (salmo !== equivalente) throw new Error('Rever a dupla numeração de ' + texto);
      serie = n + ',' + s[4];
    }
    let capitulo = ['Jd', 'Fm', '2Jo', '3Jo', 'Ab'].includes(sigla) ? 1 : null;
    for (const estrofe of serie.trim().split('.')) {
      grupo++;
      for (const intervalo of estrofe.trim().split(/\s+e\s+/)) {
        const lados = intervalo.replace(/\s+/g, '').split('-');
        if (lados.length > 2) throw new Error('Intervalo ambíguo em ' + texto);
        const de = limite(lados[0], capitulo);
        const ate = lados.length === 2 ? limite(lados[1], de[0]) : [...de];
        if (de[0] > ate[0] || (de[0] === ate[0] && de[1] > ate[1])) {
          throw new Error('Intervalo invertido em ' + texto);
        }
        capitulo = ate[0];
        trechos.push({ de, ate, grupo, ...(salmo ? { salmo } : {}) });
      }
    }
  }
  return { livro, trechos, refrao };
}
