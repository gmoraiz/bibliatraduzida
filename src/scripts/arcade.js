// Vitrais da página inicial no desktop. Só é baixado quando a janela comporta a Arcada.
import { adiantar, cena, idCena, temCena } from '../vitrais/cenas.js';
import { canPreload, prepare } from './arcade-images.js';

const page = document.getElementById('home-page');
const panes = [...page.querySelectorAll('.home-window')];
const books = page.querySelector('.home-books');
const header = page.querySelector('.home-header');
const resume = document.querySelector('.topbar-links [data-resume]');
const sheet = document.getElementById('book-selector');
const calm = matchMedia('(prefers-reduced-motion: reduce)');

// ── Cenas ──
// A arte da janela fica sempre no vidro. A do livro entra por cima dela e, ao sair, só a descobre.
// Cada cena é desenhada uma vez e guardada. Enquanto uma é baixada, a janela pode já esperar outra.
const scenes = new Map();
const awaited = new Map();

function load(id) {
  if (!scenes.has(id)) scenes.set(id, cena(id).then(drawing => {
    const scene = document.createElement('div');
    scene.className = 'cena';
    scene.dataset.scene = id;
    scene.innerHTML = drawing;
    return scene;
  }).catch(() => { scenes.delete(id); }));
  return scenes.get(id);
}

// Parte da opacidade em que a cena estiver, para um gesto rápido não causar salto.
function dissolve(scene, to) {
  const from = scene.isConnected ? getComputedStyle(scene).opacity : 0;
  for (const running of scene.getAnimations()) running.cancel();
  return scene.animate({ opacity: [from, to] }, { duration: 260, easing: 'ease-out', fill: 'forwards' });
}

function hideBooks(pane) {
  for (const book of pane.querySelectorAll('.home-glass .livro')) {
    dissolve(book, 0).onfinish = () => book.remove();
  }
}

async function show(pane, target, retry = true) {
  const { id } = target;
  const scene = await load(id);
  // A luz começa quando a reprodução já pode aparecer. Se a rede falhar,
  // acendemos o desenho e tentamos outra vez enquanto a janela estiver ativa.
  const ready = scene && await prepare(scene);
  if (awaited.get(pane) !== target) return;
  if (!ready && retry && navigator.onLine) {
    target.timer = setTimeout(() => {
      if (awaited.get(pane) === target) show(pane, target, false);
    }, 1000);
  }
  pane.classList.add('lit');
  const glass = pane.querySelector('.home-glass');
  if (!scene || id === pane.dataset.window) return hideBooks(pane);
  const entering = !scene.isConnected;
  scene.classList.add('livro');
  const fade = dissolve(scene, 1);
  if (scene !== glass.lastElementChild) glass.append(scene);
  fade.onfinish = () => {
    while (scene.previousElementSibling?.matches('.livro')) scene.previousElementSibling.remove();
  };
  // A figura sobe de leve do peitoril. Com movimento reduzido, só a cor se dissolve.
  if (entering && !calm.matches) for (const part of scene.querySelectorAll('.figura, .foto:not(.figura .foto)')) {
    part.animate({ transform: ['translateY(6px)', 'none'] }, { duration: 420, easing: 'cubic-bezier(.2, .7, .2, 1)' });
  }
}

// ── Luz ──
// O ponteiro, o foco, o painel de capítulos e o atalho “Continuar lendo” podem manter uma janela acesa.
// Se mais de um indicar um livro, vale o primeiro desta ordem. Sem livro, volta a arte da janela.
const lights = { pointer: null, focus: null, sheet: null, resume: null };

function light(source, target) {
  const previous = lights[source];
  if (previous === target) return;
  lights[source] = target;
  for (const pane of new Set([previous, target].map(el => el?.closest('.home-window')))) {
    if (!pane) continue;
    const inside = Object.values(lights).filter(el => pane.contains(el ?? null));
    const book = inside.find(el => el.dataset.bookId)?.dataset.bookId;
    const id = temCena(book) ? idCena(book) : pane.dataset.window;
    const current = awaited.get(pane);
    if (inside.length && current?.id === id) continue;
    clearTimeout(current?.timer);
    if (!inside.length) {
      awaited.delete(pane);
      pane.classList.remove('lit');
      hideBooks(pane);
    } else {
      const target = { id };
      awaited.set(pane, target);
      show(pane, target);
    }
  }
  for (const link of books.querySelectorAll('.marked')) link.classList.remove('marked');
  for (const link of [lights.sheet, lights.resume]) link?.classList.add('marked');
}

const bookOf = event => event.target.closest('[data-book-id]');
for (const pane of panes) {
  pane.addEventListener('pointerenter', () => adiantar(pane.dataset.window));
  pane.addEventListener('pointerover', event => light('pointer', bookOf(event) ?? pane));
  pane.addEventListener('pointerleave', () => light('pointer', null));
}
books.addEventListener('focusin', event => {
  if (event.target.matches(':focus-visible')) light('focus', bookOf(event));
});
books.addEventListener('focusout', () => light('focus', null));

// A janela continua acesa atrás do painel com os capítulos do livro.
let chosen;
books.addEventListener('click', event => { chosen = bookOf(event); }, true);
new MutationObserver(() => light('sheet', sheet.open ? chosen : null))
  .observe(sheet, { attributeFilter: ['open'] });

// ── Continuar lendo ──
// Ao apontar o atalho, a página mostra onde a leitura parou.
let wait;
function preview() {
  header.classList.add('previewing');
  light('resume', books.querySelector(`[data-book-id="${resume.dataset.lastBook}"]`));
}
function endPreview() {
  clearTimeout(wait);
  header.classList.remove('previewing');
  light('resume', null);
}
resume.addEventListener('pointerenter', () => { wait = setTimeout(preview, 90); });
resume.addEventListener('pointerleave', endPreview);
resume.addEventListener('focus', () => { if (resume.matches(':focus-visible')) preview(); });
resume.addEventListener('blur', endPreview);

// Uma janela por quadro, para a página já responder enquanto os vidros são desenhados.
function mount([pane, ...others]) {
  if (!pane) return;
  load(pane.dataset.window).then(scene => { if (scene) pane.querySelector('.home-glass').prepend(scene); });
  requestAnimationFrame(() => mount(others));
}
requestAnimationFrame(() => mount(panes));

// Primeiro as oito janelas, depois as cenas individuais. Uma cena em segundo
// plano por vez, sem atrasar a escolha de quem já apontou um livro.
const queue = [...new Set([
  ...panes.map(pane => pane.dataset.window),
  ...[...books.querySelectorAll('[data-book-id]')].map(link => link.dataset.bookId).filter(temCena).map(idCena),
])];
let warming = false;
function warm() {
  if (warming || !queue.length || !canPreload()) return;
  warming = true;
  const idle = window.requestIdleCallback ?? (fn => setTimeout(fn, 100));
  idle(async () => {
    if (canPreload()) {
      const scene = await load(queue.shift());
      if (scene) await prepare(scene, 'low');
    }
    warming = false;
    warm();
  });
}

window.addEventListener('online', () => {
  for (const [pane, current] of awaited) {
    clearTimeout(current.timer);
    const target = { id: current.id };
    awaited.set(pane, target);
    show(pane, target);
  }
  warm();
});
document.addEventListener('visibilitychange', warm);
matchMedia('(min-width: 64em)').addEventListener('change', warm);
// Na primeira instalação, dar ao serviço offline tempo para assumir a página
// e guardar também as imagens adiantadas.
function start() {
  if (import.meta.env.PROD && navigator.serviceWorker && !navigator.serviceWorker.controller) {
    navigator.serviceWorker.addEventListener('controllerchange', warm, { once: true });
    setTimeout(warm, 3000);
  } else warm();
}
if (document.readyState === 'complete') start();
else window.addEventListener('load', start, { once: true });
