import { consultarData } from '../../scripts/liturgia/lecionario.mjs';
import { ANO_MINIMO } from '../../scripts/liturgia/calendario.mjs';
import { CANONICAL_BOOK_CATALOG } from '../data/catalog.js';
import { capitulosDoBloco, dataLocal, dataValida, lerBloco, prepararCapitulo, urlCapitulo } from '../utils/liturgia.js';
import { criarCalendario } from './calendario-liturgia.js';

const livros = new Map(CANONICAL_BOOK_CATALOG.map(l => [l.id, l.tituloIndice]));
const porId = id => document.getElementById(id);
const missa = porId('missa');
const leituras = porId('leituras');
const atalhos = porId('atalhos');
const estado = porId('estado');

// As leituras continuam no mesmo documento. O destaque acompanha a seção
// que alcança a barra, inclusive ao usar Voltar ou rolar sem tocar nos links.
let alturaBarra = 0;
let origemRolagem = 0;
let animacao = 0;

function cancelarRolagem() {
  if (!animacao) return;
  cancelAnimationFrame(animacao);
  animacao = 0;
  origemRolagem = window.scrollY;
}
for (const evento of ['wheel', 'pointerdown', 'touchstart', 'keydown', 'popstate']) {
  window.addEventListener(evento, cancelarRolagem, { passive: true });
}

function irParaLeitura(secao) {
  cancelarRolagem();
  atalhos.classList.remove('recolhida');
  secao.focus({ preventScroll: true });
  const inicio = window.scrollY;
  const limite = document.documentElement.scrollHeight - innerHeight;
  const destino = Math.max(0, Math.min(limite, inicio + secao.getBoundingClientRect().top - alturaBarra));
  const distancia = destino - inicio;
  if (matchMedia('(prefers-reduced-motion: reduce)').matches || Math.abs(distancia) < 2) {
    window.scrollTo(0, destino);
    origemRolagem = window.scrollY;
    return;
  }
  const duracao = Math.min(650, 280 + Math.abs(distancia) * .12);
  const partida = performance.now();
  function mover(agora) {
    const t = Math.max(0, Math.min(1, (agora - partida) / duracao));
    window.scrollTo(0, inicio + distancia * (1 - Math.cos(Math.PI * t)) / 2);
    if (t < 1) animacao = requestAnimationFrame(mover);
    else cancelarRolagem();
  }
  animacao = requestAnimationFrame(mover);
}

function acompanharRolagem() {
  if (!alturaBarra || animacao) return marcarLeitura();
  const y = Math.max(0, Math.min(window.scrollY, document.documentElement.scrollHeight - innerHeight));
  if (leituras.getBoundingClientRect().top > alturaBarra || y < origemRolagem - 5) {
    atalhos.classList.remove('recolhida');
    origemRolagem = y;
  } else if (y > origemRolagem + 12) {
    atalhos.classList.add('recolhida');
    origemRolagem = y;
  }
  marcarLeitura();
}
atalhos.addEventListener('click', event => {
  const link = event.target.closest('a');
  if (!link || event.button || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
  event.preventDefault();
  if (location.hash !== link.hash) history.pushState(null, '', link.hash);
  irParaLeitura(porId(link.hash.slice(1)));
});
atalhos.addEventListener('focusin', () => atalhos.classList.remove('recolhida'));
window.addEventListener('hashchange', () => atalhos.classList.remove('recolhida'));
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
  if (!alturaBarra) atalhos.classList.remove('recolhida');
  marcarLeitura();
}
new ResizeObserver(medirBarra).observe(atalhos);
window.addEventListener('resize', medirBarra);
window.addEventListener('scroll', acompanharRolagem, { passive: true });

let indice;
let data;
let consulta;
const atualizarCalendario = criarCalendario(nova => {
  if (!nova || nova === data) return;
  const url = new URL(location.href);
  if (nova === dataLocal()) url.searchParams.delete('data');
  else url.searchParams.set('data', nova);
  url.searchParams.delete('celebracao');
  url.hash = '';
  history.pushState(null, '', url);
  abrirDia();
});

function conferirData() {
  const outra = dataLocal() !== data;
  const explicita = new URLSearchParams(location.search).has('data');
  porId('novo-dia').hidden = !outra || explicita;
}
window.addEventListener('popstate', () => {
  if (location.search !== consulta) abrirDia();
});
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
  cancelarRolagem();
  const blocos = dia.formularios[missa.value];
  const nomes = blocos.map(b => tituloLeitura(b, dia));
  const longas = blocos.length > 5;
  leituras.replaceChildren();
  atalhos.replaceChildren();
  atalhos.classList.remove('recolhida');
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
    if (dia.data !== data || blocos !== dia.formularios[missa.value]) return;
    estado.textContent = '';
    if (location.hash.startsWith('#leitura-')) {
      cancelarRolagem();
      porId(location.hash.slice(1))?.scrollIntoView({ behavior: 'instant' });
      origemRolagem = window.scrollY;
    }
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
  try {
    indice = await json('/liturgia/indice.json');
  } catch {
    estado.textContent = navigator.onLine ? 'Não foi possível consultar o calendário desta data. ' :
      'O calendário não está disponível neste aparelho. Conecte-se à internet. ';
    const repetir = elemento('button', 'Tentar novamente');
    repetir.onclick = iniciar;
    estado.append(repetir);
    return;
  }
  abrirDia();
}

const celebracoes = porId('outras-celebracoes');
const painel = porId('escolha-liturgia');
porId('fechar-escolha').onclick = () => painel.close();
painel.onclick = event => { if (event.target === painel) painel.close(); };

function abrirEscolha(titulo, opcoes) {
  porId('titulo-escolha').textContent = titulo;
  porId('opcoes-liturgia').replaceChildren(...opcoes);
  painel.showModal();
  painel.scrollTop = 0;
}

function mostrarCelebracoes(dia) {
  const memoria = porId('memoria');
  if (dia.memoriaEmRevisao) {
    memoria.textContent = dia.memoriaEmRevisao + ' · Grau da celebração em confirmação.';
    memoria.hidden = false;
  }
  if (!dia.opcoes) return;
  const notas = [];
  if (dia.somenteConsulta) notas.push('Para consulta');
  else if (dia.ambito) notas.push(dia.ambito);
  else if (dia.grau === 'facultativa') notas.push('Memória facultativa');
  if (dia.selecao) notas.push(dia.selecao);
  memoria.textContent = notas.join(' · ');
  if (dia.somenteConsulta || dia.selecao) {
    const fonte = elemento('a', 'Fonte das leituras ↗');
    fonte.href = dia.fonteModelo;
    memoria.append(' · ', fonte);
  }
  memoria.hidden = !notas.length;
  celebracoes.hidden = false;
  celebracoes.onclick = () => abrirEscolha('Celebrações', dia.opcoes.map(opcao => {
    const link = elemento('a');
    const nome = elemento('span', opcao.titulo);
    const detalhe = [opcao.somenteConsulta && 'Para consulta', opcao.ambito].filter(Boolean).join(' · ');
    if (detalhe) nome.append(elemento('small', detalhe));
    link.append(nome);
    if (opcao.id === dia.id) link.setAttribute('aria-current', 'true');
    const url = new URL(location.pathname, location.origin);
    url.searchParams.set('data', data);
    url.searchParams.set('celebracao', opcao.id);
    link.href = url.href;
    link.onclick = event => {
      if (event.button || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      painel.close();
      if (opcao.id === dia.id) return;
      history.pushState(null, '', url);
      abrirDia();
      celebracoes.focus();
    };
    return link;
  }));
}

function mostrarMissas(dia, quinta) {
  const formularios = Object.keys(dia.formularios);
  if (formularios.length < 2) return;
  const rotulos = {
    dia: quinta ? 'Missa da Ceia do Senhor' : 'Missa do dia', crisma: 'Missa do Crisma',
    vigilia: 'Missa da vigília', noite: 'Missa da noite', aurora: 'Missa da aurora',
    procissao: 'Procissão de Ramos',
  };
  missa.hidden = false;
  missa.textContent = rotulos.dia;
  const titulo = formularios.includes('procissao') ? 'Celebrações do dia' : 'Missas do dia';
  missa.onclick = () => abrirEscolha(titulo, formularios.map(id => {
    const botao = elemento('button', rotulos[id]);
    botao.type = 'button';
    if (id === missa.value) botao.setAttribute('aria-current', 'true');
    botao.onclick = () => {
      painel.close();
      if (id === missa.value) return;
      missa.value = id;
      missa.textContent = rotulos[id];
      history.replaceState(null, '', location.pathname + location.search);
      exibir(dia);
    };
    return botao;
  }));
}

function abrirDia() {
  const url = new URL(location.href);
  const pedido = url.searchParams.get('data') ?? dataLocal();
  const valida = dataValida(pedido);
  data = valida ? pedido : dataLocal();
  const avisos = porId('avisos');
  avisos.replaceChildren();
  painel.close();
  celebracoes.hidden = true;
  porId('memoria').hidden = true;
  missa.hidden = true;
  missa.value = 'dia';
  if (!valida && indice) {
    const motivo = Number(pedido.slice(0, 4)) < ANO_MINIMO && /^\d{4}-/.test(pedido) ?
      'O calendário começa em 1º de janeiro de ' + ANO_MINIMO + '.' : 'Data inválida.';
    avisos.append(elemento('p', motivo + ' Exibindo as leituras de hoje.', 'lit-aviso'));
    url.search = '';
    url.hash = '';
    history.replaceState(null, '', url);
  }
  consulta = location.search;
  conferirData();
  if (!indice) {
    atualizarCalendario(data);
    return;
  }
  let dia;
  try {
    const escolha = url.searchParams.get('celebracao');
    dia = consultarData(data, indice);
    if (escolha && dia.opcoes?.some(o => o.id === escolha)) {
      dia = consultarData(data, indice, { celebracao: escolha });
    } else if (escolha) {
      avisos.append(elemento('p', 'A celebração escolhida não está disponível nesta data. Exibindo a celebração do dia.', 'lit-aviso'));
      url.searchParams.delete('celebracao');
      history.replaceState(null, '', url);
      consulta = location.search;
    }
  } catch {
    atualizarCalendario(data);
    porId('celebracao').textContent = '';
    leituras.replaceChildren();
    atalhos.replaceChildren();
    atalhos.classList.remove('segmented-nav');
    estado.textContent = 'As leituras desta data não estão disponíveis. Escolha outro dia.';
    return;
  }
  // A barra identifica o ano dominical. O lecionário já aplicou o ciclo ferial.
  atualizarCalendario(data, dia.anoDominical);
  const quinta = dia.chave === 'quaresma.6.4';
  // O ano já aparece no título da página e a missa da Quinta-feira Santa fica no seletor.
  porId('celebracao').textContent = quinta ? 'Quinta-feira Santa' : dia.titulo.replace(/ — Ano [ABC]$/, '');
  mostrarCelebracoes(dia);
  mostrarMissas(dia, quinta);
  if (dia.conferenciaBrasilPendente) {
    porId('avisos').append(elemento('p', 'Leituras provisórias. Falta confirmar esta seleção no Lecionário brasileiro.', 'lit-aviso'));
  }
  if (dia.previsaoTransferencia) porId('avisos').append(elemento('p', dia.previsaoTransferencia, 'lit-aviso'));
  exibir(dia);
}

abrirDia();
iniciar();
