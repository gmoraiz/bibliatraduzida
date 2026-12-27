import { buildSync } from 'esbuild';
import { fileURLToPath } from 'node:url';
import { gzipSync } from 'node:zlib';
import { createHash } from 'node:crypto';
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join, sep } from 'node:path';

// Mesma assinatura usada pelo leitor para conferir uma página ou um JSON salvo.
function revision(bytes) {
  return createHash('sha256').update(bytes).digest('hex').slice(0, 24);
}

function buildPackages(output, read, revisions) {
  const directory = join(output, 'pacotes');
  mkdirSync(directory, { recursive: true });
  const packages = [];
  function pack(id, label, paths, chapters) {
    const files = Object.fromEntries(paths.map(path => [path, read(path).toString('utf8')]));
    const bytes = gzipSync(JSON.stringify(files));
    const hash = revision(bytes);
    const url = `/pacotes/${id.replace('/', '-')}.${hash}.bin`;
    writeFileSync(join(output, url), bytes);
    const storage = paths.reduce((sum, path) => sum + Buffer.byteLength(files[path]), 0);
    packages.push({ id, label, url, revision: hash, size: bytes.length, storage, chapters });
  }

  const catalog = '/edicoes/index.json';
  pack('catalogo', 'Catálogo', [catalog]);
  for (const edition of JSON.parse(read(catalog))) {
    for (const file of edition.livros) {
      const book = JSON.parse(read(file));
      const id = edition.id + '/' + book.id;
      const paths = ['/' + file, ...book.capitulos.map(n => `/edicoes/${id}/${n}.json`)];
      if (paths.some(path => !revisions[path])) throw new Error('Livro incompleto: ' + id);
      pack(id, edition.edicao + ' · ' + (book.tituloIndice || book.titulo), paths, book.capitulos);
    }
  }
  const body = JSON.stringify(packages);
  const url = `/pacotes/lista.${revision(body)}.json`;
  writeFileSync(join(output, url), body);
  return url;
}

export function buildPwa(output) {
  const read = path => readFileSync(join(output, path));
  const worker = buildSync({
    entryPoints: [fileURLToPath(new URL('../public/service-worker.js', import.meta.url))],
    bundle: true, write: false, format: 'iife',
  }).outputFiles[0].text;
  const shell = ['/', '/manifest.webmanifest', '/icons/icon-180.png', '/icons/icon-192.png', '/icons/icon-512.png'];
  const revisions = {};

  for (const file of readdirSync(output, { recursive: true }).sort()) {
    const path = '/' + file.split(sep).join('/');
    if (path.startsWith('/_astro/') && /\.(css|js)$/.test(path)) {
      shell.push(path);
    } else if (path.startsWith('/edicoes/') && path.endsWith('.json')) {
      revisions[path] = revision(read(file));
    } else if (['/leitura/index.html', '/liturgia/index.html', '/liturgia/indice.json'].includes(path)) {
      shell.push(path);
    } else if (path !== '/index.html' && path.endsWith('/index.html')) {
      revisions[path.slice(0, -'index.html'.length)] = revision(read(file));
    }
  }

  const packagesUrl = revisions['/edicoes/index.json'] && buildPackages(output, read, revisions);
  if (packagesUrl) shell.push(packagesUrl);

  // O índice só contém caminhos e assinaturas. O acervo continua sob demanda.
  const index = JSON.stringify(revisions);
  const indexUrl = `/pwa-revisoes.${revision(index)}.json`;
  writeFileSync(join(output, indexUrl), index);
  const assets = shell.map(path => [path, revision(read(path === '/' ? 'index.html' : path))]);
  const version = revision(JSON.stringify([worker, assets, indexUrl]));
  const build = { version, shell, indexUrl, packagesUrl };
  writeFileSync(join(output, 'service-worker.js'), `self.BIBLIA_BUILD = ${JSON.stringify(build)};\n${worker}`);
}
