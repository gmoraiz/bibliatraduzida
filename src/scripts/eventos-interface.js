import { registrar } from './estatisticas.js';

// O mesmo controle pode mudar de lugar sem recarregar a página.
const origens = [
  ['#reader-menu', 'menu'],
  ['.chapter-tools', 'atalho'],
  ['#edition-picker', 'edicao'],
  ['#compare-count', 'contador'],
  ['#topbar', 'barra'],
  ['#book-chapters', 'capitulos'],
  ['#book-list-content', 'livros'],
  ['#edition-sheet', 'edicoes'],
  ['#lit-invitation', 'convite'],
  ['#continue-cards', 'recentes'],
  ['.fn-evidence', 'correcao'],
  ['.fn-popup', 'nota'],
  ['#introducao, #intro-modal', 'introducao'],
  ['#compare-grid', 'comparacao'],
  ['#bottomnav, footer', 'rodape'],
  ['.book-index', 'indice_livro'],
  ['.edition-index', 'indice_edicao'],
  ['#home-page', 'inicio'],
  ['.liturgia', 'liturgia'],
  ['.chapter-page', 'leitura'],
];

export function origemControle(elemento) {
  return origens.find(([seletor]) => elemento.closest(seletor))?.[1] ?? 'direto';
}

// Só destinos conhecidos. Não repassar ao Analytics valores do DOM, endereços,
// textos, números de passagem, datas, nomes de arquivo ou pesquisas.
const destinos = [
  ['#bot-next', 'leitura', 'proximo'],
  ['#bot-prev', 'leitura', 'anterior'],
  ['[data-resume][data-start]', 'leitura', 'iniciar'],
  ['[data-resume], #continue-cards a', 'leitura', 'retomar'],
  ['[data-chapter], [data-book-id], .chapter-index li > a, .lit-capitulo, .liturgia .vnum a', 'leitura', 'escolher'],
  ['.start-reading', 'leitura', 'iniciar'],
  ['.edition-index .index-links a:not(.start-reading)', 'comparacao'],
  ['[data-liturgy], #lit-invitation a', 'liturgia'],
  ['#novo-dia', 'liturgia', 'hoje'],
  ['.home-link, [href="/"]', 'inicio'],
  ['.book-group-index a', 'indice_livro', 'escolher'],
  ['.edition-index cite a', 'leitura', 'exemplo'],
  ['[data-book-index], #book-index-link, .book-index .index-links a', 'indice_livro'],
  ['[data-edition-index], #edition-sheet [data-start], .index-context', 'indice_edicao'],
  ['#book-intro-link', 'introducao'],
  ['.trail a, .edition-trail a', 'trilha'],
  ['[href="/creditos/"]', 'creditos'],
  ['[href="/privacidade/"]', 'privacidade'],
  ['[href^="/pdfs/"]', 'pdf'],
  ['.fn-evidence a[href^="/edicoes/"]', 'foto'],
  ['.fn-evidence a, .edition-index footer p > a[href^="https:"], .liturgia a[href^="https:"]', 'fonte'],
  ['.intro-text a, #intro-content a', 'referencia'],
  ['.intro-links [href="#capitulos"]', 'indice_livro'],
  ['.intro-links [href="#introducao"]', 'introducao', 'voltar'],
  ['.back-top, [href="#inicio"]', 'topo', 'voltar'],
];

export function eventoClique({ target, defaultPrevented }) {
  const controle = target.closest('a, button');
  if (!controle) return;
  const origem = origemControle(controle);
  // O seletor de livro e as notas já trataram o clique. Uma grade aberta
  // cancela o link de leitura. Fechar a mesma nota não é uma nova consulta.
  if (controle.matches('.index-back')) return ['navegacao', 'historico', 'voltar', origem];
  if (controle.matches('[data-top]')) return ['navegacao', 'topo', 'voltar', origem];
  if (defaultPrevented) return;
  if (controle.matches('a')) {
    const destino = destinos.find(([seletor]) => controle.matches(seletor));
    if (destino) return ['navegacao', destino[1], destino[2] ?? 'abrir', origem];
  } else if (controle.matches('.fn-toggle[aria-expanded=true], .fn-correction[aria-expanded=true]')) {
    const recurso = controle.matches('.fn-direct-toggle, .fn-correction') ? 'correcao' : 'nota';
    return ['painel_aberto', recurso, 'exibido', origem];
  } else if (controle.matches('#compare-summary')) {
    return ['acao_recurso', 'sumarios', controle.matches('[aria-expanded=true]') ? 'abrir' : 'fechar', 'comparacao'];
  } else if (controle.matches('#theme-toggle-btn')) {
    return ['acao_recurso', 'tema', controle.closest('.dark-mode') ? 'escuro' : 'claro', origem];
  } else if (controle.matches('#lit-invitation button, #reader-hint button')) {
    return ['acao_recurso', controle.matches('#reader-hint button') ? 'dica' : 'convite', 'dispensar', origem];
  }
}

export function observarInterface(signal) {
  // Na janela, após os manipuladores no documento, vemos o estado final
  // mesmo se o consentimento já estava salvo antes de iniciar o leitor.
  window.addEventListener('click', event => {
    const dados = eventoClique(event);
    if (dados) registrar(...dados);
  }, { signal });
  for (const [id, recurso, origem] of [
    ['reader-menu', 'menu', 'barra'],
    ['introducao', 'introducao', 'indice_livro'],
  ]) {
    const painel = document.getElementById(id);
    painel?.addEventListener('toggle', () => {
      if (painel.open) registrar('painel_aberto', recurso, 'exibido', origem);
    }, { signal });
  }
  document.querySelector('.index-mode')?.addEventListener('change', event => {
    registrar('acao_recurso', 'indice_livro', event.target.id === 'numeros' ? 'numeros' : 'sumarios', 'abas');
  }, { signal });
}
