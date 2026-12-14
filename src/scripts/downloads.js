import { inventory, removeTexts, savePackage } from '../utils/offline-store.js';
import { downloadSize, downloadState } from '../utils/downloads.js';

const toggle = document.querySelector('#download-toggle');
const tip = document.querySelector('.download-tip');
const hintKey = 'biblia:download-hint';
const hintLimit = 2;
let offeredOnPage = false;
const panel = document.querySelector('#downloads');
const status = panel.querySelector('[role=status]');
const info = panel.querySelector('[data-info]');
const description = panel.querySelector('[data-description]');
const rows = panel.querySelectorAll('[data-edition]');
const action = panel.querySelector('[data-action]');
const finish = panel.querySelector('[data-done]');
const remove = panel.querySelector('[data-remove]');
const details = panel.querySelector('details');
const summary = details.querySelector('summary');
const progress = panel.querySelector('progress');
const supported = import.meta.env.PROD && 'serviceWorker' in navigator && window.indexedDB && window.DecompressionStream;
let packages;
let saved;
let controller;
let refreshId = 0;

function dismissHint() {
  if (tip.contains(document.activeElement)) toggle.focus({ preventScroll: true });
  tip.hidden = true;
  toggle.removeAttribute('aria-describedby');
}

function offerDownload() {
  if (offeredOnPage || panel.open || !navigator.onLine || document.hidden || window.scrollY > 0) return;
  if (document.querySelector('.tool-menu[open], #book-selector.open, .fn-popup.active, #intro-modal.open, #pdf-modal.open')) return;
  try {
    const shown = Number(localStorage.getItem(hintKey)) || 0;
    if (shown >= hintLimit) return;
    localStorage.setItem(hintKey, String(shown + 1));
  } catch { return; }
  // Retomar o foco ou recuperar a conexão não consome a segunda dica.
  offeredOnPage = true;
  tip.hidden = false;
  toggle.setAttribute('aria-describedby', 'download-hint');
  document.addEventListener('click', dismissHint, { once: true });
  window.addEventListener('scroll', dismissHint, { once: true, passive: true });
  window.addEventListener('pagehide', dismissHint, { once: true });
  setTimeout(() => { if (!tip.matches(':focus-within, :hover')) dismissHint(); }, 10000);
}

document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && !tip.hidden) dismissHint();
});

for (const button of document.querySelectorAll('[aria-controls="downloads"]')) {
  button.hidden = false;
  button.onclick = () => {
    offeredOnPage = true;
    dismissHint();
    panel.showModal();
    panel.scrollTop = 0;
    refresh();
  };
}
finish.onclick = panel.querySelector('[data-close]').onclick = () => panel.close();
panel.onclick = event => { if (event.target === panel) panel.close(); };
panel.onclose = () => { details.open = false; };

function renderShortcut(state, done, total) {
  const running = Boolean(controller);
  const label = running ? 'Download em andamento' :
    state === 'new' ? 'Baixar livros para ler sem internet' :
    state === 'update' ? 'Atualização disponível' :
    state === 'paused' ? 'Download pausado' : 'Disponível offline';
  toggle.title = label;
  toggle.setAttribute('aria-label', 'Downloads · ' + label);
  toggle.classList.toggle('pending', !running && state !== 'complete');
  toggle.classList.toggle('downloading', running);
  toggle.style.setProperty('--progress', (done / total * 100) + '%');
  if (state !== 'new' || running) dismissHint();
  else offerDownload();
}

function render(message = '') {
  const { state, pending, done, total, size, editions } = downloadState(packages, saved);
  const complete = state === 'complete';
  const running = Boolean(controller);
  renderShortcut(state, done, total);
  info.hidden = false;
  progress.max = total;
  progress.value = done;
  progress.hidden = !running && state !== 'paused';
  const title = message || (running ? 'Baixando textos…' :
    complete ? 'Disponível offline' : state === 'update' ? 'Atualização disponível' :
    state === 'paused' ? 'Download pausado' : '');
  if (status.textContent !== title) status.textContent = title;
  const count = `${done} de ${total} livros`;
  description.textContent = running ? `${count} · ${downloadSize(size)} restantes. Mantenha esta página aberta.` :
    complete ? 'Você já pode ler e comparar as quatro edições neste aparelho.' :
    state === 'update' ? 'Baixe só o que mudou. A versão anterior continua disponível até a atualização.' :
    state === 'paused' ? count + ' baixados. Retome de onde parou.' :
    'Leia e compare as quatro edições, com introduções e notas.';
  for (const row of rows) {
    const edition = editions.get(row.dataset.edition);
    row.parentElement.hidden = !edition;
    if (!edition) continue;
    const ready = edition.done === edition.total;
    row.classList.toggle('complete', ready);
    row.textContent = ready ? '✓ ' + edition.total + ' livros' :
      !running && state === 'new' ? downloadSize(edition.size) : `${edition.done} / ${edition.total}`;
  }
  action.hidden = !running && complete;
  finish.hidden = running || !complete;
  action.disabled = !running && !navigator.onLine;
  panel.querySelector('[data-offline]').hidden = !action.disabled || complete;
  const label = state === 'update' ? 'Atualizar textos' : saved.size ? 'Retomar' : 'Baixar tudo';
  action.textContent = running ? 'Pausar' : label + ' · ' + downloadSize(size);
  remove.hidden = running || !saved.size;
  details.hidden = !pending.length;
  summary.textContent = running || state === 'paused' ? 'Ver o que falta baixar' :
    state === 'update' ? 'Ver o que será atualizado' : 'Ver livros incluídos';
  if (details.open) showPending(pending);
}

function showPending(pending) {
  const list = pending.length > 1 ? pending.filter(pack => pack.chapters) : pending;
  panel.querySelector('ul').replaceChildren(...list.map(pack => {
    const li = document.createElement('li');
    li.textContent = pack.label;
    return li;
  }));
}
details.ontoggle = () => { if (details.open) showPending(downloadState(packages, saved).pending); };

async function packageList(query, signal) {
  const response = await fetch('/pwa-pacotes.json' + query, { signal, cache: 'no-store' });
  if (!response.ok) throw new Error('Lista indisponível');
  return response.json();
}

async function refresh(message) {
  if (controller || !navigator.serviceWorker?.controller || !supported) return;
  const id = ++refreshId;
  try {
    const [list, books] = await Promise.all([packageList('?resumo'), inventory()]);
    if (id !== refreshId) return;
    packages = list;
    saved = books;
    render(message);
  } catch {
    if (id !== refreshId) return;
    dismissHint();
    toggle.classList.remove('pending', 'downloading');
    toggle.title = 'Leitura sem internet';
    toggle.setAttribute('aria-label', 'Downloads · ' + toggle.title);
    status.textContent = 'Não foi possível consultar os livros. Feche e abra o painel para tentar de novo.';
    action.hidden = finish.hidden = remove.hidden = info.hidden = true;
  }
}

async function download(signal) {
  [packages, saved] = await Promise.all([packageList('', signal), inventory()]);
  const queue = downloadState(packages, saved).pending;
  const space = await navigator.storage?.estimate?.().catch(() => null);
  if (space && space.quota - space.usage < queue.reduce((sum, pack) => sum + pack.storage, 0)) {
    throw new DOMException('Espaço insuficiente', 'QuotaExceededError');
  }
  const cache = await caches.open('biblia-traduzida-leituras');
  const cached = new Set((await cache.keys()).map(request => new URL(request.url).pathname));
  async function transfer(pack) {
    signal.throwIfAborted();
    const response = await fetch(pack.url, { signal, cache: 'no-store' });
    if (!response.ok) throw new Error('Pacote indisponível');
    await savePackage(pack, await response.arrayBuffer(), saved.get(pack.id), signal);
    saved.set(pack.id, pack);
    render();
    // A comparação passa a usar a cópia do IndexedDB.
    await Promise.all(Object.keys(pack.files).filter(path => cached.has(path)).map(path => cache.delete(path)));
  }
  if (queue[0]?.id === 'catalogo') await transfer(queue.shift());
  async function worker() {
    while (queue.length) await transfer(queue.shift());
  }
  const jobs = [worker(), worker(), worker()];
  try { await Promise.all(jobs); }
  catch (error) {
    controller.abort();
    await Promise.allSettled(jobs);
    throw error;
  }
}

async function change(clear = false) {
  if (controller) {
    controller.abort();
    return;
  }
  controller = new AbortController();
  refreshId++;
  if (clear) {
    // Quem removeu os livros já conhece o atalho.
    try { localStorage.setItem(hintKey, String(hintLimit)); } catch {}
    action.hidden = finish.hidden = remove.hidden = true;
    status.textContent = 'Removendo textos…';
  } else render();
  let message;
  try {
    const run = () => clear ? removeTexts() : download(controller.signal);
    if (navigator.locks) {
      await navigator.locks.request('biblia-textos', { ifAvailable: true }, lock => {
        if (lock) return run();
        message = 'Outra aba está gerenciando os textos.';
      });
    } else await run();
  } catch (error) {
    message = clear ? 'Não foi possível remover os textos.' :
      error.name === 'QuotaExceededError' ? 'Espaço insuficiente. Libere espaço e tente novamente.' :
      error.name === 'AbortError' ? 'Download pausado' :
      navigator.onLine ? 'Download interrompido. Confira a conexão e tente novamente.' : 'Download interrompido';
  } finally {
    controller = null;
    await refresh(message);
  }
}

action.onclick = () => change();
remove.onclick = () => {
  if (confirm('Remover os textos baixados deste aparelho? O histórico será mantido.')) change(true);
};

if (!supported) {
  status.textContent = import.meta.env.DEV ? 'O download está disponível na versão publicada do site.' :
    'Este navegador não oferece suporte ao download dos textos.';
} else {
  // A primeira instalação pode falhar antes de o serviço assumir a página.
  if (!navigator.serviceWorker.controller) {
    setTimeout(() => {
      if (!navigator.serviceWorker.controller) {
        status.textContent = 'Para ativar os downloads, confira a conexão e recarregue a página.';
      }
    }, 12000);
  }
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    controller?.abort();
    refresh();
  });
  window.addEventListener('pageshow', event => { if (event.persisted) refresh(); });
  window.addEventListener('focus', () => refresh());
  window.addEventListener('online', () => refresh());
  window.addEventListener('offline', () => refresh());
  refresh();
}
