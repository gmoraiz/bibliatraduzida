import { registrar } from './estatisticas.js';

// Ações do canto da leitura: arrastar, lembrar o lugar e recolher na lateral.
// O CSS posiciona o painel pelas bordas mais próximas. Assim ele acompanha a
// janela e o lugar escolhido volta quando ela cresce de novo.
const KEY = 'biblia:chapter-tools';
const SLOP = 6;
const EDGE = 12;
const GAP = 16;
const STEP = 24;

export function readPlace(raw) {
  try {
    const { side, x, edge, y, min } = JSON.parse(raw);
    if (!['left', 'right'].includes(side) || !['top', 'bottom'].includes(edge)) return null;
    if (![x, y].every(n => Number.isFinite(n) && n >= 0)) return null;
    return { side, x, edge, y, min: min === true };
  } catch { return null; }
}

// Distância até a lateral e até a borda de cima ou de baixo mais próximas.
export function anchorTo(area, box) {
  const [left, right, top, bottom] = [box.left - area.left, area.right - box.right,
    box.top - area.top, area.bottom - box.bottom].map(Math.round);
  return {
    side: left < right ? 'left' : 'right', x: Math.min(left, right),
    edge: top < bottom ? 'top' : 'bottom', y: Math.max(0, Math.min(top, bottom)),
  };
}

// Recolhe quando boa parte do painel passa da lateral ou quando o ponteiro a
// alcança. Depois de recolhido, só reabre se voltar quase inteiro para a tela.
export function dockSide(area, box, pointer, docked) {
  const limit = (box.right - box.left) * (docked ? .1 : .4);
  if (area.left - box.left > limit || pointer <= area.left + EDGE) return 'left';
  if (box.right - area.right > limit || pointer >= area.right - EDGE) return 'right';
  return null;
}

export function initFloatingTools() {
  const dock = document.querySelector('.tools-dock');
  if (!dock) return;
  const tools = dock.querySelector('.chapter-tools');
  const tab = dock.querySelector('.tools-tab');
  const grip = dock.querySelector('.tools-grip');
  const minimize = dock.querySelector('.tools-minimize');
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  let place = null;
  let drag = null;
  let dragged = false;

  function show(next) {
    place = next;
    dock.classList.toggle('minimized', Boolean(next?.min));
    for (const key of ['side', 'edge']) {
      if (next) dock.dataset[key] = next[key];
      else delete dock.dataset[key];
    }
    for (const key of ['x', 'y']) {
      if (next) dock.style.setProperty('--' + key, next[key] + 'px');
      else dock.style.removeProperty('--' + key);
    }
  }
  function save(next) {
    show(next);
    try { localStorage.setItem(KEY, JSON.stringify(next)); } catch {}
  }
  function restore() {
    if (drag) return;
    try { show(readPlace(localStorage.getItem(KEY))); } catch {}
  }
  function setMinimized(min) {
    registrar('acao_recurso', 'atalhos', min ? 'minimizar' : 'expandir', 'leitura');
    save({ ...(place || anchorTo(dock.getBoundingClientRect(), tools.getBoundingClientRect())), min });
    (min ? tab : minimize).focus({ preventScroll: true });
  }

  function move(event) {
    if (event.pointerId !== drag?.id) return;
    if (!drag.active) {
      if (Math.hypot(event.clientX - drag.x, event.clientY - drag.y) < SLOP) return;
      drag.active = dragged = true;
      dock.classList.add('dragging');
      // Mantém o arrasto sobre um PDF incorporado ou fora da janela.
      dock.setPointerCapture(drag.id);
    }
    const area = dock.getBoundingClientRect();
    const left = event.clientX - drag.dx;
    const top = event.clientY - drag.dy;
    const box = { left, top, right: left + tools.offsetWidth, bottom: top + tools.offsetHeight };
    const side = dockSide(area, box, event.clientX, place?.min);
    if (!side) return show({ ...anchorTo(area, box), min: false });
    const half = tab.offsetHeight / 2;
    const { edge, y } = anchorTo(area, { ...box, top: event.clientY - half, bottom: event.clientY + half });
    show({ side, x: GAP, edge, y, min: true });
  }
  function end(event) {
    if (!drag || (event.pointerId !== undefined && event.pointerId !== drag.id)) return;
    const { active, start, id, listeners } = drag;
    drag = null;
    listeners.abort();
    if (!active) return;
    if (dock.hasPointerCapture(id)) dock.releasePointerCapture(id);
    const before = tools.getBoundingClientRect();
    dock.classList.remove('dragging');
    if (event.type === 'pointerup') {
      save({ ...place, x: Math.max(0, place.x) });
      registrar('acao_recurso', 'atalhos', place.min ? 'minimizar' : 'mover', 'gesto');
    } else show(start);
    const after = tools.getBoundingClientRect();
    if (place?.min || reduced.matches) return;
    tools.animate({ translate: [`${before.left - after.left}px ${before.top - after.top}px`, '0 0'] },
      { duration: 180, easing: 'ease-out' });
  }
  dock.addEventListener('pointerdown', event => {
    if (drag || !event.isPrimary || event.button !== 0) return;
    dragged = false;
    const box = tools.getBoundingClientRect();
    const fromTab = tab.contains(event.target);
    const listeners = new AbortController();
    drag = {
      id: event.pointerId, x: event.clientX, y: event.clientY, start: place, listeners,
      // Ao sair da aba, o painel surge com o cabeçalho sob o ponteiro.
      dx: fromTab ? tools.offsetWidth / 2 : event.clientX - box.left,
      dy: fromTab ? grip.offsetHeight / 2 : event.clientY - box.top,
    };
    const options = { signal: listeners.signal };
    window.addEventListener('pointermove', move, options);
    for (const type of ['pointerup', 'pointercancel', 'blur']) window.addEventListener(type, end, options);
    window.addEventListener('keydown', key => {
      if (key.key !== 'Escape' || !drag.active) return;
      key.stopPropagation();
      end(key);
    }, { ...options, capture: true });
  });
  // Soltar o painel não aciona o botão que estava sob o ponteiro.
  dock.addEventListener('click', event => {
    if (!dragged || !event.detail) return;
    dragged = false;
    event.preventDefault();
    event.stopPropagation();
  }, true);
  dock.addEventListener('dragstart', event => event.preventDefault());

  minimize.addEventListener('click', () => setMinimized(true));
  tab.addEventListener('click', () => setMinimized(false));
  grip.addEventListener('keydown', event => {
    const [dx, dy] = { ArrowLeft: [-STEP, 0], ArrowRight: [STEP, 0], ArrowUp: [0, -STEP], ArrowDown: [0, STEP] }[event.key] || [];
    if (dx === undefined) return;
    event.preventDefault();
    const { left, right, top, bottom } = tools.getBoundingClientRect();
    const next = anchorTo(dock.getBoundingClientRect(),
      { left: left + dx, right: right + dx, top: top + dy, bottom: bottom + dy });
    save({ ...next, x: Math.max(0, next.x), min: false });
  });
  window.addEventListener('pageshow', restore);
  window.addEventListener('storage', event => { if (event.key === KEY) restore(); });
  restore();
}
