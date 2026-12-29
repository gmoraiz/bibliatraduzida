import { CANONICAL_BOOK_CATALOG } from '../data/catalog.js';

function reference(book, edition, number) {
  let name = book.titulo;
  if (book.id === 'salmos') {
    name = { en: 'Psalm', la: 'Psalmus' }[edition.idioma] || 'Salmo';
  } else if (edition.idioma?.startsWith('pt')) {
    name = CANONICAL_BOOK_CATALOG.find(b => b.id === book.id)?.tituloIndice || name;
  }
  return `${name} ${number}`;
}

export function chapterTitle(book, edition, number) {
  return `${reference(book, edition, number)} · ${edition.edicao} | Bíblia Traduzida`;
}

// Uma chamada de rodapé solta perde o sentido fora do leitor.
function plainText(html = '') {
  return html.replace(/<sup\b[^>]*>[\s\S]*?<\/sup>/gi, '')
    .replace(/<br\s*\/?>/gi, ' ')
    .replace(/<[^>]+>|&lt;.*?&gt;/g, '')
    .replace(/&nbsp;/g, ' ').replace(/&amp;/g, '&')
    .replace(/\s+/g, ' ').trim();
}

function excerpt(chapter, limit) {
  const summary = plainText(chapter.sumario || '');
  // Sumários muito breves ou em caixa alta dão lugar ao início da própria
  // edição, preservando a grafia dos nomes sem tentar normalizar a caixa.
  const text = summary.length >= 25 && summary !== summary.toUpperCase()
    ? summary
    : (chapter.versiculos || []).filter(v => v.n > 0 && v.texto && v.tipo !== 'bio')
      .slice(0, 3).map(v => plainText(v.texto)).join(' ');
  if (text.length <= limit) return text.replace(/\s*[,;:]$/, '…');
  const start = text.slice(0, limit);
  // Não terminar em abreviações de nomes, como “S. Paulo”.
  const sentences = start.match(/^.*(?<!\b[A-Z])[.!?](?=\s)/)?.[0];
  if (sentences?.length >= 25) return sentences;
  const clause = start.match(/^.{60,}(?=[,;:]\s)/)?.[0];
  if (clause) return clause.trimEnd() + '…';
  // Se não couber nem uma oração, indicar a omissão no limite de uma palavra.
  const end = start.lastIndexOf(' ');
  return end > 0 ? start.slice(0, end).replace(/\s*[,;:]+$/, '') + '…' : '';
}

export function chapterMetadata({ site, book, edition, number, chapter, editions, chaptersByBook }) {
  const name = reference(book, edition, number);
  const title = chapterTitle(book, edition, number);
  const label = `${name} · ${edition.edicao}.`;
  const description = [label, excerpt(chapter, 180 - label.length - 1)].filter(Boolean).join(' ');
  const url = id => new URL(`/${id}/${book.id}/${number}/`, site).href;
  const canonical = url(edition.id);

  // A mesma lista em todas as versões, incluindo a própria página. A presença
  // de um livro em outra edição não garante a existência deste capítulo.
  const hreflang = editions
    .filter(e => chaptersByBook(e.id)[book.id]?.includes(number))
    .map(e => ({ lang: e.idioma, href: url(e.id) }));

  const jsonLd = {
    '@context': 'https://schema.org',
    '@type': 'Chapter',
    name, description, inLanguage: edition.idioma, position: number, url: canonical,
    isPartOf: {
      '@type': 'Book',
      name: book.titulo,
      url: new URL('../', canonical).href,
      inLanguage: edition.idioma,
      bookEdition: edition.edicao,
      ...(['figueiredo', 'figueiredo-original'].includes(edition.id) && {
        translator: { '@type': 'Person', name: 'Pe. Antônio Pereira de Figueiredo' },
      }),
    },
  };
  return { title, description, canonical, hreflang, jsonLd };
}
