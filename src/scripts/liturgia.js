import { consultarData } from '../../scripts/liturgia/lecionario.mjs';
import { ANO_MINIMO } from '../../scripts/liturgia/calendario.mjs';
import { CANONICAL_BOOK_CATALOG } from '../data/catalog.js';
import { capitulosDoBloco, dataLocal, dataValida, deslocarData, lerBloco, prepararCapitulo, tituloCelebracao, urlCapitulo } from '../utils/liturgia.js';
import { criarCalendario } from './calendario-liturgia.js';
import { bindPageSwipe, showPageTurn } from './chapter-swipe.js';
import { shareLink } from './share-link.js';
import { showLoading, skeleton } from './loading.js';
import { registrar } from './estatisticas.js';
import { acompanharSecoes, nomeSecao } from './uso-liturgia.js';

const livros = new Map(CANONICAL_BOOK_CATALOG.map(l => [l.id, l.tituloIndice]));
const porId = id => document.getElementById(id);
const missa = porId('missa');
const leituras = porId('leituras');
const atalhos = porId('atalhos');
const abas = porId('abas-liturgia');
const escolherLeitura = porId('escolher-leitura');
const estado = porId('estado');
const compartilhar = porId('compartilhar-liturgia');

// As leituras continuam no mesmo documento. O destaque acompanha a seção
// que alcança a barra, inclusive ao usar Voltar ou rolar sem tocar nos links.
let alturaBarra = 0;
let origemRolagem = 0;
let animacao = 0;
const secoesMedidas = new WeakMap();
const medir = import.meta.env.PROD && location.origin === 'https://bibliatraduzida.com'
  ? acompanharSecoes(leituras, abas, secoesMedidas, () => animacao, registrar) : null;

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
function seguirLeitura(event) {
  const link = event.target.closest('a');
  if (!link || event.button || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
  event.preventDefault();
  const origem = painel.open ? 'lista' : 'abas';
  registrar('acao_recurso', 'leituras', 'escolher', origem);
  medir?.selecionar(porId(link.hash.slice(1)), origem);
  painel.close();
  if (location.hash !== link.hash) history.pushState(null, '', link.hash);
  irParaLeitura(porId(link.hash.slice(1)));
}
abas.addEventListener('click', seguirLeitura);
atalhos.addEventListener('focusin', () => atalhos.classList.remove('recolhida'));
window.addEventListener('hashchange', () => atalhos.classList.remove('recolhida'));
function marcarLeitura() {
  if (atalhos.hidden) return;
  const secoes = Array.from(leituras.children);
  const topo = atalhos.classList.contains('recolhida') ? 0 : alturaBarra;
  const fim = window.scrollY > 0 && window.scrollY + innerHeight >= document.documentElement.scrollHeight - 1;
  const indice = fim ? secoes.length - 1 : secoes.findLastIndex(secao => secao.getBoundingClientRect().top <= topo + 1);
  const atual = abas.children[Math.max(0, indice)];
  const anterior = abas.querySelector('[aria-current]');
  if (atual === anterior) return;
  anterior?.removeAttribute('aria-current');
  atual.setAttribute('aria-current', 'location');
}

function medirBarra() {
  // A mesma regra do Android protege os nomes quando a fonte é ampliada.
  const quantidade = abas.childElementCount;
  if (quantidade) {
    const fonte = parseFloat(getComputedStyle(abas.firstElementChild).fontSize);
    abas.hidden = quantidade > 5 || atalhos.clientWidth < fonte * quantidade * 5.7;
    escolherLeitura.hidden = !abas.hidden;
  }
  const estilo = getComputedStyle(atalhos);
  alturaBarra = estilo.position === 'sticky' ? atalhos.offsetHeight + parseFloat(estilo.top) : 0;
  document.documentElement.style.scrollPaddingTop = alturaBarra + 'px';
  if (!alturaBarra) atalhos.classList.remove('recolhida');
  marcarLeitura();
}
new ResizeObserver(() => requestAnimationFrame(medirBarra)).observe(atalhos);
window.addEventListener('resize', medirBarra);
window.addEventListener('scroll', acompanharRolagem, { passive: true });

let indice;
let data;
let consulta;
const definirDia = criarCalendario(nova => {
  if (!nova || nova === data) return;
  const url = new URL(location.href);
  if (nova === dataLocal()) url.searchParams.delete('data');
  else url.searchParams.set('data', nova);
  url.searchParams.delete('celebracao');
  url.hash = '';
  history.pushState(null, '', url);
  window.scrollTo({ top: 0, behavior: 'instant' });
  abrirDia();
});

// A data adota o estilo do nome do livro se couber inteira entre as setas.
const rotuloData = porId('data-local');
function ajustarData() {
  rotuloData.classList.add('lit-maiusculas');
  for (const espaco of [2, 1, .5, 0]) {
    rotuloData.style.setProperty('--espaco-data', espaco / 14 + 'em');
    if (rotuloData.scrollWidth <= rotuloData.clientWidth) return;
  }
  rotuloData.classList.remove('lit-maiusculas');
}
function atualizarCalendario(data, ciclo) {
  definirDia(data, ciclo);
  ajustarData();
}
new ResizeObserver(() => requestAnimationFrame(ajustarData)).observe(rotuloData);
document.fonts.ready.then(ajustarData);

function conferirData() {
  const outra = dataLocal() !== data;
  const explicita = new URLSearchParams(location.search).has('data');
  porId('novo-dia').hidden = !outra || explicita;
}
window.addEventListener('popstate', () => {
  if (location.search !== consulta) {
    registrar('navegacao', 'liturgia', 'restaurar', 'historico');
    abrirDia();
  }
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

bindPageSwipe(document.querySelector('.liturgia'), {
  area: '#leituras',
  links: { prev: porId('dia-anterior'), next: porId('dia-seguinte') },
  show(_, anterior) {
    // A prévia não muda a consulta nem cria uma segunda cópia dos IDs das notas.
    const vizinha = deslocarData(data, anterior ? -1 : 1);
    const rotulo = new Date(vizinha).toLocaleDateString('pt-BR', { dateStyle: 'full', timeZone: 'UTC' });
    const previa = elemento('div', '', 'liturgia lit-previa');
    const cabecalho = elemento('header');
    cabecalho.append(elemento('p', rotulo.replace('-feira', '')));
    previa.append(cabecalho);
    try {
      const dia = consultarData(vizinha, indice);
      cabecalho.append(elemento('h2', tituloCelebracao(dia), 'reading-title'));
      const bloco = dia.formularios.dia[0];
      const secao = elemento('section');
      const corpo = elemento('div');
      secao.append(elemento('h3', tituloLeitura(bloco, dia)), elemento('p', bloco.referencia, 'lit-referencia'));
      previa.append(secao);
      preencher(corpo, bloco, livros.get(bloco.livro), capitulosDoBloco(bloco).size > 1).then(() => {
        corpo.querySelectorAll('.fn-popup').forEach(el => el.remove());
        corpo.querySelectorAll('[id]').forEach(el => el.removeAttribute('id'));
        secao.append(corpo);
      });
    } catch {
      // Mesmo sem a leitura, é possível navegar até a data.
    }
    return showPageTurn(anterior, previa, '.lit-topo, main.liturgia');
  },
  open(botao) { botao.click(); },
});

function linkCapitulo(livro, numero, versiculo, titulo = '') {
  const capitulo = livros.get(livro) + ' ' + numero;
  const link = elemento('a', titulo || capitulo, 'lit-capitulo');
  link.append(porId('seta-capitulo').content.cloneNode(true));
  link.href = urlCapitulo(livro, numero) + (versiculo ? '?v=' + versiculo : '');
  link.setAttribute('aria-label', (titulo ? titulo + '. ' : '') + 'Abrir ' + capitulo + ' na Bíblia');
  return link;
}

async function preencher(corpo, bloco, nome, varios) {
  if (bloco.versiculos.length) {
    corpo.setAttribute('aria-busy', 'true');
    corpo.replaceChildren(skeleton(Math.min(7, bloco.versiculos.length + 2)));
  }
  const linhas = await lerBloco(bloco, carregar);
  corpo.replaceChildren();
  for (const linha of linhas) {
    const { capitulo, versiculo, erro } = linha;
    if (varios && linha.novoCapitulo) {
      const subtitulo = elemento('h4');
      subtitulo.append(linkCapitulo(bloco.livro, capitulo, versiculo));
      corpo.append(subtitulo);
    }
    if (erro === 'acesso') {
      if (linha.novoCapitulo) {
        const mensagem = navigator.onLine ? 'Não foi possível carregar este capítulo.' :
          'Este capítulo ainda não está salvo no aparelho.';
        const caixa = elemento('div', mensagem + ' ', 'lit-aviso');
        const repetir = elemento('button', 'Tentar novamente');
        repetir.onclick = async () => {
          repetir.disabled = true;
          registrar('acao_recurso', 'liturgia', 'tentar_novamente', 'leituras');
          const ok = await preencher(corpo, bloco, nome, varios);
          if (corpo.isConnected) registrarCarga(ok, 'repetir');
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
  corpo.removeAttribute('aria-busy');
  return !linhas.some(linha => linha.erro);
}

function registrarCarga(ok, origem) {
  if (ok) registrar('resultado_fluxo', 'liturgia', 'sucesso', origem);
  else registrar('erro_fluxo', 'liturgia', navigator.onLine ? 'falha' : 'sem_rede', origem);
}

function exibir(dia) {
  cancelarRolagem();
  const blocos = dia.formularios[missa.value];
  const nomes = blocos.map(b => tituloLeitura(b, dia));
  leituras.replaceChildren();
  abas.replaceChildren();
  atalhos.hidden = false;
  atalhos.classList.remove('recolhida');
  escolherLeitura.textContent = 'Ir para uma das ' + blocos.length + ' leituras';
  escolherLeitura.onclick = () => abrirEscolha('leituras', escolherLeitura.textContent, Array.from(abas.children, (aba, i) => {
    const opcao = aba.cloneNode(false);
    const nome = elemento('span', nomes[i]);
    nome.append(elemento('small', leituras.children[i].querySelector('.lit-referencia').textContent));
    opcao.append(nome);
    opcao.onclick = seguirLeitura;
    return opcao;
  }));
  const tarefas = blocos.map((bloco, i) => {
    const secao = elemento('section');
    secao.id = 'leitura-' + bloco.ordem;
    secoesMedidas.set(secao, nomeSecao(nomes[i]));
    secao.tabIndex = -1;
    const { livro, referencia, refrao } = bloco;
    const citacao = refrao ? referencia.replace(refrao, '').trim() : referencia;
    const atalho = elemento('a', nomes[i].replace(' responsorial', ''));
    atalho.href = '#' + secao.id;
    atalho.style.flexGrow = Math.max(6, atalho.textContent.length);
    abas.append(atalho);

    const nome = livros.get(livro);
    const capitulos = capitulosDoBloco(bloco);
    const ref = elemento('p', '', 'lit-referencia');
    if (capitulos.size === 1 && bloco.versiculos.length) {
      const [numero, v] = capitulos.entries().next().value;
      ref.append(linkCapitulo(livro, numero, v, citacao));
    } else ref.textContent = citacao;
    secao.append(elemento('h3', nomes[i]), ref);
    if (refrao) secao.append(elemento('p', refrao, 'lit-refrao'));
    if (bloco.avisos.length) secao.append(aviso(bloco));

    // Uma correspondência pendente pode remeter a outro capítulo em 1950.
    for (const [numero, v] of capitulos) {
      if (v === null) secao.append(linkCapitulo(livro, numero, v));
    }
    const corpo = elemento('div');
    corpo.tabIndex = -1;
    secao.append(corpo);
    leituras.append(secao);
    return preencher(corpo, bloco, nome, capitulos.size > 1);
  });
  medirBarra();
  showLoading(estado, 'Carregando leituras…');
  const primeira = leituras.firstElementChild;
  Promise.all(tarefas).then(resultados => {
    if (dia.data !== data || blocos !== dia.formularios[missa.value] || primeira !== leituras.firstElementChild) return;
    // Uma medição por conjunto efetivamente mostrado, sem contar prévias do gesto.
    registrarCarga(resultados.every(Boolean), 'acervo');
    estado.textContent = '';
    if (location.hash.startsWith('#leitura-')) {
      cancelarRolagem();
      porId(location.hash.slice(1))?.scrollIntoView({ behavior: 'instant' });
      origemRolagem = window.scrollY;
    }
    medir?.agendar();
  });
}

async function iniciar() {
  showLoading(estado, 'Consultando o calendário…', 10);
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
    registrar('erro_fluxo', 'calendario', navigator.onLine ? 'falha' : 'sem_rede', 'liturgia');
    estado.textContent = navigator.onLine ? 'Não foi possível consultar o calendário desta data. ' :
      'O calendário não está disponível neste aparelho. Conecte-se à internet. ';
    const repetir = elemento('button', 'Tentar novamente');
    repetir.onclick = () => {
      registrar('acao_recurso', 'calendario', 'tentar_novamente', 'liturgia');
      iniciar();
    };
    estado.append(repetir);
    return;
  }
  abrirDia();
}

const celebracoes = porId('outras-celebracoes');
const painel = porId('escolha-liturgia');
porId('fechar-escolha').onclick = () => painel.close();
painel.onclick = event => { if (event.target === painel) painel.close(); };

function abrirEscolha(recurso, titulo, opcoes) {
  porId('titulo-escolha').textContent = titulo;
  porId('opcoes-liturgia').replaceChildren(...opcoes);
  painel.showModal();
  registrar('painel_aberto', recurso, 'exibido', 'liturgia');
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
    memoria.append(fonte);
  }
  memoria.hidden = !notas.length;
  celebracoes.hidden = false;
  celebracoes.onclick = () => abrirEscolha('celebracao', 'Celebrações', dia.opcoes.map(opcao => {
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
      registrar('acao_recurso', 'celebracao', 'escolher', 'liturgia');
      history.pushState(null, '', url);
      abrirDia();
      celebracoes.focus();
    };
    return link;
  }));
}

function mostrarMissas(dia, quinta) {
  const rotulos = {
    dia: quinta ? 'Missa da Ceia do Senhor' : 'Missa do dia',
    vigilia: 'Missa da vigília', noite: 'Missa da noite', aurora: 'Missa da aurora',
    crisma: 'Missa do Crisma', procissao: 'Procissão de Ramos',
  };
  const formularios = Object.keys(rotulos).filter(id => dia.formularios[id]);
  if (formularios.length < 2) return;
  missa.hidden = false;
  missa.textContent = rotulos.dia;
  const titulo = formularios.includes('procissao') ? 'Celebrações do dia' : 'Missas do dia';
  missa.onclick = () => abrirEscolha('missa', titulo, formularios.map(id => {
    const botao = elemento('button', rotulos[id]);
    botao.type = 'button';
    if (id === missa.value) botao.setAttribute('aria-current', 'true');
    botao.onclick = () => {
      painel.close();
      if (id === missa.value) return;
      registrar('acao_recurso', 'missa', 'escolher', 'liturgia');
      missa.value = id;
      missa.textContent = rotulos[id];
      history.replaceState(null, '', location.pathname + location.search);
      exibir(dia);
    };
    return botao;
  }));
}

function compartilharDia(dia) {
  // Mesmo em /liturgia/ sem consulta, o link deve continuar abrindo este dia.
  const destino = new URL('/liturgia/', location.origin);
  destino.searchParams.set('data', dia.data);
  if (dia.opcoes) destino.searchParams.set('celebracao', dia.id);
  shareLink(dia.titulo, destino.href, 'liturgia');
}

function abrirDia() {
  const url = new URL(location.href);
  const pedido = url.searchParams.get('data') ?? dataLocal();
  const valida = dataValida(pedido);
  data = valida ? pedido : dataLocal();
  const avisos = porId('avisos');
  avisos.replaceChildren();
  painel.close();
  compartilhar.hidden = true;
  celebracoes.hidden = true;
  porId('memoria').hidden = true;
  missa.hidden = true;
  missa.value = 'dia';
  if (!valida && indice) {
    registrar('erro_fluxo', 'calendario', 'data_invalida', 'link');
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
      registrar('erro_fluxo', 'celebracao', 'indisponivel', 'link');
      avisos.append(elemento('p', 'A celebração escolhida não está disponível nesta data. Exibindo a celebração do dia.', 'lit-aviso'));
      url.searchParams.delete('celebracao');
      history.replaceState(null, '', url);
      consulta = location.search;
    }
  } catch {
    registrar('erro_fluxo', 'liturgia', 'indisponivel', 'calendario');
    atualizarCalendario(data);
    porId('celebracao').textContent = '';
    leituras.replaceChildren();
    atalhos.hidden = true;
    abas.replaceChildren();
    estado.textContent = 'As leituras desta data não estão disponíveis. Escolha outro dia.';
    return;
  }
  // A barra identifica o ano dominical. O lecionário já aplicou o ciclo ferial.
  atualizarCalendario(data, dia.anoDominical);
  const quinta = dia.chave === 'quaresma.6.4';
  // O ano já aparece no título da página e a missa da Quinta-feira Santa fica no seletor.
  porId('celebracao').textContent = tituloCelebracao(dia);
  compartilhar.hidden = false;
  compartilhar.onclick = () => compartilharDia(dia);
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
