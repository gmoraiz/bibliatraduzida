// Vitrais da página inicial no desktop. Só é baixado quando a janela comporta a Arcada.
import { adiantar, cena, idCena, temCena } from '../vitrais/cenas.js';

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
    for (const photo of scene.querySelectorAll('.foto')) {
      photo.decoding = 'sync';
      photo.addEventListener('load', () => photo.animate([{ opacity: 0, offset: 0 }], { duration: 300, easing: 'ease-out' }));
      // Sem a fotografia em cache, deixa o desenho visível e sem o ícone de imagem quebrada.
      photo.addEventListener('error', () => {
        photo.remove();
        scenes.delete(id);
      });
    }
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

async function show(pane, id) {
  id = temCena(id) ? idCena(id) : pane.dataset.window;
  if (awaited.get(pane) === id) return;
  awaited.set(pane, id);
  const glass = pane.querySelector('.home-glass');
  const scene = id === pane.dataset.window ? null : await load(id);
  if (awaited.get(pane) !== id) return;
  if (!scene) {
    for (const book of glass.querySelectorAll('.livro')) dissolve(book, 0).onfinish = () => book.remove();
    return;
  }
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
    pane.classList.toggle('lit', inside.length > 0);
    // Depois de acesa, a janela continua com a fotografia do vitral, mesmo ao apagar.
    if (inside.length) pane.classList.add('seen');
    show(pane, inside.find(el => el.dataset.bookId)?.dataset.bookId);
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
