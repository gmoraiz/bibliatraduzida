import { renderChapterSummary } from './render.js';

// Apenas os cabeçalhos impressos. Epígrafes e versículos pertencem à leitura.
export function indexEntry(n, chapter) {
  const { sumario = '', bis, notas } = chapter;
  const text = sumario.replace(/<[^>]+>/g, '');
  return {
    n,
    caps: text !== text.toLowerCase() && text === text.toUpperCase(),
    summary: renderChapterSummary(chapter, `indice_${n}`),
    section: bis && {
      title: bis.titulo,
      italic: bis.tituloEmItalico,
      summary: renderChapterSummary({ ...bis, notas }, `indice_${n}_bis`),
    },
  };
}
