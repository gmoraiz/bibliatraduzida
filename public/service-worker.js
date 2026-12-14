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
    const asset = path.startsWith('/_astro/') && /\.(js|css)$/.test(path);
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
  for (const name of (await caches.keys()).reverse()) {
    if (name === APP_PREFIX + build.version) continue;
    if (!name.startsWith(APP_PREFIX) && !LEGACY.test(name)) continue;
    // Se a migração falhar, a versão anterior permanece disponível para outra tentativa.
    try { await retireCache(name, readings); }
    catch (error) { console.warn('Cache anterior preservado', name, error); }
  }
  await self.clients.claim();
}

async function matchesRevision(response, revision) {
  const hash = await crypto.subtle.digest('SHA-256', await response.clone().arrayBuffer());
  return Array.from(new Uint8Array(hash, 0, 12), n => n.toString(16).padStart(2, '0')).join('') === revision;
}

async function readContent(path, revision) {
  const cache = await caches.open(READINGS);
  const saved = await cache.match(path);
  if (saved && await matchesRevision(saved, revision)) return saved;

  // Atualiza apenas ao abrir um texto alterado. Uma falha de rede ou de gravação
  // não deve apagar a última cópia nem impedir a leitura da resposta recebida.
  let response;
  try {
    response = await fetch(path, { cache: 'no-cache' });
  } catch {
    if (saved) return saved;
    if (path.endsWith('.json')) return Response.error();
    return new Response('<!doctype html><html lang="pt-BR"><meta charset="utf-8">' +
      '<meta name="viewport" content="width=device-width, initial-scale=1">' +
      '<title>Leitura offline</title><p>Esta página ainda não foi salva neste aparelho.</p>' +
      '<a href="/">Voltar à página inicial</a></html>',
      { status: 503, headers: { 'Content-Type': 'text/html; charset=utf-8' } });
  }
  // Durante a publicação o servidor ainda pode entregar arquivos de outra versão.
  if (!response.ok || !await matchesRevision(response, revision)) return saved || response;
  try { await cache.put(path, response.clone()); }
  catch (error) { console.warn('Não foi possível salvar a leitura', error); }
  return response;
}

async function serve(request, path) {
  if (path.endsWith('/index.html')) path = path.slice(0, -'index.html'.length);
  if (build.shell.includes(path)) {
    return await (await appCache()).match(path) || fetch(request);
  }
  if (path.startsWith('/_astro/')) {
    return await (await caches.open(READINGS)).match(path) || fetch(request);
  }

  // O Astro serve o mesmo HTML para ?v= e ?compare=. O leitor aplica a seleção.
  const index = await getRevisions();
  if (!index) return await (await caches.open(READINGS)).match(path) || fetch(request);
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
    if ((path.startsWith('/edicoes/') && !path.endsWith('.json')) || path === '/pe.figueiredo.png') {
      // Fac-símiles e fotografias editoriais ficam fora do armazenamento offline.
      event.respondWith(fetch(request, { cache: 'no-store' }));
      return;
    }
    event.respondWith(serve(request, path));
  });
}
