import { registrar } from './estatisticas.js';
import { observarInterface, origemControle } from './eventos-interface.js';

const controles = [
  ['#reader-menu > summary', 'menu'],
  ['[data-sheet="edition-sheet"]', 'edicoes'],
  ['[data-sheet="edition-picker"]', 'edicao'],
  ['[data-sheet="compare-picker"]', 'comparacao'],
  ['[data-sheet="action-bar"]', 'fontes'],
  ['.book-switch', 'livros'],
  ['#open-chapters, #chapter-picker', 'capitulos'],
  ['[data-book-index]', 'indice_livro'],
  ['[data-edition-index]', 'indice_edicao'],
  ['[data-liturgy]', 'liturgia'],
  ['[data-resume]', 'leitura'],
  ['#bot-prev', 'anterior'],
  ['#bot-next', 'proximo'],
  ['#introducao > summary, #book-intro-link', 'introducao'],
  ['#compare-summary', 'sumarios'],
  ['.fn-direct-toggle, .fn-correction', 'correcao'],
  ['.fn-toggle', 'nota'],
  ['#escolher-dia', 'calendario'],
  ['#outras-celebracoes', 'celebracao'],
  ['#missa', 'missa'],
  ['#escolher-leitura, #abas-liturgia', 'leituras'],
  ['#share-chapter, #compartilhar-liturgia', 'compartilhar'],
  ['#download-toggle', 'atualizacoes'],
  ['#theme-toggle-btn', 'tema'],
];

// Contar uma oportunidade de uso por recurso e posição na página. A barra
// move os mesmos botões entre o menu e os atalhos conforme a largura.
export function observarRecursos() {
  const controlador = new AbortController();
  observarInterface(controlador.signal);
  if (!window.IntersectionObserver) return () => controlador.abort();
  const visiveis = new Set();
  const vistos = new Set();
  function contar() {
    if (document.hidden) return;
    const modal = document.querySelector('dialog[open]');
    for (const alvo of visiveis) {
      if (modal && !modal.contains(alvo)) continue;
      if (alvo.checkVisibility && !alvo.checkVisibility({ opacityProperty: true, visibilityProperty: true })) continue;
      const recurso = controles.find(([seletor]) => alvo.matches(seletor))?.[1];
      const origem = recurso === 'menu' ? 'barra' : origemControle(alvo);
      const chave = recurso + '/' + origem;
      if (!recurso || vistos.has(chave)) continue;
      vistos.add(chave);
      registrar('recurso_visivel', recurso, 'exibido', origem);
    }
  }
  const observer = new IntersectionObserver(entradas => {
    for (const { target, intersectionRatio } of entradas) {
      if (intersectionRatio >= .5) visiveis.add(target);
      else visiveis.delete(target);
    }
    contar();
  }, { threshold: .5 });
  const seletores = controles.map(([seletor]) => seletor).join(',');
  function observar(raiz) {
    for (const alvo of raiz.querySelectorAll(seletores)) observer.observe(alvo);
  }
  observar(document);
  // As notas da comparação e da liturgia são montadas depois de abrir a página.
  const mudancas = new MutationObserver(entradas => {
    for (const { addedNodes, removedNodes } of entradas) {
      for (const no of removedNodes) {
        if (no.nodeType !== Node.ELEMENT_NODE) continue;
        for (const alvo of no.querySelectorAll(seletores)) {
          observer.unobserve(alvo);
          visiveis.delete(alvo);
        }
      }
      for (const no of addedNodes) if (no.nodeType === Node.ELEMENT_NODE) observar(no);
    }
  });
  for (const raiz of document.querySelectorAll('#compare-grid, #leituras')) {
    mudancas.observe(raiz, { childList: true, subtree: true });
  }
  document.addEventListener('visibilitychange', contar);
  document.addEventListener('close', contar, true);
  return () => {
    controlador.abort();
    mudancas.disconnect();
    observer.disconnect();
    document.removeEventListener('visibilitychange', contar);
    document.removeEventListener('close', contar, true);
  };
}
