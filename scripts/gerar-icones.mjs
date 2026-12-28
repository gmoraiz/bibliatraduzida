// Executar com Node após npm ci. O site mantém seus arquivos em public/.
import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { join } from 'node:path'
import sharp from 'sharp'

const raiz = fileURLToPath(new URL('../', import.meta.url))
const arte = join(raiz, 'shared/icones')
const res = join(raiz, 'apps/android/app/src/main/res')
const ios = join(arte, 'ios/AppIcon.appiconset')
const retrato = join(arte, 'figueiredo.png')
// Amarelo de pergaminho, mais quente que o papel oliva da digitalização.
const fundo = '#e4cd83'
const transparente = { r: 0, g: 0, b: 0, alpha: 0 }

// A janela de 72 dp mostra 960 px do original. O rosto fica centrado e a batina
// continua sob a máscara. Os 18 dp adicionais de cada lado acompanham o movimento.
const janela = 960
const centro = { x: 596, y: 402 }
const { width, height } = await sharp(retrato).metadata()
if (width !== 1254 || height !== 1254) throw new Error('Rever o enquadramento da nova matriz.')

const lado = janela * 108 / 72
const margem = (lado - janela) / 2
const camada = await sharp({
  create: { width: lado, height: lado, channels: 4, background: transparente },
}).composite([{ input: retrato, left: lado / 2 - centro.x, top: lado / 2 - centro.y }])
  .png().toBuffer()
const quadrado = await sharp(camada)
  .extract({ left: margem, top: margem, width: janela, height: janela })
  .resize(1024).png().toBuffer()
const cor = await sharp(quadrado).flatten({ background: fundo }).png().toBuffer()
await sharp(cor).resize(512).ensureAlpha().withIccProfile('srgb')
  .png().toFile(join(arte, 'google-play.png'))

await mkdir(ios, { recursive: true })
await writeFile(join(ios, 'AppIcon.png'), cor)
await writeFile(join(ios, 'AppIcon-dark.png'), quadrado)
await sharp(quadrado).flatten({ background: '#686868' }).greyscale().png()
  .toFile(join(ios, 'AppIcon-tinted.png'))

// Legado quadrado e redondo. Só o legado recebe cantos e margem no próprio PNG.
for (const [dpi, escala] of Object.entries({ mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 })) {
  const pasta = join(res, 'mipmap-' + dpi)
  await mkdir(pasta, { recursive: true })
  await sharp(camada).resize(108 * escala).webp({ quality: 95, alphaQuality: 100 })
    .toFile(join(pasta, 'ic_launcher_foreground.webp'))
  const px = 48 * escala
  const formas = {
    ic_launcher: '<rect x="2" y="2" width="44" height="44" rx="10"/>',
    ic_launcher_round: '<circle cx="24" cy="24" r="22"/>',
  }
  for (const [nome, forma] of Object.entries(formas)) {
    // Aplicar o contorno já na resolução de destino evita um halo de pixels semitransparentes.
    const mascara = Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${px}" height="${px}" viewBox="0 0 48 48">${forma}</svg>`)
    await sharp(cor).resize(px).ensureAlpha().composite([{ input: mascara, blend: 'dest-in' }])
      .png().toFile(join(pasta, nome + '.png'))
  }
}

// Uma única silhueta vetorial, branca sobre transparência. O Android escolhe a cor.
const svg = await readFile(join(arte, 'miniatura.svg'), 'utf8')
// Mesmo recorte de 72 dp do lançador. Para a máscara do PWA, reservar
// um círculo de 80% do lado, com margem para o cabelo e as orelhas.
const maskable = await sharp(camada).extract({ left: 192, top: 192, width: 1056, height: 1056 })
  .flatten({ background: fundo }).resize(512).png().toBuffer()
const favicon = svg.replace('<path ', `<rect width="256" height="256" rx="48" fill="${fundo}"/>\n  <path `)
for (const pasta of [join(raiz, 'public/icons'), join(raiz, 'icons')]) {
  await mkdir(pasta, { recursive: true })
  for (const px of [180, 192, 512]) {
    await sharp(cor).resize(px).png().toFile(join(pasta, `icon-${px}.png`))
  }
  await writeFile(join(pasta, 'maskable-512.png'), maskable)
  await writeFile(join(pasta, 'favicon.svg'), favicon)
}

const caminho = svg.match(/\bd="([^"]+)"/)[1].trim().replace(/\s+/g, ' ')
await writeFile(join(res, 'drawable/ic_notification.xml'), `<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="256" android:viewportHeight="256">
    <path android:fillColor="#FFFFFFFF"
        android:pathData="${caminho}"/>
</vector>
`)

await writeFile(join(res, 'values/launcher.xml'), `<resources>
    <color name="launcher_background">${fundo}</color>
</resources>
`)
const adaptativos = join(res, 'mipmap-anydpi-v26')
await mkdir(adaptativos, { recursive: true })
for (const nome of ['ic_launcher.xml', 'ic_launcher_round.xml']) {
  await writeFile(join(adaptativos, nome), `<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/launcher_background"/>
    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
    <monochrome>
        <inset android:drawable="@drawable/ic_notification" android:inset="24%"/>
    </monochrome>
</adaptive-icon>
`)
}
