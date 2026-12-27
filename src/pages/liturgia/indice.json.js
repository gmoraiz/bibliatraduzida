import { resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

// Carregar no diretório de origem. O compilador localiza as fontes e os
// capítulos a partir de import.meta.url, fora dos módulos gerados pelo Astro.
export async function GET() {
  const url = pathToFileURL(resolve('scripts/liturgia/liturgia.mjs'));
  const { prepararIndice } = await import(/* @vite-ignore */ url.href);
  const auditoria = new Set(['fontes', 'fonteModelo', 'fontesComplementares', 'motivo', 'dataModelo', 'partesPendentes']);
  const json = JSON.stringify(prepararIndice(), (key, value) => auditoria.has(key) ? undefined : value);
  return new Response(json, { headers: { 'Content-Type': 'application/json' } });
}
