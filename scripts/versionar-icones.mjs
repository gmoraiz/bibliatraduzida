import { createHash } from 'node:crypto'
import { readFile, writeFile } from 'node:fs/promises'

// O Chrome identifica mudanças no ícone pela URL. O manifesto mantém a URL original.
const raiz = new URL('../', import.meta.url)
const manifesto = new URL('public/manifest.webmanifest', raiz)
const layout = new URL('src/layouts/Base.astro', raiz)

async function versionar(src) {
  const caminho = src.split('?')[0]
  const png = await readFile(new URL('public/' + caminho, raiz))
  const versao = createHash('sha256').update(png).digest('hex').slice(0, 12)
  return caminho + '?v=' + versao
}

const dados = JSON.parse(await readFile(manifesto, 'utf8'))
for (const icone of dados.icons) icone.src = await versionar(icone.src)
const html = await readFile(layout, 'utf8')
const atualizado = html
  .replace(/href="\/icons\/icon-180\.png[^"]*"/, `href="/${await versionar('icons/icon-180.png')}"`)
  .replace(/href="\/icons\/icon-192\.png[^"]*"/, `href="/${await versionar('icons/icon-192.png')}"`)
await writeFile(manifesto, JSON.stringify(dados, null, 2) + '\n')
if (html !== atualizado) await writeFile(layout, atualizado)
