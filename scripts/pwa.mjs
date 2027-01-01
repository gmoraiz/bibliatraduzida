import { pdfLinks } from '../src/utils/chapter.js';
import { buildSync } from 'esbuild';
import { fileURLToPath } from 'node:url';
import { gzipSync } from 'node:zlib';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { join, sep } from 'node:path';

// Mesma assinatura usada pelo leitor para conferir uma página ou um JSON salvo.
function revision(bytes) {
  return createHash('sha256').update(bytes).digest('hex').slice(0, 24);
}

export function buildPackages(output, read, revisions, publication, mediaRoot = output) {
  const directory = join(output, 'pacotes');
  mkdirSync(directory, { recursive: true });
  const packages = [];
  const books = {};
  const navigation = [];
  const labels = Object.fromEntries(Array.from(
    readFileSync(new URL('../src/data/catalog.js', import.meta.url), 'utf8')
      .matchAll(/\bid:\s*'([^']+)',\s*tituloIndice:\s*'([^']+)'/g), m => [m[1], m[2]]));
  function pack(id, label, paths, chapters) {
    const files = Object.fromEntries(paths.map(path => [path, read(path).toString('utf8')]));
    const bytes = gzipSync(JSON.stringify(files));
    const hash = revision(bytes);
    const url = `/pacotes/${id.replace('/', '-')}.${hash}.bin`;
    writeFileSync(join(output, url), bytes);
    const storage = paths.reduce((sum, path) => sum + Buffer.byteLength(files[path]), 0);
    packages.push({ id, label, url, revision: hash, size: bytes.length, storage, chapters });
    if (chapters) {
      // Mesma ordem e normalização do APK, independentemente do gzip e do checkout.
      const digest = createHash('sha256');
      for (const text of Object.values(files)) digest.update(text.replaceAll('\r\n', '\n')).update('\0');
      books[id] = { url, size: bytes.length, storage, revision: digest.digest('hex'),
        sha256: createHash('sha256').update(bytes).digest('hex') };
    }
  }

  const catalog = '/edicoes/index.json';
  pack('catalogo', 'Catálogo', [catalog]);
  for (const edition of JSON.parse(read(catalog))) {
    const livros = [];
    navigation.push({ id: edition.id, edicao: edition.edicao, idioma: edition.idioma, livros });
    for (const file of edition.livros) {
      const book = JSON.parse(read(file));
      const id = edition.id + '/' + book.id;
      const intro = book.introducao || '';
      const shared = intro.match(/href="(\/edicoes\/[^"]+\/introducao\.pdf)"/)?.[1];
      const pdf = shared || '/edicoes/' + id + '/introducao.pdf';
      const { introducao, ...metadata } = book;
      livros.push({ ...metadata, nomeIndice: labels[book.id], temIntroducao: !!intro.trim(),
        pdfIntroducao: (!shared || intro.length > 4000) && existsSync(join(mediaRoot, pdf)) ? pdfLinks(pdf) : '' });
      const paths = ['/' + file, ...book.capitulos.map(n => `/edicoes/${id}/${n}.json`)];
      if (paths.some(path => !revisions[path])) throw new Error('Livro incompleto: ' + id);
      pack(id, edition.edicao + ' · ' + (book.tituloIndice || book.titulo), paths, book.capitulos);
    }
  }
  const body = JSON.stringify(packages);
  const url = `/pacotes/lista.${revision(body)}.json`;
  writeFileSync(join(output, url), body);
  const release = publication ?? Number(execFileSync('git', ['show', '-s', '--format=%ct', 'HEAD'],
    { cwd: fileURLToPath(new URL('..', import.meta.url)), encoding: 'utf8' }));
  writeFileSync(join(output, 'textos.json'), JSON.stringify({
    schema: 1, minApp: 9, revision: release, navigation, books,
  }));
  return url;
}

export function buildPwa(output, mediaRoot = output) {
  const read = path => readFileSync(join(output, path));
  const worker = buildSync({
    entryPoints: [fileURLToPath(new URL('../public/service-worker.js', import.meta.url))],
    bundle: true, write: false, format: 'iife',
  }).outputFiles[0].text;
  const shell = ['/', '/manifest.webmanifest'];
  const revisions = {};

  for (const file of readdirSync(output, { recursive: true }).sort()) {
    const path = '/' + file.split(sep).join('/');
    // Os retratos são carregados pela arcada no desktop, fora da instalação.
    if (path.startsWith('/_astro/evangelistas.')) continue;
    if (/^\/icons\/[^/]+\.(png|svg)$/.test(path) || (path.startsWith('/_astro/') && /\.(css|js|woff2)$/.test(path))) {
      // A fonte completa, em TTF, só serve a outros alfabetos e é guardada no primeiro uso.
      shell.push(path);
    } else if (path.startsWith('/edicoes/') && path.endsWith('.json')) {
      revisions[path] = revision(read(file));
    } else if (['/leitura/index.html', '/liturgia/index.html', '/liturgia/indice.json'].includes(path)) {
      shell.push(path);
    } else if (path !== '/index.html' && path.endsWith('/index.html')) {
      revisions[path.slice(0, -'index.html'.length)] = revision(read(file));
    }
  }

  // A presença do fac-símile no catálogo Android independe de onde o PDF é servido.
  const packagesUrl = revisions['/edicoes/index.json'] && buildPackages(output, read, revisions, undefined, mediaRoot);
  if (packagesUrl) shell.push(packagesUrl);

  // A primeira leitura acompanha a instalação. A rota do capítulo permanece
  // no índice, para continuar respeitando as revisões e os livros baixados.
  const firstChapter = '/figueiredo/genesis/1/';
  if (revisions[firstChapter]) shell.push(firstChapter + 'index.html');

  // O índice só contém caminhos e assinaturas. O acervo continua sob demanda.
  const index = JSON.stringify(revisions);
  const indexUrl = `/pwa-revisoes.${revision(index)}.json`;
  writeFileSync(join(output, indexUrl), index);
  const assets = shell.map(path => [path, revision(read(path === '/' ? 'index.html' : path))]);
  const version = revision(JSON.stringify([worker, assets, indexUrl]));
  const pages = Object.fromEntries(assets.filter(([path]) =>
    path === '/' || path.endsWith('/index.html') || path === '/liturgia/indice.json'));
  const build = { version, pages, shell, indexUrl, packagesUrl, firstChapter };
  writeFileSync(join(output, 'pwa-versao.json'), JSON.stringify({ version }));
  writeFileSync(join(output, 'service-worker.js'), `self.BIBLIA_BUILD = ${JSON.stringify(build)};\n${worker}`);
}
