import { numberedNotes, readingVerses, renderVerseHtml } from './render.js';

export function dataLocal(agora = new Date()) {
  const dois = n => String(n).padStart(2, '0');
  return [agora.getFullYear(), dois(agora.getMonth() + 1), dois(agora.getDate())].join('-');
}

// O fuso já foi aplicado ao escolher o dia local. A partir daqui trabalhamos
// com datas civis, sem perder um dia em mudanças de fuso ou horário de verão.
export function dataValida(data) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(data) || data < '1583-01-01') return false;
  const dia = new Date(data);
  return Number.isFinite(dia.getTime()) && dia.toISOString().startsWith(data);
}

export function deslocarData(data, dias) {
  const dia = new Date(data);
  dia.setUTCDate(dia.getUTCDate() + dias);
  return dia.getUTCFullYear() >= 1583 && dia.getUTCFullYear() <= 9999
    ? dia.toISOString().slice(0, 10) : null;
}

export function capitulosDoBloco(bloco) {
  const capitulos = new Map();
  for (const { capitulo, versiculo } of bloco.versiculos) {
    if (!capitulos.has(capitulo)) capitulos.set(capitulo, versiculo);
  }
  // Uma lacuna pode estar em outro capítulo na edição de 1950 (Est 4 → 14).
  // O contexto permite abrir o capítulo, mas não autoriza exibir um recorte.
  if (bloco.estado === 'pendente') {
    for (const { contexto1950 } of bloco.lacunas || []) {
      const numero = Number(contexto1950.split(',')[0]);
      if (numero > 0) capitulos.set(numero, null);
    }
  }
  return capitulos;
}

export function prepararCapitulo(capitulo) {
  const versiculos = readingVerses(capitulo).filter(v => v.n > 0);
  return {
    itens: new Map(versiculos.map(v => [v.n, v])),
    notas: capitulo.notas || {},
    numeradas: numberedNotes(capitulo),
  };
}

async function recorte(item, trecho) {
  if (!item) return null;
  const { parte, inicio, fim, revisao } = trecho;
  if (!parte && inicio == null && fim == null) return item;
  if (!Number.isInteger(inicio) || !Number.isInteger(fim) || inicio < 0 ||
      inicio >= fim || fim > item.texto.length || !globalThis.crypto?.subtle) return null;
  // Os limites em UTF-16 só valem para a redação integral conferida.
  const bytes = new TextEncoder().encode(item.texto);
  const hash = await crypto.subtle.digest('SHA-256', bytes);
  const hex = Array.from(new Uint8Array(hash), b => b.toString(16).padStart(2, '0')).join('');
  if (hex !== revisao) return null;
  return { ...item, texto: item.texto.slice(inicio, fim) };
}

export function urlCapitulo(livro, numero) {
  return `/figueiredo/${livro}/${numero}/`;
}

// Cada trecho tem seu próprio prefixo, mesmo com dois recortes do mesmo
// versículo ou duas leituras do mesmo capítulo na Vigília.
export async function lerBloco(bloco, carregar) {
  const { livro, versiculos } = bloco;
  return Promise.all(versiculos.map(async (trecho, i) => {
    const { capitulo, versiculo } = trecho;
    const anterior = versiculos[i - 1];
    const linha = {
      capitulo, versiculo, salto: trecho.saltoAntes,
      novaEstrofe: bloco.tipo === 'Salmo' && trecho.grupo !== anterior?.grupo,
      novoCapitulo: capitulo !== anterior?.capitulo,
    };
    const dados = await carregar(livro, capitulo);
    if (!dados) return { ...linha, erro: 'acesso' };
    const item = await recorte(dados.itens.get(versiculo), trecho);
    if (!item) return { ...linha, erro: 'revisao' };
    // O título de seção e o sumário do capítulo não fazem parte da seleção.
    const { headings, ...texto } = item;
    // A nota legada pertence ao versículo, inclusive quando a leitura
    // termina antes dele (1Sm 8,22a). Exibi-la uma única vez.
    const proximo = versiculos[i + 1];
    if (proximo?.capitulo === capitulo && proximo.versiculo === versiculo) {
      delete texto.nota;
      delete texto.notas;
    }
    const html = renderVerseHtml(texto, dados.notas, dados.numeradas,
      `lit_${bloco.ordem}_${i}`, false, urlCapitulo(livro, capitulo));
    return { ...linha, html };
  }));
}
