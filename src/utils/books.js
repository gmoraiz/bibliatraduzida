import { readFileSync } from 'fs';

// Capítulos de cada livro de uma edição, para o seletor mostrar a grade
// de capítulos ao escolher um livro. Lido uma vez por edição durante o build.
const cache = new Map();

const introductions = new Map();

export function chaptersByBook(editionId) {
  if (cache.has(editionId)) return cache.get(editionId);
  const editions = JSON.parse(readFileSync('edicoes/index.json', 'utf-8'));
  const edition = editions.find(e => e.id === editionId);
  const map = {};
  const withIntro = [];
  for (const file of edition?.livros || []) {
    try {
      const book = JSON.parse(readFileSync(file, 'utf-8'));
      if (book.capitulos?.length) map[book.id] = book.capitulos;
      if (book.introducao) withIntro.push(book.id);
    } catch (_) {}
  }
  cache.set(editionId, map);
  introductions.set(editionId, withIntro);
  return map;
}

// Livros da edição cuja introdução pode ser aberta pela grade de capítulos.
export function booksWithIntroduction(editionId) {
  chaptersByBook(editionId);
  return introductions.get(editionId);
}
