import { inventory, removeTexts, savePackage } from '../utils/offline-store.js';

const panel = document.querySelector('#downloads');
const status = panel.querySelector('[role=status]');
const action = panel.querySelector('[data-action]');
const remove = panel.querySelector('[data-remove]');
const details = panel.querySelector('details');
const progress = panel.querySelector('progress');
let packages;
let saved;
let controller;
let refreshId = 0;

const pending = () => packages.filter(pack => saved.get(pack.id)?.revision !== pack.revision);
const sum = (list, field) => list.reduce((total, item) => total + item[field], 0);
const mb = bytes => (bytes / 1e6).toLocaleString('pt-BR', { maximumFractionDigits: 1 }) + ' MB';

function render(message = '') {
  const missing = pending();
  const total = packages.length - 1;
  const done = total - missing.filter(pack => pack.chapters).length;
  const updating = missing.some(pack => saved.has(pack.id));
  const running = Boolean(controller);
  panel.hidden = false;
  progress.max = total;
  progress.value = done;
  progress.hidden = !running && !saved.size;
  const count = `${done} de ${total} livros`;
  status.textContent = message || (running ? 'Baixando textos…' :
    !missing.length ? 'Disponível offline' : updating ? 'Atualização disponível' :
    saved.size ? 'Download pausado' : 'Leitura sem internet');
  panel.querySelector('[data-size]').textContent = count + (missing.length
    ? ` · ${mb(sum(missing, 'size'))} para baixar` : ' · Todas as edições');
  action.hidden = !running && !missing.length;
  action.textContent = running ? 'Pausar' : updating ? 'Atualizar textos' :
    saved.size ? 'Retomar' : 'Baixar todos os textos';
  remove.hidden = running || !saved.size;
  details.hidden = !missing.length;
  if (details.open) showPending();
}

function showPending() {
  panel.querySelector('ul').replaceChildren(...pending().map(pack => {
    const li = document.createElement('li');
    li.textContent = pack.label;
    return li;
  }));
}
details.ontoggle = () => { if (details.open) showPending(); };

async function refresh(message) {
  if (controller || !navigator.serviceWorker.controller) return;
  const id = ++refreshId;
  try {
    const response = await fetch('/pwa-pacotes.json', { cache: 'no-store' });
    if (!response.ok) throw new Error('Lista indisponível');
    const [list, books] = await Promise.all([response.json(), inventory()]);
    if (id !== refreshId) return;
    packages = list;
    saved = books;
    render(message);
  } catch {
    if (id !== refreshId) return;
    panel.hidden = false;
    status.textContent = 'Não foi possível consultar os textos offline.';
    action.hidden = remove.hidden = details.hidden = true;
  }
}

async function download(signal) {
  saved = await inventory();
  const queue = pending();
  const space = await navigator.storage?.estimate?.().catch(() => null);
  if (space && space.quota - space.usage < sum(queue, 'storage')) {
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
    action.hidden = remove.hidden = true;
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
      error.name === 'AbortError' ? 'Download pausado' : 'Download interrompido. Confira a conexão e tente novamente.';
  } finally {
    controller = null;
    await refresh(message);
  }
}

action.onclick = () => change();
remove.onclick = () => {
  if (confirm('Remover os textos baixados deste aparelho? O histórico será mantido.')) change(true);
};

if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  if (!window.indexedDB || !window.DecompressionStream) {
    panel.hidden = false;
    status.textContent = 'Este navegador não oferece suporte ao download dos textos.';
  } else {
    navigator.serviceWorker.addEventListener('controllerchange', () => {
      controller?.abort();
      refresh();
    });
    window.addEventListener('pageshow', event => { if (event.persisted) refresh(); });
    window.addEventListener('focus', () => refresh());
    refresh();
  }
}
