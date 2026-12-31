import { test } from 'node:test';
import assert from 'node:assert/strict';
import { iniciarEstatisticas, registrar, telaDaPagina } from '../src/scripts/estatisticas.js';
import { observarRecursos } from '../src/scripts/recursos-visiveis.js';

const site = 'https://bibliatraduzida.com';
const chave = 'biblia:estatisticas:v1';

// DOM em memória. Nem o caminho feliz carrega um script real.
function ambiente(path = '/figueiredo/genesis/1/?v=3#ler-3', origem = site) {
  const janela = new EventTarget();
  const dados = new Map(), tags = [], cookies = [];
  const dialogo = Object.assign(new EventTarget(), {
    aberto: false,
    showModal() { this.aberto = true; },
    responder(resposta) {
      this.returnValue = resposta;
      this.aberto = false;
      this.dispatchEvent(new Event('close'));
    },
  });
  const alterar = { hidden: true };
  janela.location = new URL(path, origem);
  janela.document = Object.assign(new EventTarget(), {
    documentElement: { classList: Object.assign(new Set(), { contains: Set.prototype.has }) },
    referrer: site + '/vulgata/mateus/5/?q=privado',
    title: 'Gênesis 1',
    head: { append: tag => tags.push(tag) },
    getElementById: id => id === 'estatisticas' ? dialogo : id === 'preferencia-estatisticas' ? alterar : null,
    querySelector: () => null,
    createElement: () => ({ remove() { tags.pop(); } }),
  });
  Object.defineProperty(janela.document, 'cookie', { set(value) { cookies.push(value); } });
  janela.localStorage = { getItem: k => dados.get(k) ?? null, setItem: (k, v) => dados.set(k, v) };
  const eventos = () => (janela.dataLayer || []).filter(([tipo]) => tipo === 'event').map(e => e[1]);
  return { janela, dialogo, alterar, dados, tags, cookies, eventos };
}

test('somente build de produção na origem HTTPS exata, inclusive com aceite anterior', () => {
  for (const origem of ['http://localhost:4321', 'https://localhost', 'http://127.0.0.1:4467',
    'https://www.bibliatraduzida.com', 'https://bibliatraduzida.com.evil.test', 'http://bibliatraduzida.com',
    site + ':4433', 'https://gmoraiz.github.io', site]) {
    const { janela, dados, tags, dialogo, alterar } = ambiente('/', origem);
    dados.set(chave, 'sim');
    iniciarEstatisticas(janela, origem !== site, () => assert.fail('observador fora de produção'));
    registrar('acao_recurso', 'tema', 'alternar');
    assert.equal(janela.dataLayer, undefined);
    assert.equal(tags.length, 0);
    assert.equal(dialogo.aberto, false);
    assert.equal(alterar.hidden, true);
  }
});

test('telas canônicas e nenhum nome de livro, número ou caminho desconhecido', () => {
  for (const [path, tela] of Object.entries({
    '/': 'inicio', '/index.html': 'inicio', '/creditos/': 'creditos', '/privacidade/': 'privacidade',
    '/liturgia/': 'liturgia', '/figueiredo-original/': 'indice_edicao', '/douay-rheims/jo/': 'indice_livro',
    '/vulgata/jo/5/index.html': 'leitura', '/pdfs/jo/1.pdf': undefined,
  })) assert.equal(telaDaPagina(path), tela);
});

test('sem aceite, fechar ou recusar não carrega tag nem enfileira eventos', () => {
  for (const resposta of ['', 'nao']) {
    const { janela, dialogo, dados, tags } = ambiente();
    iniciarEstatisticas(janela, true);
    assert.equal(dialogo.aberto, true);
    dialogo.responder(resposta);
    assert.equal(dados.get(chave), 'nao');
    registrar('painel_aberto', 'nota', 'exibido');
    assert.equal(janela.dataLayer, undefined);
    assert.equal(tags.length, 0);
  }
  const { janela, tags } = ambiente();
  janela.localStorage.getItem = () => { throw Error('bloqueado'); };
  iniciarEstatisticas(janela, true);
  assert.equal(tags.length, 0);
});

test('aceite inicia uma vez, usa rótulos fixos e revogação em outra aba encerra a coleta', () => {
  const { janela, dialogo, dados, tags, cookies, eventos } = ambiente();
  let observando = false;
  iniciarEstatisticas(janela, true, () => { observando = true; return () => { observando = false; }; });
  registrar('painel_aberto', 'menu', 'exibido');
  dialogo.responder('sim');
  assert.equal(observando, true);
  assert.equal(tags.length, 1);
  assert.equal(tags[0].referrerPolicy, 'no-referrer');
  const [consent, , config] = janela.dataLayer;
  assert.equal(consent[2].ad_storage, 'denied');
  assert.equal(consent[2].ad_user_data, 'denied');
  assert.equal(consent[2].ad_personalization, 'denied');
  assert.equal(config[2].allow_google_signals, false);
  assert.equal(config[2].allow_ad_personalization_signals, false);
  assert.equal(config[2].send_page_view, false);
  assert.equal(config[2].page_location, site + '/leitura/');
  assert.equal(config[2].page_referrer, '');
  registrar('lead', 'teste', 'enviar');
  registrar('acao_recurso', 'nota', 'texto privado');
  registrar('erro_fluxo', 'pdf', 'falha', janela.location.href);
  registrar('navegacao', 'leitura', 'proximo', 'gesto');
  assert.deepEqual(eventos(), ['page_view', 'tela_aberta', 'navegacao']);
  assert.doesNotMatch(JSON.stringify(janela.dataLayer), /genesis|Gênesis|mateus|figueiredo|privado|\?v=|#ler-/i);
  dados.set(chave, 'nao');
  janela.dispatchEvent(Object.assign(new Event('storage'), { key: chave }));
  assert.equal(observando, false);
  assert.equal(tags.length, 0);
  assert.equal(cookies.length, 2);
  assert.ok(cookies.every(v => v.includes('Max-Age=0')));
  registrar('painel_aberto', 'nota', 'exibido');
  assert.equal(eventos().length, 3);
});

test('política sempre acessível, permite ativar e desativar sem sair da página', () => {
  const { janela, dialogo, alterar, tags, dados } = ambiente('/privacidade/');
  iniciarEstatisticas(janela, true);
  assert.equal(dialogo.aberto, false);
  alterar.onclick();
  dialogo.responder('sim');
  assert.equal(tags.length, 1);
  alterar.onclick();
  assert.equal(tags.length, 0);
  assert.equal(dados.get(chave), 'nao');
});

test('a abertura automática do PWA só conta o destino e um bloqueador não quebra o leitor', () => {
  const { janela, dados, tags, eventos } = ambiente('/');
  dados.set(chave, 'sim');
  janela.document.documentElement.classList.add('resuming');
  iniciarEstatisticas(janela, true);
  assert.equal(tags.length, 0);
  janela.document.documentElement.classList.clear();
  iniciarEstatisticas(janela, true);
  tags[0].onerror();
  registrar('painel_aberto', 'nota', 'exibido');
  assert.deepEqual(eventos(), ['page_view', 'tela_aberta']);
});

test('uma exposição por recurso e origem, só com metade visível e na aba ativa', t => {
  const { janela, dialogo, dados } = ambiente();
  const doc = janela.document;
  let notificar, origem = '#reader-menu', encerrado = false;
  const controle = {
    matches: seletor => seletor === '[data-sheet="compare-picker"]',
    closest: seletor => seletor === origem,
  };
  doc.querySelectorAll = seletor => seletor.includes('compare-picker') ? [controle] : [];
  globalThis.document = doc;
  globalThis.window = janela;
  globalThis.IntersectionObserver = janela.IntersectionObserver = class {
    constructor(callback) { notificar = callback; }
    observe(alvo) { assert.equal(alvo, controle); }
    disconnect() { encerrado = true; }
  };
  globalThis.MutationObserver = class { disconnect() {} };
  t.after(() => {
    delete globalThis.window;
    delete globalThis.document;
    delete globalThis.MutationObserver;
    delete globalThis.IntersectionObserver;
  });
  iniciarEstatisticas(janela, true, observarRecursos);
  assert.equal(notificar, undefined);
  dialogo.responder('sim');
  const ver = razao => notificar([{ target: controle, intersectionRatio: razao }]);
  const exposicoes = () => janela.dataLayer.filter(args => args[1] === 'recurso_visivel').map(args => args[2].origem);
  ver(.49);
  doc.hidden = true;
  ver(.5);
  assert.deepEqual(exposicoes(), []);
  doc.hidden = false;
  doc.dispatchEvent(new Event('visibilitychange'));
  ver(0);
  ver(1);
  origem = '.chapter-tools';
  ver(1);
  assert.deepEqual(exposicoes(), ['menu', 'atalho']);
  registrar('tela_aberta', 'comparacao', 'exibida', 'menu');
  registrar('painel_aberto', 'nota', 'exibido', 'comparacao');
  assert.equal(janela.dataLayer.at(-1)[2].page_location, site + '/comparacao/');
  dados.clear();
  janela.dispatchEvent(Object.assign(new Event('storage'), { key: null }));
  assert.equal(encerrado, true);
});
