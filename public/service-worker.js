import { readFiles, signature } from '../src/utils/offline-store.js';
import theme from '../shared/tema.json';

// O build do Astro injeta a versão, os arquivos da interface e o índice de revisões.
const build = self.BIBLIA_BUILD;
const APP_PREFIX = 'biblia-traduzida-app-';
const READINGS = 'biblia-traduzida-leituras';
const LEGACY = /^biblia-traduzida-(?:v\d+|[0-9a-f]{7,40})$/;
const appCache = () => caches.open(APP_PREFIX + build.version);

async function install() {
  const cache = await appCache();
  const paths = [...build.shell, build.indexUrl];
  await cache.addAll(paths.map(path => new Request(path, { cache: 'reload' })));
  // Estes caminhos fixos podem vir de publicações diferentes na CDN.
  // Só trocar a interface quando também o leitor dos livros baixados conferir.
  for (const [path, revision] of Object.entries(build.pages)) {
    if (await matchesRevision(await cache.match(path), revision)) continue;
    const fresh = await fetchRevision(path, revision);
    if (!fresh) throw new Error('Página divergente: ' + path);
    await cache.put(path, fresh);
  }
  for (const path of [build.indexUrl, build.packagesUrl].filter(Boolean)) {
    if (!await matchesRevision(await cache.match(path), path.split('.').at(-2))) {
      throw new Error('Índice de leitura divergente');
    }
  }
  await self.skipWaiting();
}

let revisions;
async function getRevisions() {
  if (!revisions) {
    const index = await (await appCache()).match(build.indexUrl);
    if (index) revisions = await index.json();
  }
  return revisions;
}

// A página HTML salva pode continuar referenciando um CSS ou JS de outra versão.
// Mantemos esses arquivos com o nome original, que já inclui o hash do Astro.
async function retireCache(name, readings) {
  const previous = await caches.open(name);
  const legacy = LEGACY.test(name);
  const index = legacy && await getRevisions();
  if (legacy && !index) return;
  for (const request of await previous.keys()) {
    const url = new URL(request.url);
    if (url.origin !== self.location.origin) continue;
    const path = url.pathname;
    const asset = path.startsWith('/_astro/') && /\.(js|css|ttf|woff2)$/.test(path);
    const reading = legacy && index[path];
    if (!reading && !(asset && !build.shell.includes(path))) continue;
    if (await readings.match(path)) continue;
    const response = await previous.match(request);
    if (response) await readings.put(path, response);
  }
  await caches.delete(name);
}

async function activate() {
  const readings = await caches.open(READINGS);
  let changed = false;
  for (const name of (await caches.keys()).reverse()) {
    if (name === APP_PREFIX + build.version) continue;
    if (!name.startsWith(APP_PREFIX) && !LEGACY.test(name)) continue;
    // Se a migração falhar, a versão anterior permanece disponível para outra tentativa.
    try {
      const cache = await caches.open(name);
      const previous = await cache.match('/') || await cache.match('/index.html');
      if (previous && !await matchesRevision(previous, build.pages['/'])) changed = true;
      await retireCache(name, readings);
    } catch (error) { console.warn('Cache anterior preservado', name, error); }
  }
  await self.clients.claim();
  // A página antiga ainda roda o JS antigo. Ela não sabe pedir uma atualização.
  // Reabrir apenas a raiz já aberta, sem interromper capítulos ou comparações.
  if (changed) {
    const windows = await self.clients.matchAll({ type: 'window' });
    for (const client of windows) {
      const { pathname } = new URL(client.url);
      if (pathname !== '/' && pathname !== '/index.html') continue;
      client.navigate(client.url).catch(() => {}); // a aba pode já ter fechado
    }
  }
}

async function matchesRevision(response, revision) {
  return response?.ok && await signature(await response.clone().arrayBuffer()) === revision;
}

async function fetchRevision(path, revision) {
  const response = await fetch(path + '?rev=' + revision, { cache: 'no-store' });
  if (await matchesRevision(response, revision)) return response;
}

function offlinePage() {
  // A raiz do aplicativo instalado tentaria abrir esta mesma página.
  // Recarregar mantém a consulta e o fragmento, que não chega ao worker.
  const font = build.shell.find(path => path.includes('literata_regular') && path.endsWith('.woff2'));
  return new Response(`<!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Leitura sem internet | Bíblia Traduzida</title>
    <style>
      ${font ? `@font-face{font-family:Literata;src:url("${font}")}` : ''}
      body{background:${theme.light.paper};color:${theme.light.ink};--accent:${theme.light.accent};
        font:18px/1.65 Literata,Georgia,serif;margin:12vh auto;padding:0 20px;max-width:34rem}
      body.dark{background:${theme.dark.paper};color:${theme.dark.ink};--accent:${theme.dark.accent}}
      h1{font-size:1.75rem;line-height:1.35}
      a,button{display:inline-flex;align-items:center;min-height:48px;color:var(--accent);
        background:none;border:0;font:inherit;padding:0 16px;cursor:pointer}
      button{background:var(--accent);color:${theme.light.paper};border-radius:10px}
      .dark button{color:${theme.dark.paper}}
    </style></head><body>
    <script>try{if(localStorage.getItem('biblia:theme')==='dark')document.body.classList.add('dark')}catch{}</script>
    <main><h1>Leitura sem internet</h1>
    <p>Esta página ainda não foi salva neste aparelho. Conecte-se à internet e tente novamente.</p>
    <button type="button" onclick="location.reload()">Tentar novamente</button>
    <a href="${build.firstChapter}">Abrir Gênesis 1</a></main></body></html>`,
    { status: 503, headers: { 'Content-Type': 'text/html; charset=utf-8' } });
}

async function readContent(path, revision) {
  const cache = await caches.open(READINGS);
  const saved = await cache.match(path);
  if (saved && await matchesRevision(saved, revision)) return saved;

  // Atualiza apenas ao abrir um texto alterado. Uma falha de rede ou de gravação
  // não deve apagar a última cópia nem impedir a leitura da resposta recebida.
  let response;
  try {
    if (path === build.firstChapter) {
      response = await (await appCache()).match(path + 'index.html');
    }
    response ||= await fetch(path, { cache: 'no-cache' });
  } catch {
    if (saved) return saved;
    if (path.endsWith('.json')) return Response.error();
    // A liturgia já consultou o texto e os índices, mesmo sem abrir o HTML.
    if (build.packagesUrl && path.startsWith('/figueiredo/')) {
      const chapter = await downloaded(path, cache);
      if (chapter) return chapter;
    }
    return offlinePage();
  }
  // Durante a publicação o servidor ainda pode entregar arquivos de outra versão.
  if (!response.ok) return saved || response;
  if (!await matchesRevision(response, revision)) {
    const fresh = await fetchRevision(path, revision).catch(() => null);
    if (!fresh) return saved || response;
    response = fresh;
  }
  try {
    // Um download pode ter terminado enquanto a rede respondia.
    if (!path.endsWith('.json') || !build.packagesUrl || !(await downloaded(path))) {
      await cache.put(path, response.clone());
    }
  }
  catch (error) { console.warn('Não foi possível salvar a leitura', error); }
  return response;
}

let packages;
async function getPackages() {
  if (!packages) {
    const response = await (await appCache()).match(build.packagesUrl);
    packages = await response.json();
  }
  return packages;
}

async function packageList(index) {
  const list = (await getPackages()).map(pack => {
    const base = '/edicoes/' + pack.id + '/';
    const paths = pack.chapters
      ? [base + 'index.json', ...pack.chapters.map(n => base + n + '.json')]
      : ['/edicoes/index.json'];
    return { ...pack, files: Object.fromEntries(paths.map(path => [path, index[path]])) };
  });
  return Response.json(list);
}

async function downloaded(path, visits) {
  if (path.startsWith('/edicoes/') && path.endsWith('.json')) {
    const [text] = await readFiles([path]);
    if (text) return new Response(text, { headers: { 'Content-Type': 'application/json' } });
    return;
  }
  const match = path.match(/^\/([\w-]+)\/([\w-]+)\/(\d+)\/?$/);
  if (!match) return;
  const [, edition, book, number] = match;
  const dir = `/edicoes/${edition}/${book}/`;
  const files = [dir + number + '.json', dir + 'index.json', '/edicoes/index.json'];
  // Um download pausado pode ter apenas o catálogo no IndexedDB.
  const stored = visits ? await readFiles(files).catch(() => []) : await readFiles(files);
  const [text, index, catalog] = visits
    ? await Promise.all(files.map(async (file, i) => stored[i] || (await visits.match(file))?.text()))
    : stored;
  if (!text || !index || !catalog) return;
  const chapters = {};
  for (const pack of await getPackages()) {
    const [id, name] = pack.id.split('/');
    if (id === edition) chapters[name] = pack.chapters;
  }
  const shell = await (await appCache()).match('/leitura/index.html');
  const payload = JSON.stringify({ offline: true, catalog: JSON.parse(catalog),
    index: JSON.parse(index), chapterData: JSON.parse(text), chapters }).replaceAll('<', '\\u003c');
  return new Response((await shell.text()).replace('"OFFLINE_DATA"', () => payload), {
    headers: { 'Content-Type': 'text/html; charset=utf-8' },
  });
}

async function serve(request, path) {
  if (path === '/pwa-versao.json') {
    // Apenas o serviço ativo conhece a versão de fato instalada. Um cache
    // deixado por uma instalação interrompida não comprova a atualização.
    const response = await fetch(request, { cache: 'no-store' });
    if (!response.ok) return response;
    const { version } = await response.json();
    return Response.json({ version, installed: build.version });
  }
  if (path.endsWith('/index.html')) path = path.slice(0, -'index.html'.length);
  if (path === '/liturgia/' || path === '/liturgia') path = '/liturgia/index.html';
  if (build.shell.includes(path)) {
    return await (await appCache()).match(path) || fetch(request);
  }
  if (path.startsWith('/_astro/')) {
    const cache = await caches.open(READINGS);
    const saved = await cache.match(path);
    if (saved) return saved;
    const response = await fetch(request);
    // O que fica fora da instalação, como os evangelistas do início, é guardado no primeiro uso.
    if (response.ok) {
      try { await cache.put(path, response.clone()); }
      catch (error) { console.warn('Não foi possível guardar o arquivo', path, error); }
    }
    return response;
  }
  // O cabeçalho só compara as revisões dos livros. As assinaturas de cada
  // capítulo são necessárias apenas ao iniciar ou retomar o download.
  if (build.packagesUrl && path === '/pwa-pacotes.json' && new URL(request.url).searchParams.has('resumo')) {
    return (await appCache()).match(build.packagesUrl);
  }

  // O Astro serve o mesmo HTML para ?v= e ?compare=. O leitor aplica a seleção.
  const index = await getRevisions();
  if (!index) return await (await caches.open(READINGS)).match(path) || fetch(request);
  if (build.packagesUrl && path === '/pwa-pacotes.json') return packageList(index);
  if (build.packagesUrl && typeof indexedDB !== 'undefined') {
    try {
      const response = await downloaded(path);
      if (response) return response;
    } catch (error) { console.warn('Não foi possível consultar os textos', error); }
  }
  if (index[path + '/']) path += '/';
  return index[path] ? readContent(path, index[path]) : fetch(request);
}

if (build) {
  self.addEventListener('install', event => event.waitUntil(install()));
  self.addEventListener('activate', event => event.waitUntil(activate()));
  self.addEventListener('fetch', event => {
    const { request } = event;
    const url = new URL(request.url);
    if (request.method !== 'GET' || url.origin !== self.location.origin) return;
    const path = url.pathname;
    if (path.startsWith('/pdfs/') || (path.startsWith('/edicoes/') && !path.endsWith('.json')) || path === '/pe.figueiredo.png') {
      // Fac-símiles e fotografias editoriais ficam fora do armazenamento offline.
      event.respondWith(fetch(request, { cache: 'no-store' }));
      return;
    }
    event.respondWith(serve(request, path));
  });
}
