import { createHash } from 'node:crypto';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { readingVerses } from '../../src/utils/render.js';
import { fonteDiocese, gravar, lerFonte } from './arquivos.mjs';
import { calcularCalendario } from './calendario.mjs';
import { chaveLecionario } from './lecionario.mjs';
import { chave, interpretar, separarReferencia } from './referencias.mjs';
import { mapPsalmRange } from './salmos.mjs';

const raiz = fileURLToPath(new URL('../../', import.meta.url));
const dados = join(raiz, 'shared/liturgia');
const ler = arquivo => JSON.parse(readFileSync(arquivo, 'utf8'));
const carregar = prefixo => readdirSync(dados).sort()
  .filter(n => n.startsWith(prefixo) && n.endsWith('.json')).flatMap(n => ler(join(dados, n)));
// O destino já usa a numeração de 1950. Só guardar intervalos explícitos
// quando a citação não reproduzir o agrupamento ou o corte editorial.
function prepararAjuste(ajuste) {
  if (ajuste.estado === 'pendente' || ajuste.trechos) return ajuste;
  const { livro, trechos } = interpretar(ajuste.destino);
  if (livro !== ajuste.livro) throw new Error('Livro divergente em ' + ajuste.destino);
  return { ...ajuste, trechos: trechos.map(({ de, ate, grupo }) => ({ de, ate, grupo })) };
}

export const ajustes = carregar('ajustes-').map(prepararAjuste);
export const cortes = carregar('cortes');
const cache = new Map();

function capitulo(livro, n) {
  const caminho = join(raiz, 'edicoes/figueiredo', livro, n + '.json');
  if (!cache.has(caminho)) {
    if (!existsSync(caminho)) throw new Error('Capítulo ausente em 1950 — ' + livro + ' ' + n);
    const linhas = readingVerses(ler(caminho)).filter(v => v.n > 0);
    if (!linhas.length || new Set(linhas.map(v => v.n)).size !== linhas.length)
      throw new Error('Numeração ambígua em ' + livro + ' ' + n);
    cache.set(caminho, new Map(linhas.map(v => [v.n, v])));
  }
  return cache.get(caminho);
}

export function assinatura(item) {
  return createHash('sha256').update(item.texto).digest('hex');
}

// Retorna somente a parte do texto usada no cruzamento. A leitura completa
// ainda precisa tratar títulos, notas e os avisos do bloco.
export function recortar(livro, v) {
  const item = capitulo(livro, v.capitulo).get(v.versiculo);
  if (!item) throw new Error('Versículo ausente em ' + livro);
  if (v.inicio == null && v.fim == null && !v.parte) return item.texto;
  if (v.revisao !== assinatura(item) || !Number.isInteger(v.inicio) || !Number.isInteger(v.fim) ||
      v.inicio < 0 || v.inicio >= v.fim || v.fim > item.texto.length)
    throw new Error('Recorte inválido ou desatualizado em ' + livro);
  return item.texto.slice(v.inicio, v.fim);
}

// As âncoras são inclusivas. A saída usa [início, fim) em unidades UTF-16
// do campo texto original, inclusive a marcação das notas.
export function localizar(texto, corte) {
  function posicao(trecho) {
    const i = texto.indexOf(trecho);
    if (!trecho || i < 0 || i !== texto.lastIndexOf(trecho))
      throw new Error('Âncora ausente ou repetida — ' + trecho);
    return i;
  }
  const inicio = corte.de == null ? 0 : posicao(corte.de);
  const fim = corte.ate == null ? texto.length : posicao(corte.ate) + corte.ate.length;
  if (inicio >= fim || (!corte.de && !corte.ate)) throw new Error('Corte vazio ou invertido');
  for (const i of [inicio, fim]) {
    const prefixo = texto.slice(0, i);
    if (/<[^>]*$/.test(prefixo) || /&[#\w]*$/.test(prefixo) ||
        (prefixo.match(/<(?:em|sup|strong|i)\b/g) || []).length !==
        (prefixo.match(/<\/(?:em|sup|strong|i)>/g) || []).length)
      throw new Error('Corte interrompe a marcação do versículo');
  }
  return [inicio, fim];
}

export function conferirCortes() {
  const somas = {};
  function conferir(livro, c) {
    const item = capitulo(livro, c.capitulo).get(c.versiculo);
    if (!item) throw new Error('Versículo do corte ausente — ' + JSON.stringify(c));
    localizar(item.texto, c);
    somas[[livro, c.capitulo, c.versiculo].join('/')] = assinatura(item);
  }
  for (const c of cortes) conferir(c.livro, c);
  for (const a of ajustes) for (const c of a.cortes || []) conferir(a.livro, c);
  return Object.fromEntries(Object.entries(somas).sort());
}

function converter({ de, ate, salmo, grupo }) {
  if (!salmo) return { de, ate, grupo };
  const r = mapPsalmRange(salmo, de[1], ate[1]);
  if (!r || de[0] !== ate[0]) throw new Error('Conferir versificação do salmo em ' + de.join(',') + '–' + ate.join(','));
  return {
    de: [r.start.chapter, r.start.verse, ...de.slice(2)],
    ate: [r.end.chapter, r.end.verse, ...ate.slice(2)], grupo,
  };
}

function expandir(livro, { de, ate }) {
  const itens = [];
  for (let n = de[0]; n <= ate[0]; n++) {
    const mapa = capitulo(livro, n);
    const primeiro = n === de[0] ? de[1] : mapa.keys().next().value;
    const ultimo = n === ate[0] ? ate[1] : [...mapa.keys()].pop();
    if (primeiro > ultimo) throw new Error('Intervalo inválido em ' + livro + ' ' + n);
    for (let v = primeiro; v <= ultimo; v++) {
      if (!mapa.has(v)) throw new Error('Número ausente em 1950 — ' + livro + ' ' + n + ',' + v);
      const parte = n === de[0] && v === de[1] ? de[2] : undefined;
      const final = n === ate[0] && v === ate[1] ? ate[2] : undefined;
      if (parte && final && parte !== final) throw new Error('Rever as partes de um mesmo versículo');
      itens.push({ capitulo: n, versiculo: v, parte: parte || final });
    }
  }
  if (!itens.length) throw new Error('Intervalo vazio');
  return itens;
}

const aplicavel = (regra, id) => !regra.chaves || regra.chaves.includes(id);

function temSalto(livro, anterior, atual) {
  const { capitulo: c, versiculo: v, fim } = anterior;
  if (c === atual.capitulo && v === atual.versiculo) {
    // Uma simples quebra de linha entre duas estrofes não é uma omissão.
    if (fim == null || atual.inicio == null || fim > atual.inicio)
      throw new Error('Recortes sobrepostos ou invertidos em ' + livro + ' ' + c + ',' + v);
    const meio = capitulo(livro, c).get(v).texto.slice(fim, atual.inicio);
    return Boolean(meio.replace(/<br\s*\/?>/gi, '').trim());
  }
  if (c === atual.capitulo) return atual.versiculo !== v + 1;
  return atual.capitulo !== c + 1 || [...capitulo(livro, c).keys()].pop() !== v ||
    capitulo(livro, atual.capitulo).keys().next().value !== atual.versiculo;
}

const porReferencia = new Map();
for (const a of ajustes) {
  const k = chave(a.referenciaBR);
  if (!porReferencia.has(k)) porReferencia.set(k, []);
  porReferencia.get(k).push(a);
}

// Para auditar uma data, obtenha o mesmo identificador que a consulta do dia.
// Sem data ou chave só se aplicam regras gerais para a passagem.
export function resolver(referencia, data, assinaturas) {
  const id = data == null ? undefined : chaveLecionario(calcularCalendario(data));
  return resolverPorChave(referencia, id, assinaturas);
}

export function resolverPorChave(referencia, id, assinaturas = carregarAssinaturas()) {
  const { refrao } = separarReferencia(referencia);
  const base = { referencia, ...(refrao ? { refrao } : {}) };
  const avisos = new Set();
  const evidencias = new Set();
  try {
    const k = chave(referencia);
    const candidatas = (porReferencia.get(k) || []).filter(a => aplicavel(a, id));
    if (candidatas.length > 1) throw new Error('Ajustes conflitantes para ' + referencia);
    const a = candidatas[0];
    if (a) {
      base.livro = a.livro;
      base.destino = a.destino;
      base.motivo = a.motivo;
      if (a.refrao && !refrao) base.refrao = a.refrao;
      if (a.lacunas) base.lacunas = a.lacunas;
      if (a.correspondenciasParciais) base.correspondenciasParciais = a.correspondenciasParciais;
      for (const f of a.fontes) evidencias.add(f);
      if (a.estado === 'pendente') throw new Error(a.motivo);
      if (['ampliado', 'parcial'].includes(a.estado)) avisos.add(a.motivo);
    }
    const { livro, trechos } = a || interpretar(referencia);
    base.livro = livro;
    const lista = [];
    const faltam = new Set();
    const opcoes = cortes.filter(c => c.livro === livro && aplicavel(c, id) &&
      (!c.referenciaBR || chave(c.referenciaBR) === k));

    function partes(item) {
      const { capitulo: n, versiculo: v, parte } = item;
      const mesmo = c => c.capitulo === n && c.versiculo === v;
      const buscar = p => {
        const coincide = c => mesmo(c) && c.parte === p;
        const locais = (a?.cortes || []).filter(coincide);
        const candidatos = locais.length ? locais : opcoes.filter(coincide);
        if (candidatos.length > 1) throw new Error('Cortes conflitantes em ' + n + ',' + v + p);
        return candidatos[0];
      };
      let cortesAplicados = [buscar(parte || 'corpo')];
      if (!cortesAplicados[0] && parte?.length > 1) cortesAplicados = [...parte].map(buscar);
      if (cortesAplicados.some(c => !c)) {
        if (parte) {
          faltam.add(n + ',' + v + parte);
          avisos.add('Versículo inteiro em 1950, limite pendente — ' + n + ',' + v + parte);
        }
        return [{ capitulo: n, versiculo: v, ...(parte ? { parteSolicitada: parte } : {}) }];
      }
      const original = capitulo(livro, n).get(v);
      const revisao = assinatura(original);
      if (assinaturas[[livro, n, v].join('/')] !== revisao)
        throw new Error('Redação de 1950 alterada — rever ' + n + ',' + v);
      return cortesAplicados.map(c => {
        for (const f of c.fontes || []) evidencias.add(f);
        const [inicio, fim] = localizar(original.texto, c);
        return { capitulo: n, versiculo: v, parte: c.parte, inicio, fim, revisao };
      });
    }

    for (const [i, trecho] of trechos.entries()) {
      const destino = a ? trecho : converter(trecho);
      const grupo = destino.grupo ?? i + 1;
      for (const item of expandir(livro, destino)) {
        for (const pedaco of partes(item)) lista.push({ grupo, ...pedaco });
      }
    }
    // Um versículo com duas partes em estrofes diferentes só aparece
    // uma vez se o limite entre as partes ainda não estiver documentado.
    const inteiros = new Set(lista.filter(v => v.parteSolicitada).map(v => v.capitulo + ',' + v.versiculo));
    const vistos = new Set();
    const versiculos = lista.filter(v => {
      const id = v.capitulo + ',' + v.versiculo;
      if (!inteiros.has(id)) return true;
      if (vistos.has(id)) return false;
      vistos.add(id);
      delete v.inicio;
      delete v.fim;
      delete v.revisao;
      delete v.parte;
      return true;
    });
    if (!versiculos.length) throw new Error('Sem destino em 1950');
    for (let i = 1; i < versiculos.length; i++) {
      if (temSalto(livro, versiculos[i - 1], versiculos[i])) versiculos[i].saltoAntes = true;
    }
    const estado = a?.estado === 'parcial' ? 'parcial' : avisos.size ? 'ampliado' : a ? 'conferido' : 'numerico';
    return { ...base, estado,
      versiculos, partesPendentes: [...faltam], avisos: [...avisos], fontes: [...evidencias] };
  } catch (erro) {
    if (erro.constructor !== Error || erro.code) throw erro;
    return { ...base, estado: 'pendente', versiculos: [], avisos: [erro.message], fontes: [...evidencias] };
  }
}

export function ano(anoCivil, assinaturas = carregarAssinaturas()) {
  const br = lerFonte('br-' + anoCivil);
  const referencias = lerFonte('ambo-' + anoCivil);
  const ambo = new Map(referencias.map(([d, ...refs]) => [d, refs]));
  const inicio = Date.UTC(anoCivil, 0, 1);
  const total = (Date.UTC(anoCivil + 1, 0, 1) - inicio) / 86400000;
  if (br.length !== total || ambo.size !== total || referencias.length !== total)
    throw new Error('Ano incompleto — ' + anoCivil);
  return br.map(({ data, titulo, grupos }, i) => {
    if (data !== new Date(inicio + 86400000 * i).toISOString().slice(0, 10) || !ambo.has(data) || !grupos.dia?.length)
      throw new Error('Calendário inconsistente em ' + data);
    const chaveDia = chaveLecionario(calcularCalendario(data));
    const formularios = {};
    for (const [id, leituras] of Object.entries(grupos)) {
      formularios[id] = leituras.map(([tipo, ref], j) => ({
        ordem: j + 1, tipo, ...resolverPorChave(ref, chaveDia, assinaturas),
      }));
    }
    // Não alinhar por posição duas missas diferentes. Manter o conjunto
    // secundário do dia inteiro para consulta e auditoria de divergências.
    return { data, titulo, fonte: fonteDiocese(data), ambo: ambo.get(data), formularios };
  });
}

export function carregarAssinaturas() {
  return ler(join(dados, 'revisoes-1950.json'));
}

export function pendencias(dias) {
  const fila = [];
  for (const { data, titulo, formularios, fonte, fonteModelo, fonteSegunda } of dias) {
    for (const [formulario, blocos] of Object.entries(formularios)) {
      for (const b of blocos) {
        if (!b.avisos.length) continue;
        const segunda = b.tipo === '2ª leitura' && fonteSegunda;
        fila.push({ data, titulo, formulario, ordem: b.ordem, tipo: b.tipo,
          referencia: b.referencia, estado: b.estado, avisos: b.avisos, lacunas: b.lacunas,
          correspondenciasParciais: b.correspondenciasParciais, fonte, fonteModelo: segunda || fonteModelo });
      }
    }
  }
  return fila;
}

// O CSV facilita a revisão por data, referência ou livro. A fonte para
// reconstruir os recortes com precisão continua sendo o índice JSON.
function endereco(v) {
  const parte = v.parte && v.parte !== 'corpo' ? v.parte : '';
  const corte = v.inicio == null ? '' : ' [' + v.inicio + ',' + v.fim + ')';
  return (v.saltoAntes ? '… ' : '') + v.capitulo + ',' + v.versiculo + parte + corte;
}

function linhaCSV(campos) {
  return campos.map(c => '"' + String(c ?? '').replace(/"/g, '""') + '"').join(';');
}

export function indiceCSV(dias) {
  const linhas = [linhaCSV(['Data', 'Celebração', 'Formulário', 'Ordem', 'Tipo', 'Referência',
    'Refrão', 'Estado', 'Livro em 1950', 'Capítulo,versículo e limites', 'Observação', 'Fonte'])];
  for (const dia of dias) {
    for (const [formulario, blocos] of Object.entries(dia.formularios)) {
      for (const b of blocos) {
        const aviso = [b.avisos.length ? b.avisos.join(' / ') : b.motivo, dia.previsaoTransferencia,
          dia.conferenciaBrasilPendente && 'Conferir o formulário no Lecionário brasileiro.'].filter(Boolean);
        const extra = b.tipo === '2ª leitura' && dia.fonteSegunda;
        linhas.push(linhaCSV([dia.data, dia.titulo, formulario, b.ordem, b.tipo, b.referencia,
          b.refrao, b.estado, b.livro, b.versiculos.map(endereco).join(' · '),
          aviso.join(' '), extra || dia.fonteModelo || dia.fonte]));
      }
    }
  }
  return '\uFEFF' + linhas.join('\r\n') + '\r\n';
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const revisoes = carregarAssinaturas();
  const indice = [];
  for (const y of [2026, 2027]) {
    const dias = ano(y, revisoes);
    indice.push(...dias);
    gravar(y + '.json', dias);
    gravar('pendencias-' + y + '.json', pendencias(dias));
  }
  gravar('indice.csv', indiceCSV(indice));
}
