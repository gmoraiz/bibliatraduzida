import test from 'node:test';
import assert from 'node:assert/strict';
import worker from '../infra/pdfs/worker.js';

const origin = 'https://bibliatraduzida.com';
const chapter = '/pdfs/figueiredo/genesis/1.pdf';
const appendix = '/pdfs/figueiredo-original/romanos/6-indice.pdf';
const manifest = '/pdfs/manifesto.json';
const bytes = new TextEncoder().encode('%PDF-1.4\nTeste\n%%EOF');
const modified = 'Sat, 12 Dec 2026 00:00:00 GMT';
const earlier = 'Fri, 11 Dec 2026 00:00:00 GMT';

// ASSETS entrega o arquivo em blocos, inclusive quando o cliente só quer
// uma parte. Este teste não depende da implantação nem de acesso à internet.
function site({ length = true, etag = true, inventory = true } = {}) {
  const requests = [];
  let cancelled = false;
  const env = { ASSETS: {
    async fetch(request) {
      const url = new URL(request.url ?? request);
      requests.push(url.pathname);
      if (url.pathname === manifest && inventory) {
        const info = { size: bytes.length, sha256: 'a'.repeat(64) };
        return Response.json({ schema: 1, files: { [chapter]: info, [appendix]: info } });
      }
      if (![chapter, appendix].includes(url.pathname)) return new Response(null, { status: 404 });
      const headers = new Headers({ 'Last-Modified': modified, 'Content-Type': 'application/octet-stream' });
      if (length) headers.set('Content-Length', String(bytes.length));
      if (etag) headers.set('ETag', '"documento"');
      let offset = 0;
      const body = new ReadableStream({
        pull(controller) {
          if (offset >= bytes.length) return controller.close();
          controller.enqueue(bytes.slice(offset, offset + 3));
          offset += 3;
        },
        cancel() { cancelled = true; },
      });
      return new Response(body, { headers });
    },
  } };
  return {
    requests, cancelled: () => cancelled,
    read(path = chapter, headers = {}, method = 'GET') {
      return worker.fetch(new Request(new URL(path, origin), { method, headers }), env);
    },
  };
}

test('preserva GET integral para o app e HEAD para o iframe, nas duas edições', async () => {
  const { read, requests } = site();
  for (const path of [chapter, appendix, '/pdfs/figueiredo-original/romanos/6-indice.pdf?revisao=1#page=3']) {
    for (const method of ['GET', 'HEAD']) {
      const response = await read(path, { 'Accept-Encoding': 'identity' }, method);
      assert.equal(response.status, 200);
      assert.equal(response.headers.get('Content-Type'), 'application/pdf');
      assert.equal(response.headers.get('Content-Disposition'), 'inline');
      assert.equal(response.headers.get('Content-Length'), String(bytes.length));
      assert.equal(response.headers.get('Accept-Ranges'), 'bytes');
      assert.equal(response.headers.get('X-Biblia-PDF'), 'cloudflare');
      assert.equal(response.headers.get('ETag'), '"documento"');
      if (method === 'HEAD') assert.equal(response.body, null);
      else assert.deepEqual(new Uint8Array(await response.arrayBuffer()), bytes);
    }
  }
  assert.equal(requests.length, 6);
  assert.ok(!requests.includes(manifest));
});

test('o manifesto é público, sem cache, e supre a ausência do tamanho em ASSETS', async () => {
  const { read, requests } = site({ length: false, etag: false });
  const index = await read(manifest);
  assert.equal(index.status, 200);
  assert.equal(index.headers.get('Cache-Control'), 'no-store');
  assert.match(index.headers.get('Content-Type'), /^application\/json/);
  assert.equal((await index.json()).files[chapter].size, bytes.length);
  const res = await read(chapter, { Range: 'bytes=0-4' });
  assert.deepEqual(requests, [manifest, chapter, manifest]);
  assert.equal(res.status, 206);
  assert.equal(res.headers.get('ETag'), '"' + 'a'.repeat(64) + '"');
  assert.equal(res.headers.get('Content-Range'), 'bytes 0-4/' + bytes.length);
  assert.equal(await res.text(), '%PDF-');
  const full = await read();
  assert.equal(full.headers.get('Content-Length'), String(bytes.length));
  assert.deepEqual(new Uint8Array(await full.arrayBuffer()), bytes);
});

test('faixas normais, abertas e de sufixo atravessam blocos sem modificar os bytes', async () => {
  for (const [Range, start, end] of [
    ['bytes=0-4', 0, 4], ['bytes=3-3', 3, 3], ['bytes=4-10', 4, 10],
    ['bytes=10-', 10, bytes.length - 1], ['bytes=-5', bytes.length - 5, bytes.length - 1],
    ['bytes=8-9999', 8, bytes.length - 1], ['bytes=-9999', 0, bytes.length - 1],
  ]) {
    const { read, cancelled } = site();
    const res = await read(chapter, { Range });
    assert.equal(res.status, 206);
    assert.equal(res.headers.get('Content-Range'), `bytes ${start}-${end}/${bytes.length}`);
    assert.equal(res.headers.get('Content-Length'), String(end - start + 1));
    assert.deepEqual(new Uint8Array(await res.arrayBuffer()), bytes.slice(start, end + 1));
    if (start === 0 && end === 4) assert.ok(cancelled());
  }
});

test('faixas impossíveis devolvem 416, multipartes e unidades não suportadas devolvem 200', async () => {
  const { read } = site();
  for (const Range of ['bytes=999-', 'bytes=-0', 'bytes=9-5', 'bytes=' + bytes.length + '-']) {
    const res = await read(chapter, { Range });
    assert.equal(res.status, 416);
    assert.equal(res.headers.get('Content-Range'), 'bytes */' + bytes.length);
    assert.equal(res.body, null);
  }
  for (const Range of ['bytes=0-1,5-8', 'items=1-2', 'bytes=-']) {
    const res = await read(chapter, { Range });
    assert.equal(res.status, 200);
    assert.deepEqual(new Uint8Array(await res.arrayBuffer()), bytes);
  }
  assert.equal((await read(chapter, { Range: 'bytes=0-4' }, 'HEAD')).status, 200);
});

test('respeita validadores do documento, inclusive a precedência do ETag sobre as datas', async () => {
  const { read } = site();
  for (const headers of [
    { 'If-None-Match': '*' }, { 'If-None-Match': '"antigo", W/"documento"', Range: 'bytes=0-4' },
    { 'If-Modified-Since': modified },
  ]) {
    const res = await read(chapter, headers);
    assert.equal(res.status, 304);
    assert.equal(res.headers.get('ETag'), '"documento"');
    assert.equal(res.body, null);
  }
  for (const headers of [{ 'If-Unmodified-Since': earlier }, { 'If-Match': 'W/"documento"' }]) {
    assert.equal((await read(chapter, headers)).status, 412);
  }
  assert.equal((await read(chapter, { 'If-None-Match': '"antigo"', 'If-Modified-Since': modified })).status, 200);
  assert.equal((await read(chapter, { 'If-Match': '"documento"', 'If-Unmodified-Since': earlier })).status, 200);
  for (const value of ['"documento"', modified, 'W/"documento"', '"antigo"', earlier]) {
    const res = await read(chapter, { 'If-Range': value, Range: 'bytes=0-4' });
    assert.equal(res.status, ['"documento"', modified].includes(value) ? 206 : 200);
  }
});

test('uma ausência, erro de origem ou método inválido nunca vira um PDF 200', async () => {
  const { read } = site({ length: false, inventory: false });
  assert.equal((await read(manifest)).status, 404);
  assert.equal((await read('/pdfs/figueiredo/genesis/999.pdf')).status, 404);
  assert.equal((await read(chapter)).status, 502);
  const result = await read(chapter, {}, 'POST');
  assert.equal(result.status, 405);
  assert.equal(result.headers.get('Allow'), 'GET, HEAD');
  assert.equal((await read(manifest, {}, 'PUT')).status, 405);
  const request = new Request(origin + chapter);
  const html = await worker.fetch(request, { ASSETS: { fetch: () => new Response('erro', { headers: { 'Content-Type': 'text/html' } }) } });
  assert.equal(html.status, 404);
  assert.equal((await worker.fetch(request, { ASSETS: { fetch: () => { throw new Error(); } } })).status, 502);
});

test('Worker isolado não atende nem encaminha JSONs, fotos ou caminhos antigos', async t => {
  const proxy = t.mock.method(globalThis, 'fetch', async req => new Response(req.url));
  const { read, requests } = site();
  for (const path of ['/pdfs/figueiredo/genesis/1.json', '/edicoes/figueiredo/genesis/1.pdf',
    '/edicoes/figueiredo/genesis/1.json', '/edicoes/figueiredo-original/romanos/6-versiculo-1.png']) {
    assert.equal((await read(path)).status, 404);
  }
  assert.equal((await read('http://localhost:8787/edicoes/figueiredo/genesis/1.json')).status, 404);
  assert.equal(proxy.mock.callCount(), 0);
  assert.deepEqual(requests, []);
});
