import { createHash } from 'node:crypto';
import { copyFileSync, cpSync, mkdirSync, readFileSync, readdirSync, statSync, writeFileSync } from 'node:fs';
import { dirname, join, relative, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';
import { isDeepStrictEqual } from 'node:util';

const site = 'https://bibliatraduzida.com';
export const inventoryPath = '/pdfs/manifesto.json';
export const keyPattern = /^\/pdfs\/figueiredo(?:-original)?\/[a-z0-9-]+\/[a-z0-9-]+\.pdf$/;
const sha256 = data => createHash('sha256').update(data).digest('hex');
const mb = bytes => (bytes / 1e6).toFixed(2) + ' MB';

function filePaths(folder) {
  return readdirSync(folder, { recursive: true, withFileTypes: true })
    .filter(entry => !entry.isDirectory())
    .map(entry => {
      if (!entry.isFile()) throw new Error('Entrada inesperada em ' + folder + ': ' + entry.name);
      return relative(folder, join(entry.parentPath, entry.name)).split(sep).join('/');
    }).sort();
}

// Mesmo caminho do leitor, do Android e dos links externos. O fragmento #page
// fica no navegador. O diretório material/ nunca é uma fonte de publicação.
export function pdfInventory(root, folder = 'edicoes') {
  const files = {};
  for (const path of filePaths(join(root, folder))) {
    if (!path.toLowerCase().endsWith('.pdf')) continue;
    const key = '/pdfs/' + path;
    if (!keyPattern.test(key)) throw new Error('Caminho de PDF inesperado: ' + key);
    const data = readFileSync(join(root, folder, path));
    if (!data.subarray(0, 5).equals(Buffer.from('%PDF-'))) throw new Error('PDF sem assinatura: ' + key);
    files[key] = { size: data.length, sha256: sha256(data) };
  }
  if (!Object.keys(files).length) throw new Error('Acervo de PDFs vazio');
  return { schema: 1, files };
}

export function stagePdfs(root) {
  const dest = join(root, '.pdfs', 'worker');
  const inventory = pdfInventory(root);
  const entries = Object.entries(inventory.files);
  if (entries.length + 1 > 20000) throw new Error('Mais de 20.000 arquivos para o Workers Free.');
  const largest = entries.reduce((a, b) => a[1].size >= b[1].size ? a : b);
  if (largest[1].size > 25 * 1024 * 1024) throw new Error('PDF maior que 25 MiB: ' + largest[0]);
  mkdirSync(dest, { recursive: true });
  // Impedir que um arquivo alheio ou um PDF antigo entre no envio seguinte.
  for (const path of filePaths(dest)) {
    if ('/' + path !== inventoryPath && !inventory.files['/' + path]) {
      throw new Error('Arquivo fora do inventário em ' + dest + ': ' + path + '. Confira a pasta antes de publicar.');
    }
  }
  for (const [path] of entries) {
    const target = join(dest, path);
    mkdirSync(dirname(target), { recursive: true });
    copyFileSync(join(root, 'edicoes', path.slice('/pdfs/'.length)), target);
  }
  if (!isDeepStrictEqual(pdfInventory(dest, 'pdfs'), inventory)) throw new Error('Os PDFs preparados divergem da fonte');
  writeFileSync(join(dest, inventoryPath), JSON.stringify(inventory) + '\n');
  console.log('✓', entries.length, 'PDFs conferidos em', dest,
    '· total', mb(entries.reduce((sum, [, f]) => sum + f.size, 0)), '· maior', mb(largest[1].size), largest[0]);
  return inventory;
}

function cloudResponse(response, status, path) {
  if (response.status !== status || response.headers.get('x-biblia-pdf') !== 'cloudflare') {
    throw new Error('Resposta inesperada em ' + path + ' (HTTP ' + response.status + '). Confira a rota do Worker.');
  }
}

// Uma publicação do Worker inclui o manifesto e os documentos na mesma versão.
// Só retirar os PDFs do Pages depois de comparar TODO o inventário e testar o
// contrato HTTP em arquivos reais, sem aceitar redirect nem uma página HTML.
export async function verifyCloud(root, { mode = 'nuvem', request = fetch, origin = site } = {}) {
  const get = (path, init = {}) => request(new URL(path, origin), {
    redirect: 'error', signal: AbortSignal.timeout(30000), ...init,
  });
  const marker = await get(inventoryPath);
  if (mode === 'auto' && marker.status === 404) {
    await marker.body?.cancel();
    console.log('Worker ainda não publicado. Os PDFs continuam no GitHub Pages.');
    return false;
  }
  cloudResponse(marker, 200, inventoryPath);
  const remote = await marker.json();
  const local = pdfInventory(root);
  if (!isDeepStrictEqual(remote, local)) {
    const paths = new Set([...Object.keys(local.files), ...Object.keys(remote?.files || {})]);
    const different = [...paths].filter(key => !isDeepStrictEqual(local.files[key], remote?.files?.[key]));
    throw new Error('Inventário publicado divergente. Execute npm run pdfs:publicar. ' + different.slice(0, 5).join(', '));
  }

  const sample = ['/pdfs/figueiredo/genesis/1.pdf', '/pdfs/figueiredo-original/genesis/1.pdf',
    '/pdfs/figueiredo/isaias/introducao.pdf'];
  for (const path of sample) {
    const expected = local.files[path];
    const head = await get(path, { method: 'HEAD' });
    cloudResponse(head, 200, path);
    if (Number(head.headers.get('content-length')) !== expected.size ||
        !head.headers.get('content-type')?.startsWith('application/pdf') ||
        head.headers.get('accept-ranges') !== 'bytes' || head.headers.get('content-disposition') !== 'inline') {
      throw new Error('Cabeçalhos de PDF incorretos em ' + path);
    }
    const partial = await get(path, { headers: { Range: 'bytes=0-4' } });
    cloudResponse(partial, 206, path);
    if (partial.headers.get('content-range') !== 'bytes 0-4/' + expected.size || await partial.text() !== '%PDF-') {
      throw new Error('Range inválido em ' + path);
    }
    const full = await get(path, { headers: { 'Accept-Encoding': 'identity' } });
    cloudResponse(full, 200, path);
    if (sha256(Buffer.from(await full.arrayBuffer())) !== expected.sha256) throw new Error('PDF divergente: ' + path);
  }
  console.log('✓', Object.keys(local.files).length, 'assinaturas no manifesto. GET, HEAD e Range conferidos em', sample.length, 'PDFs.');
  return true;
}

export async function copyEditions(root, output, mode, request = fetch) {
  if (!['local', 'auto', 'nuvem'].includes(mode)) throw new Error('BIBLIA_PDFS inválido: ' + mode);
  const external = mode !== 'local' && await verifyCloud(root, { mode, request });
  cpSync(join(root, 'edicoes'), join(output, 'edicoes'), {
    recursive: true,
    filter: path => !/\.(md|pdf)$/i.test(path),
  });
  if (!external) cpSync(join(root, 'edicoes'), join(output, 'pdfs'), {
    recursive: true,
    filter: path => statSync(path).isDirectory() || /\.pdf$/i.test(path),
  });
  console.log('✓ Edições copiadas. PDFs em', external ? 'Cloudflare' : 'GitHub Pages');
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  switch (process.argv[2]) {
    case 'preparar': stagePdfs(process.cwd()); break;
    case 'verificar': await verifyCloud(process.cwd()); break;
    default: throw new Error('Indique preparar ou verificar');
  }
}
