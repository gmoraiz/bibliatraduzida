import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import sharp from 'sharp';
import { buildArcade } from '../src/data/arcade.js';
import { prepare } from '../src/scripts/arcade-images.js';
import { CANONICAL_BOOK_CATALOG } from '../src/data/catalog.js';
import { campos } from '../src/vitrais/campos.js';
import { cena, idCena, temCena } from '../src/vitrais/cenas.js';
import { evangelistas } from '../src/vitrais/evangelistas.js';
import { figuras } from '../src/vitrais/figuras.js';

const testamentos = buildArcade(CANONICAL_BOOK_CATALOG);
const janelas = testamentos.flatMap(t => t.panes);
const livros = CANONICAL_BOOK_CATALOG.map(b => b.id);

test('a fila e o foco compartilham o pedido e uma falha permite tentar de novo', async t => {
  let attempts = 0;
  class Photo extends EventTarget {
    dataset = { src: '/pentateuco.webp' };
    classList = new Set();
    closest() { return null; }
    setAttribute(key, value) { this[key] = value; }
    removeAttribute(key) { delete this[key]; }
    async decode() {
      if (++attempts === 1) throw new Error('offline');
    }
  }
  globalThis.Image = globalThis.HTMLImageElement = Photo;
  t.after(() => {
    delete globalThis.Image;
    delete globalThis.HTMLImageElement;
  });
  const photo = new Photo();
  photo.classList.contains = photo.classList.has;
  photo.classList.remove = photo.classList.delete;
  const scene = { dataset: { scene: 'pentateuco' }, querySelectorAll: () => [photo] };
  assert.deepEqual(await Promise.all([prepare(scene, 'low'), prepare(scene)]), [false, false]);
  assert.equal(attempts, 1);
  assert.equal(photo.src, undefined);
  assert.equal(await prepare(scene), true);
  assert.equal(photo.src, photo.dataset.src);
  assert.ok(photo.classList.contains('pronta'));
  photo.dispatchEvent(new Event('error'));
  assert.equal(photo.src, undefined);
  assert.equal(await prepare(scene), true);
  assert.equal(attempts, 3);
});

test('a Arcada traz cada livro uma vez, em ordem canônica', () => {
  const colunas = testamentos.map(t => t.panes.flatMap(p => p.groups.flatMap(g => g.books)));
  assert.deepEqual(testamentos.map(t => t.name), ['Antigo Testamento', 'Novo Testamento']);
  assert.deepEqual(colunas.map(c => c.length), [46, 27]);
  assert.deepEqual(colunas.flat().map(b => b.id), livros);
  for (const { id, rows, groups } of janelas) {
    const linhas = groups.flatMap(g => g.books).reduce((soma, b) => soma + b.lines, 0);
    assert.equal(rows, linhas + 1.5 * (groups.length - 1), id);
  }
});

test('Atos e Apocalipse têm rubrica própria na janela do grupo anterior', () => {
  const divididas = janelas.filter(p => p.groups.length > 1);
  assert.deepEqual(divididas.map(p => p.groups.map(g => [g.label, g.books.length])), [
    [['Evangelhos', 4], ['Livro histórico', 1]],
    [['Epístolas Católicas', 7], ['Livro profético', 1]],
  ]);
});

test('toda janela tem um vitral e toda cena pertence a uma janela ou a um livro', () => {
  const ids = janelas.map(p => p.id);
  assert.equal(new Set(ids).size, 8);
  for (const id of ids) assert.ok(temCena(id), 'Janela sem vitral: ' + id);
  for (const id of Object.keys({ ...campos, ...figuras, ...evangelistas })) {
    assert.ok(ids.includes(id) || livros.includes(id), 'Vitral sem uso: ' + id);
    assert.ok(temCena(id), 'Figura sem cena: ' + id);
  }
});

test('os cinco livros do Pentateuco compartilham a mesma iluminura de fundo', async () => {
  const janela = janelas.find(p => p.id === 'pentateuco');
  const livros = janela.groups.flatMap(g => g.books.map(b => b.id));
  assert.equal(livros.length, 5);
  assert.deepEqual(livros.filter(temCena), [], 'uma cena de livro encobriria a inicial');
  const { larg, alt, foto } = campos.pentateuco();
  assert.equal(foto, new URL('../src/vitrais/pentateuco.webp', import.meta.url).href);
  const { width, height } = await sharp(readFileSync(new URL(foto))).metadata();
  assert.equal(width * alt, height * larg);
  const html = await cena('pentateuco');
  assert.ok(html.startsWith(`<svg class="campo" viewBox="0 0 ${larg} ${alt}" preserveAspectRatio="xMidYMax slice">`));
  assert.equal(html.match(/<img /g)?.length, 1);
  assert.ok(html.endsWith(`<img class="foto" alt="" data-src="${foto}">`));
});

test('os dezesseis Livros Históricos compartilham a unção de Davi sob 2 Macabeus', () => {
  const livros = janelas.find(p => p.id === 'historicos').groups[0].books;
  assert.equal(livros.length, 16);
  assert.equal(livros.at(-1).id, '2-macabeus');
  assert.ok(livros.every(livro => !temCena(livro.id)));
});

test('os sete Poéticos e Sapienciais compartilham Davi com a harpa sob Eclesiástico', async () => {
  const livros = janelas.find(p => p.id === 'poeticos').groups[0].books;
  assert.equal(livros.length, 7);
  assert.equal(livros.at(-1).id, 'eclesiastico');
  assert.ok(livros.every(livro => !temCena(livro.id)));
  assert.match(await cena('poeticos'), /<svg class="florao"/);
});

test('os seis livros dos Profetas Maiores compartilham a inicial de Isaías', async () => {
  const profetas = janelas.find(p => p.id === 'maiores').groups[0].books;
  assert.equal(profetas.length, 6);
  assert.ok(profetas.every(livro => !temCena(livro.id)));
  assert.match(await cena('maiores'), /<svg class="florao".*<svg class="figura"/);
});

test('o contorno dos Profetas Menores tem o mesmo enquadramento da iluminura', async () => {
  const { larg, alt } = figuras.menores();
  const imagem = readFileSync(new URL('../src/vitrais/profetas-menores.webp', import.meta.url));
  const { width, height } = await sharp(imagem).metadata();
  assert.ok(Math.abs(width * alt / larg - height) < 1, 'o desenho e a imagem não se sobrepõem');
  assert.match(await cena('menores'), /<svg class="figura"[^>]*preserveAspectRatio="xMidYMax meet"/);
});

test('a folhagem do Saltério e os lírios permanecem nas seis cenas dos Evangelhos', async () => {
  const foto = new URL('../src/vitrais/evangelhos.webp', import.meta.url);
  const fundos = new Set();
  for (const id of ['evangelhos', ...Object.keys(evangelistas), 'atos-dos-apostolos']) {
    const fundo = (await cena(id)).split('</svg>', 1)[0];
    assert.match(fundo, /^<svg class="campo"/);
    assert.ok(fundo.includes(`<pattern id="folhas-${id}"`));
    assert.ok(fundo.includes(`<image class="foto" data-src="${foto.href}"`));
    assert.ok(fundo.includes(`fill="url(#folhas-${id})"`));
    fundos.add(fundo.replaceAll('folhas-' + id, 'folhas'));
  }
  assert.equal(fundos.size, 1);
});

test('as catorze Epístolas Paulinas compartilham o retrato de São Paulo', () => {
  const cartas = janelas.find(p => p.id === 'paulinas').groups[0].books;
  assert.equal(cartas.length, 14);
  assert.ok(cartas.every(carta => !temCena(carta.id)));
});

test('as sete Epístolas Católicas usam os quatro medalhões da janela, um por autor', async () => {
  const cartas = janelas.find(p => p.id === 'catolicas').groups[0].books;
  const autores = ['tiago', 'pedro', 'pedro', 'joao', 'joao', 'joao', 'judas'];
  const janela = await cena('catolicas');
  const fundo = html => html.split('</svg>', 1)[0];
  const fotos = html => [...html.matchAll(/<img class="foto" alt="" data-src="([^"]+)"/g)].map(m => m[1]);
  const foto = nome => new URL(`../src/vitrais/carta-${nome}.webp`, import.meta.url).href;
  assert.deepEqual(fotos(janela), [...new Set(autores)].map(foto));
  assert.equal(cartas.length, autores.length);
  for (const [i, { id }] of cartas.entries()) {
    assert.ok(temCena(id), id);
    const html = await cena(id);
    assert.equal(fundo(html), fundo(janela), id);
    assert.deepEqual(fotos(html), [foto(autores[i])], id);
    assert.equal(idCena(id), cartas[autores.indexOf(autores[i])].id, id);
    const { width, height } = await sharp(readFileSync(new URL(foto(autores[i])))).metadata();
    assert.ok(html.includes(`<svg class="figura" viewBox="0 0 ${width} ${height}"`), id);
  }
  assert.equal(fundo(await cena('apocalipse')), fundo(janela));
});

test('a iluminura mantém os quatro símbolos entre os frisos, sem as faixas horizontais', async () => {
  const { larg, alt, svg } = figuras.evangelhos();
  const arquivo = new URL('../src/vitrais/evangelhos.webp', import.meta.url);
  const { width, height } = await sharp(readFileSync(arquivo)).metadata();
  assert.ok(Math.abs(width * 874 / 580 - height) < 1);
  assert.deepEqual([larg, alt], [460, 754]);
  assert.match(svg, /^<g transform="translate\(-60 -62\)">/);
  assert.ok(svg.includes(`<image class="foto" data-src="${arquivo.href}" width="580" height="874"/>`));
});

test('as reproduções sob demanda têm o mesmo enquadramento dos desenhos', async () => {
  for (const [id, arquivo, sobreLosangos] of [
    ['historicos', 'historicos.webp'],
    ['poeticos', 'poeticos.webp'],
    ['maiores', 'profetas-maiores.webp'],
    ['atos-dos-apostolos', 'atos.webp', true],
    ['paulinas', 'paulinas.webp'],
    ['apocalipse', 'apocalipse.webp'],
  ]) {
    const { larg, alt, foto } = figuras[id]();
    assert.equal(foto, new URL('../src/vitrais/' + arquivo, import.meta.url).href);
    const { width, height, hasAlpha } = await sharp(readFileSync(new URL(foto))).metadata();
    if (sobreLosangos) assert.ok(hasAlpha, id + ' deve deixar o vidro de losangos à vista');
    assert.ok(Math.abs(width * alt / larg - height) < 1, id + ' tem enquadramentos diferentes');
    const html = await cena(id);
    assert.ok(html.includes(`<svg class="figura" viewBox="0 0 ${larg} ${alt}"`), id);
    assert.ok(html.endsWith(`<img class="foto" alt="" data-src="${foto}">`), id);
  }
  const css = readFileSync(new URL('../src/styles/vitrais.css', import.meta.url), 'utf8');
  assert.match(css, /\.foto \{ display: none;/);
  assert.match(css, /\.foto\.pronta \{ display: block;/);
});

test('montar a arcada não dispara pedidos antes do preparo das imagens', async () => {
  const css = readFileSync(new URL('../src/styles/vitrais.css', import.meta.url), 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
  assert.doesNotMatch(css, /url\([^)]*\.webp/);
  for (const { id } of janelas) {
    assert.doesNotMatch(await cena(id), /<(?:img|image)\b[^>]*\s(?:src|href)=/, id);
  }
});

test('cada evangelista tem desenho próprio e usa a fotografia da sua dupla sob demanda', async () => {
  const doGrupo = CANONICAL_BOOK_CATALOG.filter(b => b.grupo === 'Evangelhos').map(b => b.id);
  assert.deepEqual(Object.keys(evangelistas), doGrupo);
  const desenhos = new Set();
  for (const id of doGrupo) {
    const dupla = ['mateus', 'marcos'].includes(id) ? 'mateus-marcos' : 'lucas-joao';
    const foto = new URL(`../src/vitrais/evangelistas-${dupla}.webp`, import.meta.url);
    const html = await cena(id);
    const desenho = html.split('class="figura evangelista"')[1].split('<clipPath id="aro-')[0];
    assert.match(desenho, /<path\b/, id);
    desenhos.add(desenho.replaceAll(/recorte-\d+/g, 'recorte'));
    assert.equal(html.split('class="figura evangelista"')[1].match(/<image /g)?.length, 1);
    assert.ok(html.includes(`<image class="foto" data-src="${foto.href}"`), id);
    const [x, y, largura, altura] = evangelistas[id].aro;
    const { width, height } = await sharp(readFileSync(foto)).metadata();
    assert.equal(width, 960);
    assert.ok(x >= 0 && y >= 0 && x + largura <= width && y + altura <= height, id);
    assert.equal(x < width / 2, id === 'mateus' || id === 'lucas', id);
  }
  assert.equal(desenhos.size, doGrupo.length);
  for (const arquivo of ['../src/scripts/arcade.js', '../src/vitrais/cenas.js']) {
    const codigo = readFileSync(new URL(arquivo, import.meta.url), 'utf8');
    assert.doesNotMatch(codigo, /from '[^']*evangelistas\.js'/, arquivo + ' põe os evangelistas na abertura da página');
  }
});

test('os vitrais têm medidas válidas, estilos existentes e recortes sem conflito', async () => {
  const css = readFileSync(new URL('../src/styles/vitrais.css', import.meta.url), 'utf8');
  const estilos = new Set([...css.matchAll(/\.([a-z]+\d?)\b/g)].map(m => m[1]));
  const recortes = new Set();
  for (const id of [...janelas.map(p => p.id), ...livros].filter(temCena)) {
    const svg = await cena(id);
    assert.doesNotMatch(svg, /NaN|undefined|null|Infinity/, id);
    for (const [, classes] of svg.matchAll(/class="([^"]*)"/g)) {
      for (const classe of classes.split(' ')) assert.ok(estilos.has(classe), id + ' usa um estilo ausente: ' + classe);
    }
    // Duas janelas ficam no documento ao mesmo tempo, então os nomes não podem se repetir.
    const nomes = [...svg.matchAll(/\bid="([^"]+)"/g)].map(m => m[1]);
    for (const nome of nomes) {
      assert.ok(!recortes.has(nome), id + ' repete o recorte ' + nome);
      recortes.add(nome);
    }
    for (const [, nome] of svg.matchAll(/url\(#([^)]+)\)/g)) assert.ok(nomes.includes(nome), id + ' sem o recorte ' + nome);
  }
});
