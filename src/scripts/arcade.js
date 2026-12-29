// Vitrais da página inicial no desktop. Só é baixado quando a janela comporta a Arcada.
import { adiantar, cena, temCena } from '../vitrais/cenas.js';

const page = document.getElementById('home-page');
const panes = [...page.querySelectorAll('.home-window')];
const books = page.querySelector('.home-books');
const header = page.querySelector('.home-header');
const resume = document.querySelector('.home-resume');
const sheet = document.getElementById('book-selector');
const calm = matchMedia('(prefers-reduced-motion: reduce)');

// ── Cenas ──
// Só a cena à vista fica no documento. A nova aparece por cima da anterior.
// Enquanto uma cena é baixada, a janela pode já esperar outra.
const awaited = new Map();
async function show(pane, id) {
  if (!temCena(id)) id = pane.dataset.window;
  awaited.set(pane, id);
  const glass = pane.querySelector('.home-glass');
  const shown = () => glass.lastElementChild?.dataset.scene === id;
  if (shown()) return;
  const drawing = await cena(id).catch(() => null);
  if (!drawing || shown() || awaited.get(pane) !== id) return;
  const scene = document.createElement('div');
  scene.className = 'cena';
  scene.dataset.scene = id;
  scene.innerHTML = drawing;
  glass.append(scene);
  const fade = scene.animate({ opacity: [0, 1] }, { duration: calm.matches ? 0 : 320, easing: 'ease-out' });
  fade.onfinish = () => {
    while (scene.previousElementSibling) scene.previousElementSibling.remove();
  };
}

// ── Luz ──
// O ponteiro, o foco, o painel de capítulos e o botão “Continue lendo” podem manter uma janela acesa.
const lights = {};
const timers = new Map();

function light(source, target) {
  const previous = lights[source];
  lights[source] = target;
  if (target?.dataset.bookId) show(target.closest('.home-window'), target.dataset.bookId);
  for (const pane of new Set([previous, target].map(el => el?.closest('.home-window')))) {
    if (!pane) continue;
    const lit = Object.values(lights).some(el => pane.contains(el ?? null));
    pane.classList.toggle('lit', lit);
    // Depois de acesa, a janela continua com a fotografia do vitral, mesmo ao apagar.
    if (lit) pane.classList.add('seen');
    clearTimeout(timers.get(pane));
    // A figura do livro continua à vista enquanto a luz se apaga.
    if (!lit) timers.set(pane, setTimeout(show, 520, pane));
  }
  for (const link of books.querySelectorAll('.marked')) link.classList.remove('marked');
  for (const link of [lights.sheet, lights.resume]) link?.classList.add('marked');
}

const bookOf = event => event.target.closest('[data-book-id]');
for (const pane of panes) {
  pane.addEventListener('pointerenter', () => {
    adiantar(pane.dataset.window);
    light('pointer', pane);
  });
  pane.addEventListener('pointerleave', () => light('pointer', null));
  pane.addEventListener('pointerover', event => {
    if (bookOf(event)) light('pointer', bookOf(event));
  });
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

// ── Continue lendo ──
// Ao apontar o botão, a página mostra onde a leitura parou.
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
  if (!pane.querySelector('.cena')) show(pane);
  requestAnimationFrame(() => mount(others));
}
requestAnimationFrame(() => mount(panes));
