import 'fake-indexeddb/auto';
import { inventory, readFiles, removeTexts, savePackage } from '../src/utils/offline-store.js';
import { downloadSize, downloadState } from '../src/utils/downloads.js';
import test from 'node:test';
import assert from 'node:assert/strict';
import { createHash, webcrypto } from 'node:crypto';
import { readFileSync, mkdtempSync, mkdirSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { runInNewContext } from 'node:vm';
import { buildPwa } from '../scripts/pwa.mjs';

const chapter = '/figueiredo/genesis/1/';
const json = '/edicoes/vulgata/genesis/1.json';
const origin = 'https://bibliatraduzida.com';

// Executa o artefato final contra duas publicações pequenas, sem acesso à rede.
function site(t) {
  const root = mkdtempSync(join(tmpdir(), 'biblia-pwa-'));
  t.after(() => rmSync(root, { recursive: true, force: true }));
  const stores = new Map();
  const caches = {
    keys: () => [...stores.keys()],
    delete: name => stores.delete(name),
    open(name) {
      if (!stores.has(name)) {
        const files = new Map();
        stores.set(name, {
          keys: () => [...files.keys()].map(path => new Request(origin + path)),
          put: (path, response) => files.set(path, response.clone()),
          match: key => files.get(key.url ? key.url.slice(origin.length) : key)?.clone(),
          async addAll(requests) {
            for (const req of requests) {
              const path = new URL(req.url).pathname;
              this.put(path, new Response(readFileSync(join(output, path === '/' ? 'index.html' : path))));
            }
          },
        });
      }
      return stores.get(name);
    },
  };
  let output;
  async function publish(version, fetch, files = {}, windows = [], stale = {}) {
    output = join(root, version);
    for (const [path, body] of Object.entries({
      '/index.html': version, '/manifest.webmanifest': '{}',
      '/icons/icon-180.png': '', '/icons/icon-192.png': 'retrato', '/icons/icon-512.png': '',
      '/icons/maskable-512.png': 'retrato',
      ['/_astro/' + version + '.css']: version,
      ['/_astro/literata_regular.' + version + '.woff2']: version,
      [chapter + 'index.html']: version, [json]: '{}',
      '/edicoes/test.pdf': '', '/edicoes/test.png': '', ...files,
    })) {
      const target = join(output, path);
      mkdirSync(dirname(target), { recursive: true });
      writeFileSync(target, body);
    }
    buildPwa(output);
    for (const [path, body] of Object.entries(stale)) writeFileSync(join(output, path), body);
    const events = {};
    const self = {
      location: new URL(origin), clients: { claim() {}, matchAll: () => windows }, skipWaiting() {},
      addEventListener(type, fn) { events[type] = fn; },
    };
    runInNewContext(readFileSync(join(output, 'service-worker.js'), 'utf8'), {
      self, caches, URL, Response, indexedDB, crypto: webcrypto, fetch, console,
      Request: class extends Request {
        constructor(path, init) { super(new URL(path, origin), init); }
      },
    });
    const waitUntil = promise => promise;
    await events.install({ waitUntil });
    await events.activate({ waitUntil });
    return path => {
      let response;
      events.fetch({ request: new Request(origin + path), respondWith(value) { response = value; } });
      return response;
    };
  }
  return { caches, publish, bytes: path => readFileSync(join(output, path)) };
}

test('instalação limpa abre Gênesis 1 e Literata sem rede antes de qualquer visita', async t => {
  const { publish, caches } = site(t);
  const requests = [];
  const read = await publish('pwa', path => {
    requests.push(path);
    throw new Error('offline');
  });
  assert.equal(await (await read('/')).text(), 'pwa');
  assert.equal(await (await read('/#inicio')).text(), 'pwa');
  assert.equal(await (await read('/icons/icon-192.png')).text(), 'retrato');
  assert.equal(await (await read('/icons/maskable-512.png')).text(), 'retrato');
  assert.equal(await (await read('/_astro/literata_regular.pwa.woff2')).text(), 'pwa');
  assert.equal(await (await read(chapter + '#retomar')).text(), 'pwa');
  assert.equal(await (await read(chapter + 'index.html?v=2')).text(), 'pwa');
  assert.equal(await (await read(chapter.slice(0, -1))).text(), 'pwa');
  assert.equal(await caches.open('biblia-traduzida-leituras').match(chapter).text(), 'pwa');
  assert.deepEqual(requests, []);
});

test('a fonte completa, os evangelistas, os vitrais e as iluminuras ficam fora da instalação e são guardados no primeiro uso', async t => {
  const { publish } = site(t);
  const requests = [];
  const obras = {
    '/_astro/literata_regular.pwa.ttf': 'grego',
    '/_astro/evangelistas.pwa.js': 'vitrais',
    '/_astro/evangelistas-mateus-marcos.pwa.webp': 'mateus e marcos',
    '/_astro/evangelistas-lucas-joao.pwa.webp': 'lucas e joao',
    '/_astro/evangelhos.pwa.webp': 'evangelhos',
    '/_astro/atos.pwa.webp': 'pentecostes',
    '/_astro/paulinas.pwa.webp': 'paulo',
    '/_astro/carta-tiago.pwa.webp': 'tiago',
    '/_astro/carta-pedro.pwa.webp': 'pedro',
    '/_astro/carta-joao.pwa.webp': 'joao',
    '/_astro/carta-judas.pwa.webp': 'judas',
    '/_astro/apocalipse.pwa.webp': 'nova jerusalém',
    '/_astro/pentateuco.pwa.webp': 'criacao',
    '/_astro/historicos.pwa.webp': 'uncao',
    '/_astro/friso-samuel.pwa.webp': 'friso',
    '/_astro/poeticos.pwa.webp': 'harpa',
    '/_astro/profetas-maiores.pwa.webp': 'isaias',
    '/_astro/profetas-menores.pwa.webp': 'iluminura',
  };
  const read = await publish('pwa', request => {
    requests.push(new URL(request.url).pathname);
    return new Response('vitrais');
  }, {
    '/_astro/arcade.pwa.js': 'arcada',
    ...obras,
  });
  assert.equal(await (await read('/_astro/arcade.pwa.js')).text(), 'arcada');
  assert.deepEqual(requests, []);
  for (let i = 0; i < 2; i++) {
    for (const path of Object.keys(obras)) assert.equal(await (await read(path)).text(), 'vitrais');
  }
  assert.deepEqual(requests, Object.keys(obras));
});

test('só a troca do HTML do início reabre a home, mantendo o endereço e a leitura em outra aba', async t => {
  const { publish } = site(t);
  const reopened = [];
  const tabs = ['/?aba=nt#inicio', '/index.html', chapter + '?v=2', '/liturgia/', '/creditos/']
    .map(path => ({ url: origin + path, navigate: async url => reopened.push(url) }));
  const offline = () => { throw new Error('offline'); };
  await publish('a', offline, {}, tabs);
  await publish('b', offline, { '/index.html': 'a' }, tabs);
  assert.deepEqual(reopened, []);
  const read = await publish('c', offline, {}, tabs);
  assert.deepEqual(reopened, [tabs[0].url, tabs[1].url]);
  assert.equal(await (await read('/?aba=nt#inicio')).text(), 'c');
});

test('o serviço confirma a versão da home antes de substituir a cópia offline', async t => {
  const { publish } = site(t);
  const old = await publish('antiga');
  const stale = { '/index.html': 'antiga' };
  await assert.rejects(publish('incompleta', () => new Response('antiga'), {}, [], stale), /Página divergente: \/$/);
  assert.equal(await (await old('/')).text(), 'antiga');
  const read = await publish('nova', (path, options) => {
    assert.match(path, /^\/\?rev=[a-f0-9]+$/);
    assert.equal(options.cache, 'no-store');
    return new Response('nova');
  }, {}, [], stale);
  assert.equal(await (await read('/')).text(), 'nova');
});

test('a versão publicada é consultada sem cache e comparada com o serviço ativo', async t => {
  const { publish, bytes } = site(t);
  const path = '/pwa-versao.json';
  let requests = 0;
  const read = await publish('ativa', (request, options) => {
    assert.equal(request.url, origin + path);
    assert.equal(options.cache, 'no-store');
    requests++;
    return new Response(bytes(path));
  });
  const { version: installed } = JSON.parse(bytes(path));
  assert.match(installed, /^[a-f0-9]{24}$/);
  assert.deepEqual(await (await read(path)).json(), { version: installed, installed });

  // Uma tentativa interrompida pode já ter criado o cache da nova versão.
  await assert.rejects(publish('outra', () => new Response('antiga'), {}, [], {
    [chapter + 'index.html']: 'antiga',
  }), /Página divergente/);
  const { version } = JSON.parse(bytes(path));
  assert.notEqual(version, installed);
  assert.deepEqual(await (await read(path)).json(), { version, installed });
  assert.equal(requests, 2);
});

test('a instalação recupera Gênesis 1, leitor e liturgia quando a CDN mistura versões', async t => {
  const { publish } = site(t);
  const pages = [chapter + 'index.html', '/leitura/index.html', '/liturgia/index.html', '/liturgia/indice.json'];
  const files = Object.fromEntries(pages.map(path => [path, 'nova ' + path]));
  const stale = Object.fromEntries(pages.map(path => [path, 'antiga']));
  const requests = [];
  const read = await publish('nova', (url, options) => {
    assert.equal(options.cache, 'no-store');
    const { pathname, search } = new URL(url, origin);
    assert.match(search, /^\?rev=[a-f0-9]{24}$/);
    requests.push(pathname);
    return new Response(files[pathname]);
  }, files, [], stale);
  assert.deepEqual(requests.sort(), pages.sort());
  assert.equal(await (await read(chapter)).text(), files[chapter + 'index.html']);
  assert.equal(await (await read('/liturgia/')).text(), files['/liturgia/index.html']);
  assert.equal(await (await read('/liturgia/indice.json')).text(), files['/liturgia/indice.json']);
});

test('uma instalação anterior recebe o manifesto e os ícones versionados mesmo ao reabrir offline', async t => {
  const { publish } = site(t);
  const offline = () => { throw new Error('offline'); };
  const old = await publish('antes', offline, {
    '/manifest.webmanifest': '{"icons":[{"src":"icons/icon-192.png"}]}',
    '/icons/icon-192.png': 'anterior',
  });
  assert.equal(await (await old('/icons/icon-192.png')).text(), 'anterior');
  const manifest = readFileSync(new URL('../public/manifest.webmanifest', import.meta.url), 'utf8');
  const read = await publish('depois', offline, {
    '/manifest.webmanifest': manifest, '/icons/icon-180.png': 'Apple', '/icons/icon-512.png': 'grande',
  });
  const { icons } = await (await read('/manifest.webmanifest')).json();
  assert.deepEqual(await Promise.all(icons.map(async ({ src }) => (await read('/' + src)).text())),
    ['retrato', 'grande', 'retrato']);
  assert.equal(await (await read('/icons/icon-180.png?v=nova')).text(), 'Apple');
});

test('um capítulo visitado recupera o HTML novo por revisão e o mantém sem rede', async t => {
  const { publish } = site(t);
  const path = '/figueiredo/genesis/2/';
  const old = await publish('antes', () => new Response('anterior'), { [path + 'index.html']: 'anterior' });
  await old(path);
  const requests = [];
  const read = await publish('depois', (url, options) => {
    requests.push([url, options.cache]);
    return new Response(url === path ? 'anterior' : 'atual');
  }, { [path + 'index.html']: 'atual' });
  assert.equal(await (await read(path + '?v=3')).text(), 'atual');
  assert.equal(await (await read(path + '?compare=vulgata')).text(), 'atual');
  const revision = createHash('sha256').update('atual').digest('hex').slice(0, 24);
  assert.deepEqual(requests, [[path, 'no-cache'], [path + '?rev=' + revision, 'no-store']]);
});

test('uma retomada sem cópia oferece Gênesis 1 e permite repetir sem redirecionar à raiz', async t => {
  const { publish } = site(t);
  const path = '/vulgata/genesis/2/';
  const resume = path + '?compare=figueiredo#retomar';
  let online = false;
  const read = await publish('nova', url => {
    assert.equal(url, path);
    if (!online) throw new Error('offline');
    return new Response('Genesis II');
  }, { [path + 'index.html']: 'Genesis II' });
  const error = await read(resume);
  assert.equal(error.status, 503);
  const html = await error.text();
  assert.doesNotMatch(html, /href="\/"/);
  assert.ok(html.includes('href="' + chapter + '"'));
  assert.match(html, /location\.reload\(\)">Tentar novamente/);
  assert.equal(await (await read(chapter)).text(), 'nova');
  online = true;
  assert.equal(await (await read(resume)).text(), 'Genesis II');
  online = false;
  assert.equal(await (await read(resume)).text(), 'Genesis II');
});

test('atualização preserva leituras, versões de CSS ainda usadas e downloads pessoais', async t => {
  const { caches, publish } = site(t);
  const second = '/figueiredo/genesis/2/';
  const initial = await publish('a', path => new Response(path === json ? '{}' : 'a'), {
    [second + 'index.html']: 'a',
  });
  await initial(chapter + '?v=2');
  await initial(second);
  await initial(json);
  caches.open('biblia-traduzida-downloads').put('/livro', new Response('salvo'));
  caches.open('outro-app');
  const requests = [];
  let serverText;
  const updated = await publish('b', path => {
    requests.push(path);
    if (!serverText) throw new Error('offline');
    return new Response(serverText);
  }, { [second + 'index.html']: 'b' });
  assert.equal(caches.keys().filter(k => k.startsWith('biblia-traduzida-app-')).length, 1);
  assert.ok(caches.keys().includes('outro-app'));
  assert.ok(caches.open('biblia-traduzida-downloads').match('/livro'));
  assert.equal(await (await updated('/')).text(), 'b');
  assert.equal(await (await updated('/_astro/a.css')).text(), 'a');
  assert.equal(await (await updated('/_astro/literata_regular.a.woff2')).text(), 'a');
  assert.equal(await (await updated(json)).text(), '{}');
  assert.deepEqual(requests, []);
  // Gênesis 1 também vem com o serviço novo. A visita antiga não deve se sobrepor.
  assert.equal(await (await updated(chapter + '?compare=vulgata')).text(), 'b');
  assert.deepEqual(requests, []);
  assert.equal(await (await updated(second + '?compare=vulgata')).text(), 'a');
  serverText = 'publicação incompleta';
  assert.equal(await (await updated(second + 'index.html')).text(), 'a');
  serverText = 'b';
  assert.equal(await (await updated(second)).text(), 'b');
  assert.equal(await (await updated(second + '?v=5')).text(), 'b');
  const revision = createHash('sha256').update('b').digest('hex').slice(0, 24);
  assert.deepEqual(requests, [second, second, second + '?rev=' + revision, second]);
});

test('migra o cache antigo e deixa fac-símiles e fotos fora do acervo offline', async t => {
  const { caches, publish } = site(t);
  const old = caches.open('biblia-traduzida-ab4f7c0');
  const second = '/figueiredo/genesis/2/';
  old.put(second + '?v=1', new Response('anterior'));
  old.put('/edicoes/test.pdf', new Response('pdf'));
  const read = await publish('nova', (request, options) => {
    if (typeof request === 'string') return new Response('', { status: 503 });
    assert.equal(options.cache, 'no-store');
    return new Response('online');
  }, { [second + 'index.html']: 'nova' });
  assert.equal(await (await read(second)).text(), 'anterior');
  assert.ok(!caches.keys().includes('biblia-traduzida-ab4f7c0'));
  for (const path of ['/pdfs/test.pdf', '/edicoes/test.pdf', '/edicoes/test.png']) {
    assert.equal(await (await read(path)).text(), 'online');
    assert.ok(!caches.open('biblia-traduzida-leituras').match(path));
  }
});

test('liturgia offline abre o índice e o capítulo já consultado mesmo sem baixar o livro', async t => {
  const { publish } = site(t);
  // Gênesis 1 já vem na instalação. Aqui o HTML precisa ser montado dos JSONs.
  const second = '/figueiredo/genesis/2/';
  const book = '/edicoes/figueiredo/genesis/index.json';
  const text = '/edicoes/figueiredo/genesis/2.json';
  const files = {
    '/liturgia/index.html': 'hoje', '/liturgia/indice.json': '{}',
    '/leitura/index.html': '"OFFLINE_DATA"',
    '/edicoes/index.json': JSON.stringify([{ id: 'figueiredo', livros: [book.slice(1)] }]),
    [second + 'index.html']: 'HTML não visitado',
    [book]: JSON.stringify({ id: 'genesis', capitulos: [1, 2] }),
    '/edicoes/figueiredo/genesis/1.json': JSON.stringify({ num: 1, versiculos: [] }),
    [text]: JSON.stringify({ num: 2, versiculos: [] }),
  };
  let online = true;
  const read = await publish('liturgia', path => {
    if (!online) throw new Error('offline');
    return new Response(files[path]);
  }, files);
  for (const path of ['/edicoes/index.json', book, text]) await read(path);
  online = false;
  for (const path of ['/liturgia/', '/liturgia/index.html', '/liturgia']) {
    assert.equal(await (await read(path)).text(), 'hoje');
  }
  assert.equal(await (await read('/liturgia/indice.json')).text(), '{}');
  assert.equal((await (await read(text)).json()).num, 2);
  assert.equal((await (await read(second + '?v=1')).json()).chapterData.num, 2);
});

test('o download preserva a última revisão completa e substitui apenas o livro alterado', async t => {
  const { caches, publish, bytes } = site(t);
  const file = '/edicoes/figueiredo/genesis/1.json';
  const index = '/edicoes/figueiredo/genesis/index.json';
  const offline = () => { throw new Error('offline'); };
  const files = {
    '/leitura/index.html': '"OFFLINE_DATA"',
    '/edicoes/index.json': JSON.stringify([
      { id: 'figueiredo', livros: [index.slice(1)] },
      { id: 'vulgata', livros: ['edicoes/vulgata/genesis/index.json'] },
    ]),
    [index]: JSON.stringify({ id: 'genesis', capitulos: [1], titulo: 'Gênesis' }),
    '/edicoes/vulgata/genesis/index.json': JSON.stringify({ id: 'genesis', capitulos: [1], titulo: 'Genesis' }),
    [file]: JSON.stringify({ texto: 'anterior' }),
  };
  const initial = await publish('um', offline, files);
  const manifest = () => JSON.parse(bytes('/textos.json'));
  const android = manifest();
  assert.equal(android.schema, 1);
  assert.equal(android.minApp, 9);
  assert.ok(android.revision > 0);
  assert.deepEqual(Object.keys(android.books), ['figueiredo/genesis', 'vulgata/genesis']);
  const list = await (await initial('/pwa-pacotes.json')).json();
  assert.equal(list.length, 3);
  const summary = await (await initial('/pwa-pacotes.json?resumo')).json();
  assert.deepEqual(summary, list.map(({ files, ...metadata }) => metadata));
  const first = downloadState(summary, await inventory());
  assert.equal(first.state, 'new');
  assert.equal(first.total, 2);
  assert.equal(first.editions.size, 2);
  assert.equal(first.size, summary.reduce((sum, pack) => sum + pack.size, 0));
  const signal = new AbortController().signal;
  for (const pack of list) {
    assert.ok(Object.keys(pack.files).every(path => path.endsWith('.json')));
    await savePackage(pack, bytes(pack.url), null, signal);
    if (pack.id === 'figueiredo/genesis') {
      const partial = downloadState(summary, await inventory());
      assert.equal(partial.state, 'paused');
      assert.equal(partial.done, 1);
      assert.equal(partial.editions.get('figueiredo').done, 1);
      assert.equal(partial.editions.get('vulgata').done, 0);
    }
  }
  const old = await inventory();
  assert.equal(old.size, 3);
  assert.equal(downloadState(summary, old).state, 'complete');
  const layout = await publish('nova-interface', offline, files);
  assert.deepEqual(manifest().books, android.books);
  const unchanged = await (await layout('/pwa-pacotes.json?resumo')).json();
  assert.equal(downloadState(unchanged, old).state, 'complete');
  caches.open('biblia-traduzida-leituras').put(chapter, new Response('HTML anterior'));
  files[file] = JSON.stringify({ texto: 'revisado </script>' });
  const updated = await publish('dois', offline, files);
  const packs = await (await updated('/pwa-pacotes.json')).json();
  const pending = packs.filter(pack => old.get(pack.id).revision !== pack.revision);
  assert.deepEqual(pending.map(pack => pack.id), ['figueiredo/genesis']);
  const [pack] = pending;
  const next = await (await updated('/pwa-pacotes.json?resumo')).json();
  const update = downloadState(next, old);
  assert.equal(update.state, 'update');
  assert.equal(update.size, pack.size);
  assert.equal(update.done, 1);
  assert.match(downloadSize(update.size), /[1-9]\d* kB/);
  const previous = old.get(pack.id);
  const data = bytes(pack.url);
  const changed = manifest().books;
  assert.deepEqual(changed['vulgata/genesis'], android.books['vulgata/genesis']);
  assert.notEqual(changed[pack.id].revision, android.books[pack.id].revision);
  assert.equal(changed[pack.id].url, pack.url);
  assert.equal(changed[pack.id].sha256, createHash('sha256').update(data).digest('hex'));
  await assert.rejects(savePackage(pack, data.subarray(1), previous, signal), /Pacote inválido/);
  const bad = { ...pack, files: { ...pack.files, [file]: 'incorreta' } };
  await assert.rejects(savePackage(bad, data, previous, signal), /Texto inválido/);
  await assert.rejects(savePackage(pack, data, previous, AbortSignal.abort()), { name: 'AbortError' });
  assert.equal((await inventory()).get(pack.id).revision, previous.revision);
  assert.equal((await (await updated(chapter)).json()).chapterData.texto, 'anterior');
  assert.equal((await (await updated(file)).json()).texto, 'anterior');
  await savePackage(pack, data, previous, signal);
  assert.equal(downloadState(next, await inventory()).state, 'complete');
  const result = await (await updated(chapter + '?compare=vulgata&v=1')).text();
  assert.ok(!result.includes('</script>'));
  assert.deepEqual(JSON.parse(result).chapterData, JSON.parse(files[file]));
  assert.equal(await (await updated(json)).text(), '{}');
  await removeTexts();
  assert.equal((await inventory()).size, 0);
  assert.equal(downloadState(next, await inventory()).state, 'new');
  assert.deepEqual(await readFiles([file, index, json]), [undefined, undefined, undefined]);
  assert.equal(await (await updated(chapter)).text(), 'dois');
});
