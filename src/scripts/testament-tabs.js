import { registrar } from './estatisticas.js';

// Antes da ativação das abas, o HTML contém os dois índices completos.
function initTestaments(bar) {
  const tabs = [...bar.querySelectorAll('[role=tab]')];
  const panels = tabs.map(tab => document.getElementById(tab.getAttribute('aria-controls')));
  if (tabs.length < 2 || panels.some(panel => !panel)) return;

  const home = bar.closest('#home-page');
  const sideBySide = home && window.matchMedia('(min-width: 64em)');
  const storageKey = 'biblia:last-testament';
  const fromHash = () => panels.findIndex(panel => '#' + panel.id === location.hash);
  let initial = fromHash();
  if (initial < 0) {
    let saved = history.state?.testament;
    if (home && !saved) {
      try { saved = localStorage.getItem(storageKey); } catch {}
    }
    initial = tabs.findIndex(tab => tab.id === saved);
  }

  function select(active) {
    const together = sideBySide?.matches;
    bar.hidden = !!together;
    tabs.forEach((tab, i) => {
      tab.setAttribute('aria-selected', String(i === active));
      tab.tabIndex = i === active ? 0 : -1;
      panels[i].hidden = !together && i !== active;
      if (together) {
        panels[i].removeAttribute('role');
        panels[i].removeAttribute('aria-labelledby');
      } else {
        panels[i].setAttribute('role', 'tabpanel');
        panels[i].setAttribute('aria-labelledby', tab.id);
      }
    });
  }

  tabs.forEach((tab, i) => {
    tab.addEventListener('click', () => {
      if (tab.getAttribute('aria-selected') === 'true') return;
      const dock = bar.closest('.testament-dock');
      const pinned = dock && dock.parentElement.getBoundingClientRect().top < dock.getBoundingClientRect().top;
      select(i);
      registrar('acao_recurso', 'testamento', 'trocar', home ? 'inicio' : 'indice_edicao');
      // Preserva a aba desta visita ao voltar de um livro, inclusive sem bfcache.
      const url = fromHash() >= 0 ? '#' + panels[i].id : location.href;
      history.replaceState({ ...history.state, testament: tab.id }, '', url);
      if (home) {
        try { localStorage.setItem(storageKey, tab.id); } catch {}
      }
      if (pinned) dock.parentElement.scrollIntoView({ block: 'start' });
    });
    tab.addEventListener('keydown', event => {
      const next = {
        ArrowLeft: (i + tabs.length - 1) % tabs.length,
        ArrowRight: (i + 1) % tabs.length,
        Home: 0, End: tabs.length - 1,
      }[event.key];
      if (next === undefined) return;
      event.preventDefault();
      tabs[next].click();
      tabs[next].focus({ preventScroll: true });
    });
  });
  select(Math.max(0, initial));
  sideBySide?.addEventListener('change', () => {
    select(tabs.findIndex(tab => tab.getAttribute('aria-selected') === 'true'));
  });
  // A altura do índice muda quando a outra lista deixa de ocupar espaço.
  if (fromHash() >= 0 && performance.getEntriesByType('navigation')[0]?.type === 'navigate') {
    requestAnimationFrame(() => panels[initial].scrollIntoView());
  }
  window.addEventListener('hashchange', () => {
    const index = fromHash();
    if (index < 0) return;
    select(index);
    panels[index].scrollIntoView();
  });
}

document.querySelectorAll('.testament-tabs').forEach(initTestaments);
