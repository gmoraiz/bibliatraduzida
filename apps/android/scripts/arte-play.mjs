// Na raiz do projeto com Node 24 e npm ci: node apps/android/scripts/arte-play.mjs
import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { join } from 'node:path'
import sharp from 'sharp'

const raiz = fileURLToPath(new URL('../../../', import.meta.url))
const pasta = join(raiz, 'apps/android/play/pt-BR/images')
const { light } = JSON.parse(await readFile(join(raiz, 'shared/tema.json'), 'utf8'))
const pergaminho = '#e4cd83'
const retrato = await sharp(join(raiz, 'shared/icones/figueiredo.png'))
  .resize(616).extract({ left: 55, top: 0, width: 561, height: 450 }).png().toBuffer()

// A mesma Literata do leitor. A redução suaviza os contornos do título.
async function linha(texto, tamanho, top) {
  const fonte = join(raiz, 'apps/android/app/src/main/res/font/literata_semibold.ttf')
  const letras = await sharp({
    text: {
      text: `<span foreground="${light.ink}">${texto}</span>`,
      fontfile: fonte,
      font: `Literata SemiBold ${tamanho * 3}`,
      rgba: true,
    },
  }).png().toBuffer({ resolveWithObject: true })
  const largura = Math.round(letras.info.width / 3)
  if (texto === 'Traduzida' && (largura < 433 || largura > 459)) {
    throw new Error('Confira o carregamento da Literata.')
  }
  const input = await sharp(letras.data).resize(largura).png().toBuffer()
  return { input, left: 446, top }
}

const capa = await sharp({
  create: { width: 1024, height: 500, channels: 3, background: pergaminho },
}).composite([
  { input: retrato, left: 0, top: 50 },
  await linha('Bíblia', 88, 162),
  await linha('Traduzida', 88, 261),
]).png().toBuffer()

// O Google Play recebe o gráfico em PNG de 24 bits sem alfa.
const grafico = await sharp(capa).removeAlpha().withIccProfile('srgb').png().toBuffer()
await mkdir(pasta, { recursive: true })
await writeFile(join(pasta, 'featureGraphic.png'), grafico)
