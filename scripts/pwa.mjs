import { createHash } from 'node:crypto';
import { readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join, sep } from 'node:path';

// Mesma assinatura usada pelo leitor para conferir uma página ou um JSON salvo.
function revision(bytes) {
  return createHash('sha256').update(bytes).digest('hex').slice(0, 24);
}

export function buildPwa(output) {
  const read = path => readFileSync(join(output, path));
  const worker = readFileSync(new URL('../public/service-worker.js', import.meta.url), 'utf8');
  const shell = ['/', '/manifest.webmanifest', '/icons/icon-180.png', '/icons/icon-192.png', '/icons/icon-512.png'];
  const revisions = {};

  for (const file of readdirSync(output, { recursive: true }).sort()) {
    const path = '/' + file.split(sep).join('/');
    if (path.startsWith('/_astro/') && /\.(css|js)$/.test(path)) {
      shell.push(path);
    } else if (path.startsWith('/edicoes/') && path.endsWith('.json')) {
      revisions[path] = revision(read(file));
    } else if (path !== '/index.html' && path.endsWith('/index.html')) {
      revisions[path.slice(0, -'index.html'.length)] = revision(read(file));
    }
  }

  // O índice só contém caminhos e assinaturas. O acervo continua sob demanda.
  const index = JSON.stringify(revisions);
  const indexUrl = `/pwa-revisoes.${revision(index)}.json`;
  writeFileSync(join(output, indexUrl), index);
  const assets = shell.map(path => [path, revision(read(path === '/' ? 'index.html' : path))]);
  const version = revision(JSON.stringify([worker, assets, indexUrl]));
  const build = { version, shell, indexUrl };
  writeFileSync(join(output, 'service-worker.js'), `self.BIBLIA_BUILD = ${JSON.stringify(build)};\n${worker}`);
}
