// Numeração hebraica com as inscrições contadas como na NABRE.
// Os números de destino são as âncoras de readingVerses, exclusivas de 1950.
// Fontes e limites do mapeamento em docs/liturgia/salmos.md.
const lastVerse = [
  6, 12, 9, 9, 13, 11, 18, 10, 21, 18,
  7, 9, 6, 7, 5, 11, 15, 51, 15, 10,
  14, 32, 6, 10, 22, 12, 14, 9, 11, 13,
  25, 11, 22, 23, 28, 13, 40, 23, 14, 18,
  14, 12, 5, 27, 18, 12, 10, 15, 21, 23,
  21, 11, 7, 9, 24, 14, 12, 12, 18, 14,
  9, 13, 12, 11, 14, 20, 8, 36, 37, 6,
  24, 20, 28, 23, 11, 13, 21, 72, 13, 20,
  17, 8, 19, 13, 14, 17, 7, 19, 53, 17,
  16, 16, 5, 23, 11, 13, 12, 9, 9, 5,
  8, 29, 22, 35, 45, 48, 43, 14, 31, 7,
  10, 10, 9, 8, 18, 19, 2, 29, 176, 7,
  8, 9, 4, 8, 5, 6, 5, 6, 8, 8,
  3, 18, 3, 3, 21, 26, 9, 8, 24, 14,
  10, 8, 12, 15, 21, 10, 20, 14, 9, 6,
];

// Grupos em que uma frase atravessa o limite entre versículos, ou duas
// unidades ocupam a mesma linha numerada de 1950. Só o grupo inteiro tem
// limites estruturais seguros. As chaves são os números hebraicos.
const groups = {
  2: [[6, 7]],
  4: [[6, 8]],
  16: [[10, 11]],
  29: [[1, 2]],
  44: [[22, 23]],
  49: [[9, 11]],
  56: [[11, 12]],
  59: [[4, 6], [11, 12]],
  60: [[6, 7]],
  63: [[2, 3]],
  64: [[5, 6]],
  70: [[3, 4]],
  72: [[1, 2]],
  73: [[22, 23]],
  78: [[54, 55]],
  84: [[7, 8], [12, 13]],
  89: [[37, 38]],
  90: [[5, 6]],
  91: [[4, 6]],
  95: [[7, 9], [10, 11]],
  100: [[1, 2]],
  107: [[2, 3]],
  109: [[1, 2], [16, 18]],
  112: [[6, 7]],
  115: [[1, 2]],
  118: [[15, 16]],
  124: [[4, 5]],
  130: [[4, 7]],
  139: [[2, 5]],
  144: [[10, 11]],
  146: [[1, 3]],
};

function boundary(chapter, verse, end) {
  if (chapter === 10) return { chapter: 9, verse: verse + 21 };
  if (chapter === 114) return { chapter: 113, verse };
  if (chapter === 115) return { chapter: 113, verse: verse + 8 };
  if (chapter === 116) return { chapter: verse <= 9 ? 114 : 115, verse };
  if (chapter === 147) return { chapter: verse <= 11 ? 146 : 147, verse };

  // Divisões, junções e títulos numerados em posições diferentes.
  if (chapter === 2 && verse === 12 && end) verse = 13;
  if (chapter === 4 && verse === 9 && end) verse = 10;
  if (chapter === 11) verse++;
  if (chapter === 13 && (verse === 2 || (verse === 3 && !end))) verse--;
  if (chapter === 16 && verse === 11) verse = 10;
  if (chapter === 44 && verse >= 23) verse--;
  if (chapter === 53 && verse === 2 && !end) verse = 1;
  if (chapter === 56 && verse >= 12) verse--;
  if ([72, 100, 109, 146].includes(chapter) && verse === 1) verse = 2;

  return { chapter: chapter <= 9 || chapter >= 148 ? chapter : chapter - 1, verse };
}

// O retorno descreve um intervalo inclusivo de versículos inteiros.
// O chamador ainda precisa resolver partes, títulos e a escolha da liturgia.
export function mapPsalmRange(chapter, from, to) {
  if (!Number.isInteger(chapter) || chapter < 1 || chapter > lastVerse.length ||
      !Number.isInteger(from) || !Number.isInteger(to) ||
      from < 1 || from > to || to > lastVerse[chapter - 1]) return null;

  // Em 13 e 53, o título hebraico isolado divide uma linha com a oração.
  if ((chapter === 13 || chapter === 53) && to === 1) return null;
  for (const [first, last] of groups[chapter] ?? []) {
    if ((from > first && from <= last) || (to >= first && to < last)) return null;
  }
  return { start: boundary(chapter, from, false), end: boundary(chapter, to, true) };
}

export function mapPsalm(chapter, verse) {
  const range = mapPsalmRange(chapter, verse, verse);
  if (!range || range.start.chapter !== range.end.chapter || range.start.verse !== range.end.verse) return null;
  return range.start;
}
