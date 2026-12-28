import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFile, stat } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import test from 'node:test';
import sharp from 'sharp';

const arquivo = caminho => fileURLToPath(new URL('../' + caminho, import.meta.url));
const arte = arquivo('shared/icones/');
const res = arquivo('apps/android/app/src/main/res/');

test('a aba do navegador e o PWA usam o retrato do lançador', async () => {
  const web = arquivo('public/');
  const { icons } = JSON.parse(await readFile(web + 'manifest.webmanifest', 'utf8'));
  assert.deepEqual(icons.map(i => [i.sizes, i.purpose]), [
    ['192x192', 'any'], ['512x512', 'any'], ['512x512', 'maskable'],
  ]);
  const layout = await readFile(arquivo('src/layouts/Base.astro'), 'utf8');
  assert.match(layout, /<link rel="manifest" href="\/manifest\.webmanifest">/);
  const apple = layout.match(/<link rel="apple-touch-icon"[^>]*href="\/([^"]+)"/)[1];
  assert.equal(apple.split('?')[0], 'icons/icon-180.png');
  for (const { src: url, sizes, purpose } of [...icons, { src: apple, sizes: '180x180' }]) {
    const src = url.split('?')[0];
    const hash = createHash('sha256').update(await readFile(web + src)).digest('hex').slice(0, 12);
    assert.equal(url, src + '?v=' + hash, 'Atualize os endereços com node scripts/versionar-icones.mjs');
    const image = sharp(web + src);
    const size = parseInt(sizes, 10);
    const { width, height, format } = await image.metadata();
    assert.deepEqual([width, height, format], [size, size, 'png']);
    assert.ok((await image.stats()).isOpaque);
    const pixels = await image.removeAlpha().raw().toBuffer();
    assert.equal(pixels.subarray(0, 3).toString('hex'), 'e4cd83');
    if (purpose !== 'maskable') {
      const expected = await sharp(arte + 'ios/AppIcon.appiconset/AppIcon.png').resize(size).raw().toBuffer();
      assert.ok(pixels.equals(expected), src);
    }
    assert.deepEqual(await readFile(web + src), await readFile(arquivo(src)));
  }
  const favicons = [...layout.matchAll(/<link rel="icon"[^>]*href="([^"]+)"/g)];
  assert.deepEqual(favicons.map(match => match[1]), ['/' + icons[0].src]);
});

test('o fundo padrão do Android, do Google Play e do iOS tem o mesmo tom de pergaminho', async () => {
  const xml = await readFile(res + 'values/launcher.xml', 'utf8');
  assert.match(xml, /name="launcher_background">#e4cd83</i);
  for (const png of ['google-play.png', 'ios/AppIcon.appiconset/AppIcon.png']) {
    const pixel = await sharp(arte + png).extract({ left: 0, top: 0, width: 1, height: 1 })
      .removeAlpha().raw().toBuffer();
    assert.equal(pixel.toString('hex'), 'e4cd83');
  }
});

test('Google Play recebe o quadrado opaco em PNG RGBA sRGB de até 1 MiB', async () => {
  const nome = arte + 'google-play.png';
  const imagem = sharp(nome);
  const { width, height, channels, space, format } = await imagem.metadata();
  assert.deepEqual([width, height, channels, space, format], [512, 512, 4, 'srgb', 'png']);
  assert.ok((await imagem.stats()).isOpaque);
  assert.ok((await stat(nome)).size <= 1024 * 1024);
});

test('o catálogo iOS contém as três aparências em 1024 px', async () => {
  const pasta = arte + 'ios/AppIcon.appiconset/';
  const { images } = JSON.parse(await readFile(pasta + 'Contents.json', 'utf8'));
  const nomes = images.map(item => item.appearances?.[0].value ?? 'any');
  assert.deepEqual(nomes.toSorted(), ['any', 'dark', 'tinted']);
  for (const [i, item] of images.entries()) {
    const imagem = sharp(pasta + item.filename);
    const { width, height, hasAlpha } = await imagem.metadata();
    assert.deepEqual([item.platform, item.idiom, item.size], ['ios', 'universal', '1024x1024']);
    assert.deepEqual([width, height], [1024, 1024]);
    if (nomes[i] === 'any') assert.equal(hasAlpha, false);
    if (nomes[i] === 'dark') assert.equal((await imagem.stats()).isOpaque, false);
    if (nomes[i] === 'tinted') {
      const rgb = await imagem.removeAlpha().raw().toBuffer();
      for (let j = 0; j < rgb.length; j += 3) {
        if (rgb[j] !== rgb[j + 1] || rgb[j] !== rgb[j + 2]) assert.fail('Pixel colorido na versão tonalizada');
      }
    }
  }
});

test('o rosto fica no círculo seguro do Android em todas as densidades', async () => {
  for (const [dpi, escala] of Object.entries({ mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 })) {
    const pasta = res + 'mipmap-' + dpi + '/';
    for (const legado of ['ic_launcher.png', 'ic_launcher_round.png']) {
      const { width, height } = await sharp(pasta + legado).metadata();
      assert.deepEqual([width, height], [48 * escala, 48 * escala]);
    }
    const { data, info } = await sharp(pasta + 'ic_launcher_foreground.webp')
      .extractChannel('alpha').raw().toBuffer({ resolveWithObject: true });
    assert.deepEqual([info.width, info.height], [108 * escala, 108 * escala]);
    const centro = info.width / 2;
    assert.ok(data[centro * info.width + centro] > 240);
    // Na matriz, o queixo termina a 70% da camada. A batina pode sangrar abaixo.
    let raio = 0;
    for (let y = 0; y < info.height * 0.7; y++) {
      for (let x = 0; x < info.width; x++) {
        if (data[y * info.width + x] < 128) continue;
        raio = Math.max(raio, Math.hypot(x + 0.5 - centro, y + 0.5 - centro) / escala);
      }
    }
    assert.ok(raio <= 33, dpi + ' com raio de ' + raio + ' dp');
  }
});
