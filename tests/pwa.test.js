import test from 'node:test';
import assert from 'node:assert/strict';
import { webcrypto } from 'node:crypto';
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
  async function publish(version, fetch) {
    output = join(root, version);
    for (const [path, body] of Object.entries({
      '/index.html': version, '/manifest.webmanifest': '{}',
      '/icons/icon-180.png': '', '/icons/icon-192.png': '', '/icons/icon-512.png': '',
      ['/_astro/' + version + '.css']: version,
      [chapter + 'index.html']: version, [json]: '{}',
      '/edicoes/test.pdf': '', '/edicoes/test.png': '',
    })) {
      const target = join(output, path);
      mkdirSync(dirname(target), { recursive: true });
      writeFileSync(target, body);
    }
    buildPwa(output);
    const events = {};
    const self = {
      location: new URL(origin), clients: { claim() {} }, skipWaiting() {},
      addEventListener(type, fn) { events[type] = fn; },
    };
    runInNewContext(readFileSync(join(output, 'service-worker.js'), 'utf8'), {
      self, caches, URL, Response, crypto: webcrypto, fetch, console,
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
  return { caches, publish };
}

test('atualização preserva leituras, versões de CSS ainda usadas e downloads pessoais', async t => {
  const { caches, publish } = site(t);
  const initial = await publish('a', path => new Response(path === json ? '{}' : 'a'));
  await initial(chapter + '?v=2');
  await initial(json);
  caches.open('biblia-traduzida-downloads').put('/livro', new Response('salvo'));
  caches.open('outro-app');
  const requests = [];
  let serverText;
  const updated = await publish('b', path => {
    requests.push(path);
    if (!serverText) throw new Error('offline');
    return new Response(serverText);
  });
  assert.equal(caches.keys().filter(k => k.startsWith('biblia-traduzida-app-')).length, 1);
  assert.ok(caches.keys().includes('outro-app'));
  assert.ok(caches.open('biblia-traduzida-downloads').match('/livro'));
  assert.equal(await (await updated('/')).text(), 'b');
  assert.equal(await (await updated('/_astro/a.css')).text(), 'a');
  assert.equal(await (await updated(json)).text(), '{}');
  assert.deepEqual(requests, []);
  assert.equal(await (await updated(chapter + '?compare=vulgata')).text(), 'a');
  serverText = 'publicação incompleta';
  assert.equal(await (await updated(chapter + 'index.html')).text(), 'a');
  serverText = 'b';
  assert.equal(await (await updated(chapter)).text(), 'b');
  assert.equal(await (await updated(chapter + '?v=5')).text(), 'b');
  assert.deepEqual(requests, [chapter, chapter, chapter]);
});

test('migra o cache antigo e deixa fac-símiles e fotos fora do acervo offline', async t => {
  const { caches, publish } = site(t);
  const old = caches.open('biblia-traduzida-ab4f7c0');
  old.put(chapter + '?v=1', new Response('anterior'));
  old.put('/edicoes/test.pdf', new Response('pdf'));
  const read = await publish('nova', (request, options) => {
    if (typeof request === 'string') return new Response('', { status: 503 });
    assert.equal(options.cache, 'no-store');
    return new Response('online');
  });
  assert.equal(await (await read(chapter)).text(), 'anterior');
  assert.ok(!caches.keys().includes('biblia-traduzida-ab4f7c0'));
  for (const path of ['/edicoes/test.pdf', '/edicoes/test.png']) {
    assert.equal(await (await read(path)).text(), 'online');
    assert.ok(!caches.open('biblia-traduzida-leituras').match(path));
  }
});
