import { calcularCalendario } from '../../scripts/liturgia/calendario.mjs';
import { dataLocal, tituloCelebracao } from '../utils/liturgia.js';
import { lastReading } from './reading-position.js';
import { shareLink } from './share-link.js';
import { registrar } from './estatisticas.js';
import { origemControle } from './eventos-interface.js';

const paineis = new Map([
  ['edition-picker', 'edicao'],
  ['edition-sheet', 'edicoes'],
  ['compare-picker', 'comparacao'],
  ['action-bar', 'fontes'],
]);

// Mover os próprios controles mantém os eventos e o progresso do download.
function initShortcuts(bar, menu) {
  const tools = bar.querySelector('.desktop-tools');
  const actions = document.querySelector('.chapter-tools');
  const edition = document.getElementById('edition-picker');
  const shortcuts = [...menu.querySelectorAll('[data-shortcut]')].map(button => {
    const slot = document.createComment('atalho');
    button.before(slot);
    button.title ||= button.textContent.trim();
    return { button, slot };
  });
  let layout;
  const observer = new ResizeObserver(() => {
    const next = !tools.offsetHeight ? 'menu' : actions?.offsetWidth ? 'corner' : 'bar';
    if (layout === next) return;
    layout = next;
    menu.open = false;
    for (const { button, slot } of shortcuts) {
      const target = button.dataset.shortcut;
      if (layout === 'menu' || (layout === 'corner' && target === 'compact')) slot.after(button);
      else if (target === 'edition') edition.append(button);
      else if (layout === 'corner' && target === 'chapter') actions.append(button);
      else tools.append(button);
    }
  });
  observer.observe(tools);
  if (actions) observer.observe(actions);
}

// Segunda linha dos atalhos, com a última passagem e a celebração do dia.
function refreshReadingLinks() {
  const resume = document.querySelectorAll('[data-resume]');
  if (resume.length) {
    const titles = JSON.parse(document.getElementById('book-titles').textContent);
    const { href, started, book, chapter } = lastReading();
    for (const link of resume) {
      link.href = href;
      link.toggleAttribute('data-start', !started);
      link.querySelector('strong').textContent = started ? 'Continuar lendo' : 'Começar a ler';
      link.querySelector('small').textContent = titles[book] + ' ' + chapter;
    }
  }
  // O calendário basta para o título. O índice das leituras só é baixado na liturgia.
  try {
    const title = tituloCelebracao(calcularCalendario(dataLocal()));
    for (const link of document.querySelectorAll('[data-liturgy]')) {
      link.title = title;
      link.querySelector('small').textContent = title;
    }
  } catch { /* Com o relógio fora do calendário, o atalho continua sem o título. */ }
}

export function initReaderNavigation(page) {
  const bar = document.getElementById('topbar');
  const menu = document.getElementById('reader-menu');
  if (!menu) return;
  initShortcuts(bar, menu);

  if (document.documentElement.classList.contains('installed')) {
    for (const link of bar.querySelectorAll('.home-link')) link.href = '/#inicio';
    if (Math.min(screen.width, screen.height) < 600) {
      // Nem todo navegador permite controlar a orientação em modo instalado.
      screen.orientation?.lock?.('portrait-primary').catch(() => {});
    }
  }
  // O download inclui os capítulos, mas os índices completos dependem de visita prévia.
  for (const link of document.querySelectorAll('#edition-sheet [data-start]')) {
    link.addEventListener('click', event => {
      if (navigator.onLine || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      registrar('navegacao', 'leitura', 'iniciar', 'edicoes');
      location.assign(link.dataset.start);
    });
  }
  refreshReadingLinks();
  window.addEventListener('pageshow', refreshReadingLinks);
  window.addEventListener('storage', refreshReadingLinks);
  // Uma aba deixada aberta de um dia para o outro atualiza a celebração.
  document.addEventListener('visibilitychange', () => { if (!document.hidden) refreshReadingLinks(); });

  // Devolver o foco ao controle visível antes de abrir outra folha.
  menu.addEventListener('click', event => {
    if (!event.target.closest('button,a')) return;
    menu.open = false;
    menu.querySelector('summary').focus({ preventScroll: true });
  }, true);
  menu.addEventListener('focusout', event => {
    if (event.relatedTarget && !menu.contains(event.relatedTarget)) menu.open = false;
  });
  for (const opener of document.querySelectorAll('[data-sheet]')) {
    opener.addEventListener('click', () => {
      opener.closest('dialog')?.close();
      const sheet = document.getElementById(opener.dataset.sheet);
      sheet.showModal();
      const recurso = paineis.get(sheet.id);
      if (recurso) registrar('painel_aberto', recurso, 'exibido', origemControle(opener));
      sheet.querySelector('.sheet-body').scrollTop = 0;
    });
  }
  for (const sheet of document.querySelectorAll('.reader-sheet')) {
    sheet.addEventListener('click', event => {
      if (event.target !== sheet) return;
      const rect = sheet.getBoundingClientRect();
      if (event.clientY < rect.top || event.clientY > rect.bottom ||
          event.clientX < rect.left || event.clientX > rect.right) sheet.close();
    });
  }
  for (const top of document.querySelectorAll('[data-top]')) {
    top.addEventListener('click', event => {
      event.preventDefault();
      window.scrollTo(0, 0);
      [...bar.querySelectorAll('button, a, summary')].find(el => el.offsetWidth)?.focus({ preventScroll: true });
    });
  }
  if (!page.chapter) return;
  const hint = document.getElementById('reader-hint');
  if (location.hash === '#retomar' && document.documentElement.classList.contains('installed')) {
    try {
      if (!localStorage.getItem('biblia:last-navigation') && !localStorage.getItem('biblia:reader-hint')) {
        localStorage.setItem('biblia:reader-hint', '1');
        hint.hidden = false;
        registrar('painel_aberto', 'dica', 'exibido', 'leitura');
        const dismiss = () => { hint.hidden = true; };
        hint.querySelector('button').onclick = dismiss;
        document.querySelector('.book-switch').addEventListener('click', dismiss, { once: true });
        bar.addEventListener('click', dismiss, { once: true });
        window.addEventListener('scroll', dismiss, { once: true, passive: true });
      }
    } catch {}
  }
  document.querySelector('#edition-picker [aria-current]')?.addEventListener('click', event => {
    event.preventDefault();
    document.getElementById('edition-picker').close();
  });
  const sources = document.getElementById('action-bar');
  // Reaproveitar também as fontes montadas pelo leitor offline.
  const shortcut = document.getElementById('source-shortcut');
  for (const source of sources?.querySelectorAll('.action-btn') || []) {
    const button = shortcut.content.firstElementChild.cloneNode(true);
    button.title = source.textContent;
    button.append(...source.cloneNode(true).childNodes);
    button.onclick = () => source.click();
    shortcut.before(button);
  }
  sources?.addEventListener('click', event => {
    if (event.target.closest('.action-btn')) event.currentTarget.close();
  });
  document.getElementById('share-chapter').addEventListener('click', () => {
    const link = new URL(location.href);
    link.searchParams.delete('v');
    link.hash = '';
    shareLink(document.title, link.href, 'capitulo');
  });

  const title = document.getElementById('chapter-picker');
  const book = document.querySelector('.current-book span')?.textContent || page.bookTitulo;
  const reference = book + ' ' + page.chapter;
  bar.querySelector('.edition-current').dataset.reference = reference;
  const chapters = document.getElementById('open-chapters');
  chapters.querySelector('span').textContent = reference;
  chapters.setAttribute('aria-label', reference + ', escolher capítulo');
  let lastY = window.scrollY;
  function scroll() {
    const y = Math.max(0, window.scrollY);
    bar.classList.toggle('past-title', title.getBoundingClientRect().bottom < bar.offsetHeight);
    if (document.querySelector('dialog[open], .fn-popup.active, #intro-modal.open, #pdf-modal.open')) return;
    if (y === 0 || y < lastY - 5) {
      bar.classList.remove('bar-hidden');
      lastY = y;
    } else if (y > lastY + 12) {
      menu.open = false;
      bar.classList.add('bar-hidden');
      lastY = y;
    }
  }
  document.addEventListener('reading-restored', event => {
    bar.classList.toggle('bar-hidden', event.detail.hidden);
    lastY = window.scrollY;
    scroll();
  });
  window.addEventListener('scroll', scroll, { passive: true });
  window.addEventListener('pageshow', scroll);
  scroll();
}

export function initBookPicker(page) {
  const sheet = document.getElementById('book-selector');
  if (!sheet) return;
  const body = sheet.querySelector('.sheet-body');
  const chapters = JSON.parse(document.getElementById('book-chapters-data').textContent);
  const list = document.getElementById('book-list-content');
  const numbers = document.getElementById('book-chapters');
  const grid = document.getElementById('book-chapter-grid');
  const heading = document.getElementById('book-selector-title');
  const back = sheet.querySelector('.book-back');
  const indexLink = document.getElementById('book-index-link');
  const intro = document.getElementById('book-intro-link');
  const introductions = grid.dataset.introductions.split(' ');
  const tabs = [...sheet.querySelectorAll('[role=tab]')];
  const current = sheet.querySelector('.current-book');
  // A primeira página do livro já entrega os links no HTML. Reutilize-os na
  // abertura do seletor, inclusive depois de consultar outro livro.
  const initialLinks = [...grid.querySelectorAll('[data-chapter]')];
  let fromList, lastBook, listScroll;

  function select(tab, user = true) {
    if (user && tab.getAttribute('aria-selected') !== 'true') registrar('acao_recurso', 'testamento', 'trocar', 'livros');
    for (const item of tabs) {
      item.setAttribute('aria-selected', String(item === tab));
      item.tabIndex = item === tab ? 0 : -1;
      document.getElementById(item.getAttribute('aria-controls')).hidden = item !== tab;
    }
    body.scrollTop = 0;
  }
  for (const tab of tabs) {
    tab.onclick = () => select(tab);
    tab.onkeydown = event => {
      if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return;
      event.preventDefault();
      const next = event.key === 'Home' ? tabs[0] : event.key === 'End' ? tabs[1] : tabs.find(item => item !== tab);
      select(next);
      next.focus();
    };
  }

  function showBooks() {
    const origem = sheet.open ? 'capitulos' : 'leitura';
    const returning = sheet.open && fromList;
    list.hidden = false;
    numbers.hidden = true;
    heading.textContent = 'Escolher livro';
    if (!sheet.open) sheet.showModal();
    registrar('painel_aberto', 'livros', 'exibido', origem);
    if (returning) {
      body.scrollTop = listScroll;
      lastBook.focus({ preventScroll: true });
    } else {
      select(tabs.find(tab => tab.getAttribute('aria-controls') === current?.closest('[role=tabpanel]')?.id) || tabs[0], false);
      const group = current?.closest('.book-group');
      if (group) body.scrollTop = Math.max(0, group.offsetTop - 160);
      tabs.find(t => t.tabIndex === 0).focus({ preventScroll: true });
    }
  }

  function showChapters(link, opener) {
    if (!link) return false;
    const bookId = link.dataset.bookId;
    const nums = chapters[bookId];
    if (!nums?.length || (!opener && nums.length === 1)) return false;
    const target = new URL(link.href);
    const editionId = target.pathname.split('/')[1];
    const base = '/' + editionId + '/' + bookId + '/';
    const active = page.book === bookId && page.edition === editionId;
    fromList = list && !opener;
    lastBook = link;
    listScroll = body.scrollTop;
    if (list) list.hidden = true;
    numbers.hidden = false;
    heading.textContent = (link.querySelector('span') || link).textContent.trim();
    indexLink.href = base;
    // A introdução do livro aberto já está na página. As demais abrem no índice do livro.
    const introHere = active && Boolean(document.getElementById('intro-content')?.textContent.trim());
    intro.hidden = !introHere && !introductions.includes(bookId);
    intro.href = base + '#introducao';
    intro.onclick = event => {
      if (!introHere || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      sheet.close();
      window.openIntro();
    };
    // Com o livro em leitura, os números bastam. Nos demais, o primeiro indica que são capítulos.
    const unit = bookId === 'salmos' ? 'Salmo ' : 'Capítulo ';
    const links = nums.map((n, i) => {
      const a = (active && initialLinks[i]) || document.createElement('a');
      a.href = base + n + '/' + target.search;
      a.dataset.chapter = '';
      const named = !active && i === 0;
      a.textContent = named ? unit + n : String(n);
      if (named) a.className = 'grid-named';
      if (active && n === page.chapter) {
        a.className = 'current';
        a.setAttribute('aria-current', 'page');
      }
      return a;
    });
    grid.replaceChildren(indexLink, intro, ...links, ...(back ? [back] : []));
    if (!sheet.open) sheet.showModal();
    registrar('painel_aberto', 'capitulos', 'exibido', origemControle(opener || link));
    const selected = grid.querySelector('.current') || links[0];
    selected.focus({ preventScroll: true });
    body.scrollTop = Math.max(0, selected.offsetTop - sheet.clientHeight / 2);
    return true;
  }

  if (list) {
    back.onclick = showBooks;
    document.querySelector('.book-switch').onclick = showBooks;
    for (const id of ['open-chapters', 'chapter-picker']) {
      document.getElementById(id).onclick = event => showChapters(current, event.currentTarget);
    }
    sheet.addEventListener('cancel', event => {
      if (!numbers.hidden && fromList) {
        event.preventDefault();
        showBooks();
      }
    });
  }
  document.addEventListener('click', event => {
    const link = event.target.closest('a[data-book-id]');
    if (!link || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    if (showChapters(link)) event.preventDefault();
  });
}
