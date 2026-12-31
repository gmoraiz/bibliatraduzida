import { populateReader } from './offline-reader.js';
import { registrar } from './estatisticas.js';

const EDGE = 32;
const DURATION = 280;
const PREVIEW_BLOCKS = 24;

// O sentido fica definido após sair da zona de tolerância de um toque.
export function swipeDirection(dx, dy) {
  if (Math.max(Math.abs(dx), Math.abs(dy)) < 10) return null;
  if (Math.abs(dx) < Math.abs(dy) * 1.5) return 'scroll';
  return dx < 0 ? 'next' : 'prev';
}

export function shouldTurn(distance, width, speed, furthest = distance) {
  // Um recuo deliberado cancela a virada mesmo após soltar o dedo em repouso.
  if (speed < -0.55 || (furthest - distance >= 56 && speed < 0.55)) return false;
  return distance >= width * 0.3 || (distance >= 56 && speed > 0.55);
}

// O template não executa os scripts da página nem inicializa seus PDFs.
// Mantemos somente a primeira tela de leitura, sem duplicar IDs ou âncoras.
async function fetchPreview(path) {
  const response = await fetch(path, { priority: 'low' });
  if (!response.ok) return null;
  const template = document.createElement('template');
  template.innerHTML = await response.text();
  const source = template.content;
  populateReader(source, path);
  const content = source.querySelector('#content');
  if (!content) return null;
  if (content.children.length > PREVIEW_BLOCKS) {
    source.querySelector('#bottomnav')?.remove();
    while (content.children.length > PREVIEW_BLOCKS) content.lastElementChild.remove();
  }

  const page = document.createElement('div');
  page.className = 'chapter-page';
  page.append(...source.querySelectorAll('#topbar, #nav, #col-primary, #bottomnav'));
  page.querySelectorAll('.tool-menu > nav, .fn-popup, .pdf-fallback-header > :not(.summary), script, iframe, dialog')
    .forEach(node => node.remove());
  page.querySelector('.topbar-links')?.replaceWith(document.querySelector('.topbar-links').cloneNode(true));
  page.querySelectorAll('[id], [name]').forEach(node => {
    node.removeAttribute('id');
    node.removeAttribute('name');
  });
  return page;
}

export function showPageTurn(previous, content, moving, top = 0) {
  const layer = document.createElement('div');
  layer.className = previous ? 'chapter-preview previous' : 'chapter-preview';
  layer.style.top = top + 'px';
  layer.setAttribute('aria-hidden', 'true');
  layer.inert = true;
  const sheet = document.createElement('div');
  sheet.append(content);
  layer.append(sheet);
  document.body.append(layer);

  // Ao voltar, a folha atual sai por cima da anterior. Ao avançar,
  // a nova folha cobre a atual. Todas seguem o mesmo relógio do gesto.
  function slide(element, from, to) {
    const animation = element.animate(
      [from, to].map(x => ({ transform: `translate3d(${x}vw, 0, 0)` })),
      { duration: DURATION, fill: 'both' }
    );
    animation.pause();
    return animation;
  }
  document.documentElement.classList.add('turning-chapter');
  const motions = [slide(layer, previous ? -100 : 100, 0)];
  if (previous) motions.push(slide(sheet, 78, 0));
  for (const node of document.querySelectorAll(moving)) {
    motions.push(slide(node, 0, previous ? 100 : -22));
  }
  return {
    move(progress) {
      for (const motion of motions) motion.currentTime = progress * DURATION;
    },
    async finish(commit) {
      for (const motion of motions) {
        motion.playbackRate = commit ? 1 : -1;
        motion.play();
      }
      await motions[0].finished.catch(() => {});
    },
    remove() {
      for (const motion of motions) motion.cancel();
      layer.remove();
      document.documentElement.classList.remove('turning-chapter');
    },
  };
}

export function initChapterSwipe() {
  const reader = document.getElementById('content-wrapper');
  if (!reader || !window.PointerEvent || !reader.animate) return;
  const links = {
    next: document.querySelector('a#bot-next'),
    prev: document.querySelector('a#bot-prev'),
  };
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  const previews = new Map();
  function preview(link) {
    // A prévia mostra a edição principal. O link completo mantém as comparações.
    const path = link.pathname;
    if (!previews.has(path)) {
      const pending = fetchPreview(path).catch(() => null);
      previews.set(path, pending);
      pending.then(page => { if (!page) previews.delete(path); });
    }
    return previews.get(path);
  }
  function preload() {
    if (!navigator.maxTouchPoints || reduced.matches || navigator.connection?.saveData) return;
    for (const link of Object.values(links)) if (link) preview(link);
  }
  if (document.readyState === 'complete') preload();
  else window.addEventListener('load', preload, { once: true });

  bindPageSwipe(reader, {
    area: '#main-area, .nav-summary',
    links,
    show(link, previous) {
      const label = document.createElement('p');
      label.className = 'chapter-preview-label';
      label.textContent = link.querySelector('span').textContent;
      const top = window.scrollY <= 0 ? document.getElementById('topbar').getBoundingClientRect().bottom : 0;
      preview(link).then(page => {
        if (!page || !label.isConnected) return;
        const bar = page.querySelector('.chapter-topbar');
        if (bar) bar.style.display = top ? 'none' : '';
        label.replaceWith(page);
      });
      return showPageTurn(previous, label, '#nav, #main-area, #bottomnav', top);
    },
    open(link) {
      registrar('navegacao', 'leitura', link === links.prev ? 'anterior' : 'proximo', 'gesto');
      window.location.assign(link.href);
    },
  });
}

// Capítulos e dias da liturgia usam os mesmos limites e cancelamentos.
export function bindPageSwipe(reader, { area, links, show, open }) {
  if (!window.PointerEvent || !reader.animate) return;
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  let drag = null;
  function reset() {
    drag?.view?.remove();
    drag = null;
  }
  function syncZoom() {
    const zoomed = window.visualViewport?.scale > 1.01;
    if (zoomed) reset();
    reader.classList.toggle('swipe-enabled', !zoomed);
  }
  syncZoom();
  window.visualViewport?.addEventListener('resize', syncZoom);
  window.addEventListener('pagehide', reset);
  window.addEventListener('blur', reset);
  document.addEventListener('pointerdown', event => {
    if (event.pointerType === 'touch' && !event.isPrimary) reset();
  }, true);

  reader.addEventListener('pointerdown', event => {
    if (drag || event.pointerType !== 'touch' || !event.isPrimary || !reader.classList.contains('swipe-enabled')) return;
    if (!event.target.closest(area)) return;
    if (event.clientX < EDGE || event.clientX > innerWidth - EDGE) return;
    if (event.target.closest('a, button, input, summary, .fnref, .fn-popup, .pdfjs-canvas-wrap')) return;
    if (document.querySelector('dialog[open], .fn-popup.active, .tool-menu[open], #pdf-modal.open, #pdf-panel.open, #intro-modal.open')) return;
    if (!window.getSelection().isCollapsed) return;
    drag = {
      id: event.pointerId, x: event.clientX, y: event.clientY, width: innerWidth,
      sampleX: event.clientX, sampleTime: event.timeStamp, furthest: 0,
    };
  });

  reader.addEventListener('pointermove', event => {
    if (drag?.id !== event.pointerId || drag.ending) return;
    if (!window.getSelection().isCollapsed || drag.width !== innerWidth) return reset();
    const dx = event.clientX - drag.x;
    if (!drag.link) {
      const direction = swipeDirection(dx, event.clientY - drag.y);
      if (!direction) return;
      if (!links[direction] || links[direction].disabled || event.timeStamp - drag.sampleTime > 500) return reset();
      drag.link = links[direction];
      drag.sign = direction === 'prev' ? 1 : -1;
      if (!reduced.matches) drag.view = show(drag.link, direction === 'prev');
    }
    drag.furthest = Math.max(drag.furthest, dx * drag.sign);
    if (event.timeStamp - drag.sampleTime > 100) {
      drag.sampleTime = event.timeStamp;
      drag.sampleX = event.clientX;
    }
    drag.view?.move(Math.max(0, Math.min(1, dx * drag.sign / drag.width)));
  });

  reader.addEventListener('pointercancel', event => {
    if (drag?.id === event.pointerId) reset();
  });
  reader.addEventListener('pointerup', async event => {
    if (drag?.id !== event.pointerId || drag.ending) return;
    if (!drag.link || !window.getSelection().isCollapsed) return reset();
    const turn = drag;
    turn.ending = true;
    const distance = (event.clientX - turn.x) * turn.sign;
    const speed = (event.clientX - turn.sampleX) * turn.sign / Math.max(1, event.timeStamp - turn.sampleTime);
    const commit = shouldTurn(distance, turn.width, speed, turn.furthest);
    if (turn.view && distance > 0) await turn.view.finish(commit);
    if (drag !== turn) return;
    if (!commit) return reset();
    open(turn.link);
    if (!turn.link.href) return reset();
    // O navegador pode cancelar uma navegação. Não deixe a prévia sobre o leitor.
    setTimeout(() => { if (drag === turn) reset(); }, 4000);
  });
}
