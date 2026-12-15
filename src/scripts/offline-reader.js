import { getChapterAssets, getEditionStartUrl } from '../utils/chapter.js';
import { renderChapterHtml, renderChapterSummary, renderChapterTitleNote } from '../utils/render.js';

function link(href, text) {
  const anchor = document.createElement('a');
  anchor.href = href;
  anchor.textContent = text;
  return anchor;
}

// A leitura e a prévia de deslizar usam a mesma estrutura do Astro.
export function populateReader(root, path) {
  const find = selector => root.querySelector(selector);
  const script = find('#page-data');
  if (!script?.textContent.startsWith('{"offline":')) return;
  const { catalog, index, chapterData, chapters } = JSON.parse(script.textContent);
  const [, edition, book, number] = new URL(path, location.href).pathname.split('/');
  const chapter = Number(number);
  const bookDir = `edicoes/${edition}/${book}`;
  const assets = getChapterAssets('/' + bookDir, chapter);
  const current = catalog.find(e => e.id === edition);
  const editions = catalog.map(({ id, edicao, idioma, livros }) => ({
    id, edicao, idioma, startUrl: getEditionStartUrl({ livros }),
    hasBook: livros.includes(`edicoes/${id}/${book}/index.json`),
  }));
  const books = current.livros.map(file => file.split('/')[2]);
  const pos = books.indexOf(book);
  const cap = index.capitulos.indexOf(chapter);
  const prevCap = index.capitulos[cap - 1] ?? null;
  const nextCap = index.capitulos[cap + 1] ?? null;
  const prevBookId = books[pos - 1] ?? null;
  const nextBookId = books[pos + 1] ?? null;
  script.textContent = JSON.stringify({
    edition, book, chapter, bookDir, bookTitulo: index.titulo, editions, chapterData,
    ...assets, isPdfFallback: false, chapterLink: chapterData.link || null,
    prevCap, nextCap, prevBookId, nextBookId,
  });
  if (root === document) {
    document.documentElement.lang = current.idioma || 'pt-BR';
    document.title = `${index.titulo} — Capítulo ${chapter} | Bíblia ${current.edicao} | Bíblia Traduzida`;
  }
  find('.edition-current span').textContent = current.edicao;
  for (const e of editions) {
    const option = link(e.hasBook ? `/${e.id}/${book}/${chapter}/` : e.startUrl, e.edicao);
    option.className = 'edition-option';
    if (e.id === edition) option.setAttribute('aria-current', 'true');
    option.onclick = () => { window.onEditionChange(e.id); return false; };
    find('.edition-options').append(option);
  }
  find('#nav-book-title').textContent = index.titulo;
  if (navigator.onLine) {
    const trail = document.createElement('p');
    trail.className = 'page-footer edition-trail';
    trail.append(link(`/${edition}/`, current.edicao), ' › ',
      link(`/${edition}/${book}/`, 'Índice de ' + (index.tituloIndice || index.titulo)));
    find('#bottomnav .page-footer').before(trail);
  }
  find('#nav-ch-num').textContent = chapter;
  find('#book-chapters-data').textContent = JSON.stringify({ ...chapters, [book]: index.capitulos });
  for (const a of root.querySelectorAll('[data-book-id]')) {
    a.href = `/${edition}/${a.dataset.bookId}/1/`;
    a.classList.toggle('current-book', a.dataset.bookId === book);
  }
  const links = find('#chapter-links');
  if (index.introducao) {
    find('#intro-content').innerHTML = index.introducao;
    const intro = link('#', 'Introdução');
    intro.className = 'intro-link';
    intro.onclick = () => { window.openIntro(); return false; };
    links.append(intro);
  }
  for (const n of index.capitulos) {
    const a = link(`/${edition}/${book}/${n}/`, n);
    if (n === chapter) {
      a.className = 'current';
      a.setAttribute('aria-current', 'page');
    }
    links.append(a);
  }
  function pager(side, adjacent, other, edge) {
    const target = adjacent == null ? other : book;
    const n = adjacent ?? chapters[other]?.at(edge);
    if (n == null) return;
    const label = adjacent == null ? find(`[data-book-id="${other}"]`)?.textContent : 'Capítulo ' + n;
    const a = link(`/${edition}/${target}/${n}/`, '');
    a.id = 'bot-' + side;
    a.className = 'pager-link pager-' + side;
    a.innerHTML = side === 'prev' ? '<small>Anterior</small><span></span>' : '<small>Próximo</small><span></span>';
    a.lastChild.textContent = side === 'prev' ? '‹ ' + label : label + ' ›';
    find('#' + a.id).replaceWith(a);
  }
  pager('prev', prevCap, prevBookId, -1);
  pager('next', nextCap, nextBookId, 0);
  function action(url, label, type) {
    if (!url) return;
    const button = document.createElement('button');
    button.className = 'action-btn';
    button.textContent = label;
    button.onclick = () => window.openPdfPanel(url, 'Ver ' + label, type);
    find('#action-bar').append(button);
  }
  action(chapterData.link, 'Wikisource', 'link');
  action(assets.pdfOldUrl, 'PDF original', 'original');
  action(assets.pdfUrl, 'PDF 1950', 'recent');
  find('.chapter-heading').insertAdjacentHTML('beforeend', renderChapterTitleNote(chapterData, 'main'));
  const summary = renderChapterSummary(chapterData, 'main');
  if (summary) find('#nav').insertAdjacentHTML('beforeend',
    `<div class="nav-summary"><hr class="heading-rule"><div class="summary">${summary}</div></div>`);
  find('#content').insertAdjacentHTML('beforeend', renderChapterHtml(chapterData));
}
