import { readFileSync } from 'fs';

// Capítulos de cada livro de uma edição, para o seletor mostrar a grade
// de capítulos ao escolher um livro. Lido uma vez por edição durante o build.
const cache = new Map();

export function chaptersByBook(editionId) {
  if (cache.has(editionId)) return cache.get(editionId);
  const editions = JSON.parse(readFileSync('edicoes/index.json', 'utf-8'));
  const edition = editions.find(e => e.id === editionId);
  const map = {};
  for (const file of edition?.livros || []) {
    try {
      const book = JSON.parse(readFileSync(file, 'utf-8'));
      if (book.capitulos?.length) map[book.id] = book.capitulos;
    } catch (_) {}
  }
  cache.set(editionId, map);
  return map;
}
