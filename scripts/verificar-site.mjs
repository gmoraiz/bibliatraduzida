import { readdirSync, readFileSync, statSync } from 'node:fs';
import { extname, join, relative, sep } from 'node:path';
import { strict as assert } from 'node:assert';

const dist = process.argv[2] || 'dist';
const read = path => readFileSync(join(dist, path), 'utf8');
const site = 'https://' + read('CNAME').trim();
const files = new Set();
const sizes = new Map();
let total = 0;
for (const entry of readdirSync(dist, { recursive: true, withFileTypes: true })) {
  if (!entry.isFile()) continue;
  const file = join(entry.parentPath, entry.name);
  const bytes = statSync(file).size;
  const ext = extname(file).toLowerCase() || '(sem extensão)';
  files.add('/' + relative(dist, file).split(sep).join('/'));
  sizes.set(ext, (sizes.get(ext) || 0) + bytes);
  total += bytes;
}
for (const [ext, bytes] of [...sizes].sort((a, b) => b[1] - a[1])) console.log(ext, bytes, 'bytes');
console.log('Total em', dist, files.size, 'arquivos,', total, 'bytes');
if (total > 900_000_000) console.warn('::warning::O site descompactado excede 900 MB. Confira a margem no GitHub Pages.');

const originals = new Set(readdirSync('edicoes', { recursive: true })
  .filter(file => file.endsWith('.pdf')).map(file => '/pdfs/' + file.split(sep).join('/')));
const bundled = [...files].filter(file => file.endsWith('.pdf') && file.startsWith('/pdfs/'));
assert(!bundled.length || (bundled.length === originals.size && bundled.every(path => originals.has(path))),
  'Publicação parcial dos PDFs. Confira o diretório de saída.');
assert(![...files].some(file => /^\/edicoes\/.*\.md$/i.test(file)), 'Revisão editorial incluída no site');
assert(![...files].some(file => /^\/edicoes\/.*\.pdf$/i.test(file)), 'PDF na pasta de textos');
const referenced = new Set();
function checkPdfs(html, page) {
  assert(!/\/edicoes\/[\w/-]+\.pdf\b/.test(html), page + ' aponta para PDF legado');
  for (const [path] of html.matchAll(/\/pdfs\/[\w/-]+\.pdf\b/g)) {
    assert(originals.has(path), page + ' aponta para um PDF ausente: ' + path);
    referenced.add(path);
  }
}
checkPdfs(read('textos.json'), 'Catálogo Android');

// O sitemap, os arquivos HTML e o catálogo são três fontes independentes.
function locations(file) {
  const xml = read(file);
  const dates = [...xml.matchAll(/<lastmod>([^<]+)<\/lastmod>/g)];
  for (const [, date] of dates) assert(Date.parse(date) <= Date.now(), 'Data inválida ou futura no sitemap: ' + date);
  if (dates.length) console.log(file, dates.length, 'datas de atualização');
  const urls = [...xml.matchAll(/<loc>([^<]+)<\/loc>/g)].map(m => m[1]);
  assert(urls.length, file + ' sem URLs');
  return urls.map(url => {
    const { pathname } = new URL(url);
    assert.equal(url, site + pathname, file + ' contém URL fora do domínio ou com parâmetros');
    return pathname;
  });
}
assert(read('robots.txt').includes(site + '/sitemap-index.xml'), 'Sitemap ausente no robots.txt');
const paths = locations('sitemap-index.xml').flatMap(locations);
const sitemap = new Set(paths);
assert.equal(sitemap.size, paths.length, 'URL duplicada no sitemap');
assert(!sitemap.has('/leitura/'), 'A leitura offline está no sitemap');
for (const path of ['/', '/liturgia/', ...sitemap]) {
  assert(sitemap.has(path) && path.endsWith('/') && files.has(path + 'index.html'), 'Rota ou HTML ausente: ' + path);
}
for (const file of files) {
  if (!file.endsWith('/index.html') || file === '/leitura/index.html') continue;
  assert(sitemap.has(file.slice(0, -'index.html'.length)), 'HTML fora do sitemap: ' + file);
}

const editions = JSON.parse(read('edicoes/index.json'));
for (const lang of ['pt-BR', 'pt', 'la', 'en']) {
  assert(editions.some(e => e.idioma === lang), 'Edição ausente no catálogo: ' + lang);
}
const chapters = new Map();
for (const { id, idioma, livros } of editions) {
  assert(sitemap.has('/' + id + '/'), 'Edição ausente no sitemap: ' + id);
  for (const file of livros) {
    const book = JSON.parse(read(file));
    const base = '/' + id + '/' + book.id + '/';
    assert(sitemap.has(base), 'Livro ausente no sitemap: ' + base);
    for (const n of book.capitulos) {
      const path = base + n + '/';
      assert(sitemap.has(path), 'Capítulo ausente no sitemap: ' + path);
      chapters.set(path, { idioma, base, n, suffix: '/' + book.id + '/' + n + '/' });
    }
  }
}

// O Astro emite atributos entre aspas duplas. Ignorar o JSON embutido ao
// conferir o HTML que os buscadores recebem antes de executar o leitor.
function tags(source, pattern) {
  return [...source.matchAll(pattern)].map(([tag]) =>
    Object.fromEntries([...tag.matchAll(/\s([\w-]+)="([^"]*)"/g)].map(([, name, value]) => [name, value])));
}
const titles = new Set();
const graph = new Map();
for (const path of ['/leitura/', ...sitemap]) {
  const html = read(path + 'index.html');
  checkPdfs(html, path);
  const head = html.split('</head>', 1)[0];
  const markup = html.replace(/<script\b[^>]*>[\s\S]*?<\/script>/g, '');
  if (chapters.has(path) || path === '/leitura/') {
    assert(!/href="mailto:/i.test(markup), path + ' contém e-mail que a Cloudflare pode reescrever e invalidar no PWA');
  }
  const footer = markup.match(/<footer\b[^>]*class="site-footer"[^>]*>([\s\S]*?)<\/footer>/)?.[1];
  assert(footer, path + ' sem rodapé do site');
  for (const target of ['/creditos/', '/privacidade/']) {
    if (target !== path) assert(footer.includes('href="' + target + '"'), path + ' sem link no rodapé para ' + target);
  }
  const ids = new Set();
  for (const [, id] of markup.matchAll(/\sid="([^"]*)"/g)) {
    assert(id && !/\s/.test(id) && !ids.has(id), path + ' ID inválido ou repetido: ' + id);
    ids.add(id);
  }
  const links = new Set();
  for (const [, href] of markup.matchAll(/<a\b[^>]*?\shref="([^"]*)"/g)) {
    if (href.startsWith('#')) continue;
    const url = new URL(href, site + path);
    if (url.origin !== site) continue;
    const target = url.pathname.replace(/\/index\.html$/, '/');
    assert(!/\/(undefined|null|NaN)(\/|$)/.test(target), path + ' link inválido: ' + href);
    if (extname(target)) continue; // Os PDFs também podem estar na nuvem.
    const route = target.endsWith('/') ? target : target + '/';
    assert(sitemap.has(route), path + ' link sem destino: ' + href);
    links.add(route);
  }
  graph.set(path, links);
  const meta = tags(head, /<meta\b[^>]*>/g);
  const noindex = meta.some(m => m.name === 'robots' && /\bnoindex\b/i.test(m.content));
  assert.equal(noindex, path === '/leitura/', path + ' diretiva de indexação incorreta');
  if (noindex) continue;
  const title = head.match(/<title>([^<]*)<\/title>/)?.[1].trim();
  assert(title && !titles.has(title), path + ' título ausente ou repetido: ' + title);
  titles.add(title);
  assert(meta.some(m => m.name === 'description' && m.content?.trim()), path + ' sem descrição');
  const refs = tags(head, /<link\b[^>]*>/g);
  const canonical = refs.filter(l => l.rel === 'canonical');
  assert(canonical.length === 1 && canonical[0].href === site + path, path + ' canônica incorreta');

  const chapter = chapters.get(path);
  if (!chapter) continue;
  const { idioma, n, base, suffix } = chapter;
  assert.equal(head.match(/<html[^>]*\slang="([^"]+)"/)?.[1], idioma, path + ' idioma incorreto');
  const versions = refs.filter(l => l.rel === 'alternate' && l.hreflang);
  const expected = editions.map(e => '/' + e.id + suffix).filter(p => chapters.has(p));
  assert.equal(versions.length, expected.length, path + ' quantidade incorreta de alternativas');
  for (const target of expected) {
    assert(versions.some(l => l.hreflang === chapters.get(target).idioma && l.href === site + target),
      path + ' hreflang ausente ou incorreto: ' + target);
  }
  const verse = markup.match(/<p class="verse" id="v-[1-9]\d*"[^>]*>([\s\S]*?)<\/p>/)?.[1];
  assert(verse && /\p{L}/u.test(verse.replace(/<[^>]*>/g, '')), path + ' sem texto de versículo no HTML');
  const schemas = [...html.matchAll(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/g)]
    .map(([, data]) => JSON.parse(data));
  const data = schemas.find(item => item['@type'] === 'Chapter');
  assert(data?.url === site + path && data.position === n && data.isPartOf?.url === site + base,
    path + ' capítulo incorreto no JSON-LD');
  assert(schemas.some(s => s['@type'] === 'BreadcrumbList' && s.itemListElement.at(-1)?.item === site + path),
    path + ' trilha incorreta no JSON-LD');
}

const distance = new Map([['/', 0]]);
for (const [path, depth] of distance) {
  for (const next of graph.get(path)) if (!distance.has(next)) distance.set(next, depth + 1);
}
const counts = {};
for (const [path, { base }] of chapters) {
  assert(graph.get(base).has(path), 'Capítulo sem link no índice do livro: ' + path);
  assert(distance.has(path), 'Capítulo sem caminho a partir do início: ' + path);
  const depth = distance.get(path);
  counts[depth] = (counts[depth] || 0) + 1;
}
console.log('Capítulos por distância em links HTML desde o início:', counts);
console.log('PDFs referenciados no HTML e catálogo Android:', referenced.size, '· PDFs locais na saída:', bundled.length);
console.log('✓', sitemap.size, 'URLs no sitemap,', chapters.size, 'capítulos e', editions.length, 'edições verificadas.');
