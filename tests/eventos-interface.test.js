import assert from 'node:assert/strict';
import test from 'node:test';
import { eventoClique, observarInterface } from '../src/scripts/eventos-interface.js';
import { shareLink } from '../src/scripts/share-link.js';
import { iniciarEstatisticas } from '../src/scripts/estatisticas.js';

// Emular o estado já atualizado pelo manipulador da interface.
function clique(seletores, pais, defaultPrevented = false) {
  const combina = (grupos, lista) => grupos.split(', ').some(s => lista.includes(s));
  const controle = {
    matches: grupos => combina(grupos, seletores),
    closest: grupos => combina(grupos, pais) ? controle : null,
    get href() { assert.fail('Não consultar o endereço clicado'); },
    get textContent() { assert.fail('Não consultar o texto do leitor'); },
  };
  return eventoClique({ target: { closest: () => controle }, defaultPrevented });
}

test('abrir a grade de capítulos não conta como abrir uma leitura', () => {
  assert.equal(clique(['a', '[data-book-id]'], ['#home-page'], true), undefined);
  assert.deepEqual(clique(['a', '[data-book-id]'], ['#home-page']),
    ['navegacao', 'leitura', 'escolher', 'inicio']);
  assert.deepEqual(clique(['a', '[data-chapter]'], ['#book-chapters']),
    ['navegacao', 'leitura', 'escolher', 'capitulos']);
  assert.equal(clique(['a'], ['#home-page']), undefined);
});

test('distingue a origem do mesmo atalho e a abertura de uma nota da ação de fechá-la', () => {
  assert.deepEqual(clique(['a', '[data-liturgy]'], ['#reader-menu', '#topbar']),
    ['navegacao', 'liturgia', 'abrir', 'menu']);
  assert.deepEqual(clique(['a', '[data-liturgy]'], ['#topbar']),
    ['navegacao', 'liturgia', 'abrir', 'barra']);
  assert.deepEqual(clique(['.fn-toggle[aria-expanded=true]'], ['#compare-grid', '.chapter-page']),
    ['painel_aberto', 'nota', 'exibido', 'comparacao']);
  assert.equal(clique(['.fn-toggle[aria-expanded=false]'], ['#compare-grid']), undefined);
  assert.deepEqual(clique(['.fn-correction[aria-expanded=true]', '.fn-correction'], ['.fn-popup', '.chapter-page']),
    ['painel_aberto', 'correcao', 'exibido', 'nota']);
});

function navegador() {
  const menu = new EventTarget();
  const janela = Object.assign(new EventTarget(), {
    location: new URL('https://bibliatraduzida.com/figueiredo/genesis/1/?v=2'),
    localStorage: { getItem: () => 'sim' },
    document: {
      documentElement: { classList: { contains: () => false } },
      getElementById: id => id === 'reader-menu' ? menu : new EventTarget(),
      querySelector: () => null,
      createElement: () => ({}), head: { append() {} },
    },
  });
  iniciarEstatisticas(janela, true);
  return janela;
}

test('o menu só registra aberturas durante a observação consentida', t => {
  const janela = navegador();
  const menu = janela.document.getElementById('reader-menu');
  globalThis.window = janela;
  globalThis.document = janela.document;
  t.after(() => { delete globalThis.window; delete globalThis.document; });
  const escuta = new AbortController();
  observarInterface(escuta.signal);
  const alternar = () => {
    menu.open = !menu.open;
    menu.dispatchEvent(new Event('toggle'));
  };
  alternar();
  alternar();
  escuta.abort();
  alternar();
  const eventos = janela.dataLayer.filter(item => item[1] === 'painel_aberto');
  assert.deepEqual(eventos.map(item => item[2].recurso), ['menu']);
});

test('só o seletor ou a área de transferência recebem o conteúdo compartilhado', async t => {
  const janela = navegador();
  const dados = { title: 'Título', url: janela.location.href, text: 'Texto privado' };
  const original = Object.getOwnPropertyDescriptor(globalThis, 'navigator');
  const nav = { share: t.mock.fn(), clipboard: { writeText: t.mock.fn() } };
  Object.defineProperty(globalThis, 'navigator', { value: nav, configurable: true });
  t.after(() => Object.defineProperty(globalThis, 'navigator', original));
  const compartilhar = () => shareLink(dados.title, dados.url, 'versiculo', dados.text);
  await compartilhar();
  assert.deepEqual(nav.share.mock.calls[0].arguments, [dados]);
  nav.share = async () => { throw new DOMException('Cancelado', 'AbortError'); };
  await compartilhar();
  assert.equal(nav.clipboard.writeText.mock.callCount(), 0);
  delete nav.share;
  await compartilhar();
  assert.deepEqual(nav.clipboard.writeText.mock.calls[0].arguments, [dados.text + '\n\n' + dados.url]);
  const eventos = janela.dataLayer.filter(item => item[2]?.recurso === 'compartilhar');
  assert.deepEqual(eventos.map(item => item[2].etapa), ['iniciar', 'sucesso', 'iniciar', 'cancelar', 'iniciar', 'copiar']);
  assert.doesNotMatch(JSON.stringify(janela.dataLayer), /genesis|Texto privado|Título|\?v=/);
});
