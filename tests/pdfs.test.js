import test from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { copyEditions, inventoryPath, pdfInventory, stagePdfs, verifyCloud } from '../scripts/pdfs.mjs';
import { pdfLinks, getChapterAssets } from '../src/utils/chapter.js';
import { renderChapterHtml, renderFootnote } from '../src/utils/render.js';
import worker from '../infra/pdfs/worker.js';

const chapter = '/pdfs/figueiredo/genesis/1.pdf';
const original = '/pdfs/figueiredo-original/genesis/1.pdf';
const intro = '/pdfs/figueiredo/isaias/introducao.pdf';
const extra = '/pdfs/figueiredo-original/romanos/6-indice.pdf';
const json = '/edicoes/figueiredo/genesis/1.json';
const png = '/edicoes/figueiredo-original/romanos/6-nota-f.png';
const review = '/edicoes/figueiredo/genesis/1.md';
const documents = [chapter, original, intro, extra];

const source = path => path.replace('/pdfs/', '/edicoes/');

function put(root, path, bytes) {
  const file = join(root, path);
  mkdirSync(dirname(file), { recursive: true });
  writeFileSync(file, bytes);
}

function fixture(t) {
  const root = mkdtempSync(join(tmpdir(), 'biblia-pdfs-'));
  t.after(() => rmSync(root, { recursive: true, force: true }));
  for (const path of documents) put(root, source(path), '%PDF-1.7\n' + path + '\n%%EOF');
  put(root, json, '{"num":1}');
  put(root, png, 'foto');
  put(root, review, 'revisão interna');
  put(root, 'material/volume.pdf', '%PDF-1.4\nVolume de trabalho\n%%EOF');
  return { root, assets: join(root, '.pdfs', 'worker'), output: join(root, 'dist') };
}

// A verificação usa o mesmo Worker da publicação. A origem de ASSETS é só
// a pasta temporária, sem acesso ao site ou a uma conta da Cloudflare.
function cloud(assets, alter = (_req, res) => res) {
  const env = { ASSETS: {
    fetch(input) {
      const file = join(assets, new URL(input.url ?? input).pathname);
      if (!existsSync(file)) return new Response(null, { status: 404 });
      const data = readFileSync(file);
      return new Response(data, { headers: { 'Content-Length': String(data.length) } });
    },
  } };
  return async (url, init) => {
    const request = new Request(url, init);
    assert.equal(request.redirect, 'error');
    return alter(request, await worker.fetch(request, env));
  };
}

test('prepara somente os PDFs publicados e o inventário, preservando caminhos e bytes', t => {
  const { root, assets } = fixture(t);
  const inventory = stagePdfs(root);
  const files = {};
  for (const path of documents) {
    const bytes = readFileSync(join(root, source(path)));
    files[path] = { size: bytes.length, sha256: createHash('sha256').update(bytes).digest('hex') };
    assert.deepEqual(readFileSync(join(assets, path)), bytes);
  }
  assert.deepEqual(inventory, { schema: 1, files });
  assert.deepEqual(JSON.parse(readFileSync(join(assets, inventoryPath))), inventory);
  for (const path of [json, png, review, 'material/volume.pdf']) assert.ok(!existsSync(join(assets, path)));
  put(root, source(extra), '%PDF-1.7\nNova revisão\n%%EOF');
  assert.notEqual(stagePdfs(root).files[extra].sha256, inventory.files[extra].sha256);
});

test('interrompe a preparação se houver arquivo alheio ou PDF antigo na pasta de envio', t => {
  for (const path of ['documento.txt', '/pdfs/figueiredo/genesis/999.pdf']) {
    const { root, assets } = fixture(t);
    put(assets, path, 'preservar');
    assert.throws(() => stagePdfs(root), /fora do inventário/);
    assert.equal(readFileSync(join(assets, path), 'utf8'), 'preservar');
    assert.ok(!existsSync(join(assets, inventoryPath)));
  }
});

test('rejeita PDFs com caminho inválido e HTML disfarçado de PDF na origem', t => {
  const { root } = fixture(t);
  put(root, source(chapter), '<html>erro</html>');
  assert.throws(() => pdfInventory(root), /sem assinatura/);
  put(root, source(chapter), '%PDF-1.7\n%%EOF');
  put(root, '/edicoes/vulgata/genesis/1.pdf', '%PDF-1.7\n%%EOF');
  assert.throws(() => stagePdfs(root), /Caminho de PDF inesperado/);
});

test('local dispensa a rede e auto mantém os PDFs quando o manifesto ainda retorna 404', async t => {
  for (const mode of ['local', 'auto']) {
    const { root, output } = fixture(t);
    const requests = [];
    await copyEditions(root, output, mode, async url => {
      requests.push(url.pathname);
      return new Response(null, { status: 404 });
    });
    assert.deepEqual(requests, mode === 'local' ? [] : [inventoryPath]);
    for (const path of [...documents, json, png]) {
      assert.deepEqual(readFileSync(join(output, path)), readFileSync(join(root, source(path))));
    }
    assert.ok(!existsSync(join(output, review)));
    assert.ok(!existsSync(join(output, source(chapter))));
    assert.ok(!existsSync(join(output, '/pdfs/figueiredo/genesis/1.json')));
  }
});

test('auto e nuvem retiram só os PDFs e as revisões do Pages depois de validar a publicação', async t => {
  for (const mode of ['auto', 'nuvem']) {
    const { root, output, assets } = fixture(t);
    stagePdfs(root);
    const calls = [];
    await copyEditions(root, output, mode, cloud(assets, (request, response) => {
      calls.push([new URL(request.url).pathname, request.method, request.headers.get('Range')]);
      return response;
    }));
    assert.deepEqual(calls, [
      [inventoryPath, 'GET', null],
      ...[chapter, original, intro].flatMap(path => [[path, 'HEAD', null], [path, 'GET', 'bytes=0-4'], [path, 'GET', null]]),
    ]);
    for (const path of [...documents, review]) {
      assert.ok(!existsSync(join(output, path)));
      assert.ok(existsSync(join(root, source(path))));
    }
    for (const path of [json, png]) assert.deepEqual(readFileSync(join(output, path)), readFileSync(join(root, source(path))));
  }
});

test('nuvem exige o manifesto e auto rejeita erro, redirecionamento ou origem sem identificação', async t => {
  const { root, output } = fixture(t);
  await assert.rejects(copyEditions(root, output, 'nuvem', async () => new Response(null, { status: 404 })), /HTTP 404/);
  for (const response of [
    new Response(null, { status: 503 }), Response.redirect('https://example.org/', 301), Response.json(pdfInventory(root)),
  ]) {
    await assert.rejects(copyEditions(root, output, 'auto', async (_url, init) => {
      assert.equal(init.redirect, 'error');
      return response;
    }), /Resposta inesperada/);
  }
  assert.ok(!existsSync(output));
});

test('uma revisão diferente fora da amostra bloqueia a retirada de todos os PDFs', async t => {
  const { root, output, assets } = fixture(t);
  stagePdfs(root);
  put(root, source(extra), '%PDF-1.7\nNova revisão\n%%EOF');
  await assert.rejects(copyEditions(root, output, 'auto', cloud(assets)), /Inventário publicado divergente.*6-indice.pdf/);
  assert.ok(!existsSync(output));
});

test('um manifesto correto não compensa cabeçalhos, faixa ou corpo divergentes', async t => {
  const { root, assets } = fixture(t);
  stagePdfs(root);
  for (const [step, failure] of [
    ['HEAD', /Cabeçalhos de PDF incorretos/], ['Range', /Range inválido/], ['GET', /PDF divergente/],
  ]) {
    const request = cloud(assets, (req, res) => {
      if (new URL(req.url).pathname !== original) return res;
      const current = req.headers.has('Range') ? 'Range' : req.method;
      if (step !== current) return res;
      if (step === 'HEAD') res.headers.delete('Content-Length');
      if (step === 'Range') res.headers.set('Content-Range', 'bytes 0-4/1');
      if (step === 'GET') return new Response('%PDF-alterado', { headers: res.headers });
      return res;
    });
    await assert.rejects(verifyCloud(root, { request }), failure);
  }
});

test('as duas edições usam /pdfs/ e preservam referências de página, imagens e URLs externas', () => {
  for (const id of ['figueiredo', 'figueiredo-original']) {
    const links = getChapterAssets('/edicoes/' + id + '/genesis', 1);
    assert.deepEqual(links, { hasPdf: true, pdfUrl: chapter, pdfOldUrl: original });
  }
  assert.equal(getChapterAssets('/edicoes/vulgata/genesis', 1).hasPdf, false);
  const sample = { intro: '<a href="' + source(intro) + '">PDF</a>', pdf: source(extra) + '#page=6',
    foto: png, text: json, external: 'https://example.org' + source(chapter) };
  const mapped = pdfLinks(JSON.stringify(sample));
  assert.deepEqual(JSON.parse(mapped), { ...sample, intro: '<a href="' + intro + '">PDF</a>', pdf: extra + '#page=6' });
  assert.equal(pdfLinks(mapped), mapped);
  const note = renderFootnote({ rotulo: '1', texto: sample.intro }, '1', 'popup');
  assert.ok(note.includes('href="' + intro + '"'));
  const appendix = renderChapterHtml({ versiculos: [{ tipo: 'bio', titulo: 'Notas', texto: sample.intro }] });
  assert.ok(appendix.includes('href="' + intro + '"'));
});

test('o Worker só é invocado na rota de documentos e lê a pasta preparada', () => {
  const conf = JSON.parse(readFileSync(new URL('../infra/pdfs/wrangler.jsonc', import.meta.url)));
  assert.deepEqual(conf.routes.map(r => r.pattern), ['https://bibliatraduzida.com/pdfs/*']);
  assert.equal(conf.assets.directory, '../../.pdfs/worker');
});
