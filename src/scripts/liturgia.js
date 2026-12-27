import { consultarData } from '../../scripts/liturgia/lecionario.mjs';
import { CANONICAL_BOOK_CATALOG } from '../data/catalog.js';
import { capitulosDoBloco, dataLocal, lerBloco, prepararCapitulo, urlCapitulo } from '../utils/liturgia.js';

const livros = new Map(CANONICAL_BOOK_CATALOG.map(l => [l.id, l.tituloIndice]));
const porId = id => document.getElementById(id);
const missa = porId('missa');
const leituras = porId('leituras');
const atalhos = porId('atalhos');
const estado = porId('estado');

// As leituras continuam no mesmo documento. O destaque acompanha a seção
// que alcança a barra, inclusive ao usar Voltar ou rolar sem tocar nos links.
let alturaBarra = 0;
function marcarLeitura() {
  if (!atalhos.classList.contains('segmented-nav')) return;
  const secoes = Array.from(leituras.children);
  const indice = secoes.findLastIndex(secao => secao.getBoundingClientRect().top <= alturaBarra + 1);
  const atual = atalhos.children[Math.max(0, indice)];
  const anterior = atalhos.querySelector('[aria-current]');
  if (atual === anterior) return;
  anterior?.removeAttribute('aria-current');
  atual.setAttribute('aria-current', 'location');
}

function medirBarra() {
  const estilo = getComputedStyle(atalhos);
  alturaBarra = estilo.position === 'sticky' ? atalhos.offsetHeight + parseFloat(estilo.top) : 0;
  document.documentElement.style.scrollPaddingTop = alturaBarra + 'px';
  marcarLeitura();
}
new ResizeObserver(medirBarra).observe(atalhos);
window.addEventListener('resize', medirBarra);
window.addEventListener('scroll', marcarLeitura, { passive: true });

const agora = new Date();
const data = dataLocal(agora);
const dataExtenso = agora.toLocaleDateString('pt-BR', { dateStyle: 'full' });
porId('data-local').dateTime = data;
porId('data-local').textContent = dataExtenso;

function conferirData() {
  porId('novo-dia').hidden = dataLocal() === data;
}
window.addEventListener('pageshow', conferirData);
document.addEventListener('visibilitychange', conferirData);
setInterval(conferirData, 60000);

function elemento(tag, texto, classe) {
  const el = document.createElement(tag);
  if (texto) el.textContent = texto;
  if (classe) el.className = classe;
  return el;
}

async function json(url) {
  const resposta = await fetch(url);
  if (!resposta.ok) throw new Error(url);
  return resposta.json();
}

const pedidos = new Map();
// O leitor offline também precisa do catálogo e do índice do livro para
// abrir o capítulo inteiro a partir do JSON que a liturgia já consultou.
const indices = new Set();
function guardarIndice(url) {
  if (indices.has(url)) return;
  indices.add(url);
  fetch(url).then(resposta => {
    if (!resposta.ok) indices.delete(url);
  }).catch(() => indices.delete(url));
}

function carregar(livro, numero) {
  if (navigator.serviceWorker?.controller) {
    guardarIndice('/edicoes/index.json');
    guardarIndice(`/edicoes/figueiredo/${livro}/index.json`);
  }
  const url = `/edicoes/figueiredo/${livro}/${numero}.json`;
  if (!pedidos.has(url)) {
    pedidos.set(url, json(url).then(prepararCapitulo).catch(() => {
      pedidos.delete(url);
      return null;
    }));
  }
  return pedidos.get(url);
}

function aviso(bloco) {
  const tipos = {
    pendente: 'Correspondência em revisão',
    ampliado: 'Trecho ampliado em 1950',
    parcial: 'Trecho com lacuna em 1950',
  };
  const caixa = elemento('aside', '', 'lit-aviso');
  caixa.append(elemento('strong', tipos[bloco.estado]));
  if (!bloco.lacunas?.length) {
    for (const texto of bloco.avisos) caixa.append(elemento('p', texto));
  }
  for (const lacuna of bloco.lacunas || []) {
    caixa.append(elemento('p', lacuna.origem + ' — ' + lacuna.problema));
    caixa.append(elemento('small', 'Em 1950 · ' + livros.get(bloco.livro) + ' ' + lacuna.contexto1950));
  }
  if (bloco.lacunas) {
    const detalhes = elemento('details');
    detalhes.append(elemento('summary', 'Detalhes da revisão'));
    for (const texto of bloco.avisos) detalhes.append(elemento('p', texto));
    caixa.append(detalhes);
    const link = elemento('a', 'Consultar a liturgia da CNBB ↗');
    link.href = 'https://liturgiadiaria.edicoescnbb.com.br/';
    caixa.append(link);
  }
  return caixa;
}

function tituloLeitura(bloco, dia) {
  if (bloco.tipo === 'Salmo') return bloco.livro === 'salmos' ? 'Salmo responsorial' : 'Cântico';
  if (dia.chave === 'quaresma.6.6') {
    if (bloco.tipo === '1ª leitura') return Math.ceil(bloco.ordem / 2) + 'ª leitura';
    if (bloco.tipo === '2ª leitura') return 'Epístola';
  }
  return bloco.tipo;
}

async function preencher(corpo, bloco, nome, varios) {
  const linhas = await lerBloco(bloco, carregar);
  corpo.replaceChildren();
  for (const linha of linhas) {
    const { capitulo, versiculo, erro } = linha;
    if (varios && linha.novoCapitulo) corpo.append(elemento('h4', nome + ' ' + capitulo));
    if (erro === 'acesso') {
      if (linha.novoCapitulo) {
        const mensagem = navigator.onLine ? 'Não foi possível carregar este capítulo.' :
          'Este capítulo ainda não está salvo no aparelho.';
        const caixa = elemento('div', mensagem + ' ', 'lit-aviso');
        const repetir = elemento('button', 'Tentar novamente');
        repetir.onclick = async () => {
          repetir.disabled = true;
          await preencher(corpo, bloco, nome, varios);
          corpo.focus({ preventScroll: true });
        };
        caixa.append(repetir);
        corpo.append(caixa);
      }
      continue;
    }
    if (linha.salto) {
      const salto = elemento('p', '…', 'lit-salto');
      salto.append(elemento('span', 'Trecho omitido', 'visually-hidden'));
      corpo.append(salto);
    }
    if (erro === 'revisao') {
      corpo.append(elemento('p', `${nome} ${capitulo},${versiculo} — Não foi possível confirmar o trecho nesta versão. Atualize os textos e recarregue a página.`, 'lit-aviso'));
      continue;
    }
    const p = elemento('p', '', 'verse');
    if (linha.novaEstrofe) p.classList.add('lit-estrofe');
    p.innerHTML = linha.html;
    corpo.append(p);
  }
}

function exibir(dia) {
  const blocos = dia.formularios[missa.value || 'dia'];
  const nomes = blocos.map(b => tituloLeitura(b, dia));
  const longas = blocos.length > 5;
  leituras.replaceChildren();
  atalhos.replaceChildren();
  atalhos.classList.toggle('segmented-nav', !longas);
  const lista = longas ? elemento('details') : atalhos;
  if (longas) {
    lista.append(elemento('summary', 'Ir para uma das ' + blocos.length + ' leituras'));
    atalhos.append(lista);
  }
  const tarefas = blocos.map((bloco, i) => {
    const secao = elemento('section');
    secao.id = 'leitura-' + bloco.ordem;
    secao.tabIndex = -1;
    const { livro, referencia, refrao } = bloco;
    const citacao = refrao ? referencia.replace(refrao, '').trim() : referencia;
    const atalho = elemento('a', longas ? nomes[i] + ' · ' + citacao : nomes[i].replace(' responsorial', ''));
    atalho.href = '#' + secao.id;
    if (longas) atalho.onclick = () => { lista.open = false; };
    lista.append(atalho);

    const nome = livros.get(livro);
    secao.append(elemento('h3', nomes[i]), elemento('p', citacao, 'lit-referencia'));
    if (refrao) secao.append(elemento('p', refrao, 'lit-refrao'));
    if (bloco.avisos.length) secao.append(aviso(bloco));

    const capitulos = capitulosDoBloco(bloco);
    const corpo = elemento('div', bloco.versiculos.length ? 'Carregando…' : '');
    corpo.tabIndex = -1;
    secao.append(corpo);
    for (const [numero, v] of capitulos) {
      const link = elemento('a', `Abrir capítulo · ${nome} ${numero} →`, 'lit-capitulo');
      link.href = urlCapitulo(livro, numero) + (v ? '?v=' + v : '');
      secao.append(link);
    }
    leituras.append(secao);
    return preencher(corpo, bloco, nome, capitulos.size > 1);
  });
  medirBarra();
  estado.textContent = 'Carregando leituras…';
  Promise.all(tarefas).then(() => {
    if (blocos !== dia.formularios[missa.value || 'dia']) return;
    estado.textContent = '';
    if (location.hash.startsWith('#leitura-')) porId(location.hash.slice(1))?.scrollIntoView();
  });
}

async function iniciar() {
  estado.textContent = 'Consultando o calendário…';
  // No primeiro acesso direto, dê tempo ao serviço para assumir a página
  // antes de buscar o índice e os textos. A leitura dispensa a instalação.
  if (import.meta.env.PROD && navigator.serviceWorker && !navigator.serviceWorker.controller) {
    await new Promise(resolve => {
      navigator.serviceWorker.addEventListener('controllerchange', resolve, { once: true });
      setTimeout(resolve, 3000);
    });
  }
  let dia;
  try {
    dia = consultarData(data, await json('/liturgia/indice.json'));
  } catch {
    estado.textContent = navigator.onLine ? 'Não foi possível consultar o calendário desta data. ' :
      'O calendário não está disponível neste aparelho. Conecte-se à internet. ';
    const repetir = elemento('button', 'Tentar novamente');
    repetir.onclick = iniciar;
    estado.append(repetir);
    return;
  }
  const ciclo = dia.ciclo || dia.anoDominical;
  porId('data-local').textContent += ' · Ano\u00a0' + ciclo;
  const quinta = dia.chave === 'quaresma.6.4';
  // O ano já acompanha a data e a missa da Quinta-feira Santa fica no seletor.
  porId('celebracao').textContent = quinta ? 'Quinta-feira Santa' : dia.titulo.replace(/ — Ano [ABC]$/, '');
  if (dia.conferenciaBrasilPendente) {
    porId('avisos').append(elemento('p', 'Leituras provisórias. Falta confirmar esta seleção no Lecionário brasileiro.', 'lit-aviso'));
  }
  if (dia.previsaoTransferencia) porId('avisos').append(elemento('p', dia.previsaoTransferencia, 'lit-aviso'));
  const formularios = Object.keys(dia.formularios);
  if (formularios.length > 1) {
    const rotulos = {
      dia: quinta ? 'Missa da Ceia do Senhor' : 'Missa do dia', crisma: 'Missa do Crisma',
      vigilia: 'Missa da vigília', noite: 'Missa da noite', aurora: 'Missa da aurora',
      procissao: 'Procissão de Ramos',
    };
    for (const id of formularios) missa.add(new Option(rotulos[id], id));
    missa.value = 'dia';
    missa.hidden = false;
    missa.onchange = () => {
      history.replaceState(null, '', location.pathname);
      exibir(dia);
    };
  }
  exibir(dia);
}

iniciar();
