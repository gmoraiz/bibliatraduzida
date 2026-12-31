const tipos = new Map([
  ['1ª leitura', 'primeira_leitura'], ['2ª leitura', 'segunda_leitura'],
  ['Salmo responsorial', 'salmo'], ['Cântico', 'cantico'],
  ['Evangelho', 'evangelho'], ['Epístola', 'epistola'],
]);

export function nomeSecao(titulo) {
  return tipos.get(titulo) ?? 'outra_leitura';
}

// Medir somente linhas que permanecem visíveis após a rolagem.
export function marcos(linhas, topo, fim) {
  const etapas = [];
  const meio = Math.ceil(linhas.length / 2) - 1;
  linhas.forEach(({ top, bottom }, i) => {
    const visivel = Math.min(bottom, fim) - Math.max(top, topo);
    if (visivel <= 0 || visivel * 2 < Math.min(bottom - top, fim - topo)) return;
    if (!etapas.length) etapas.push('exibida');
    if (bottom > fim) return;
    if (i === meio && linhas.length > 1) etapas.push('metade_visivel');
    if (i === linhas.length - 1) etapas.push('fim_visivel');
  });
  return etapas;
}

export function acompanharSecoes(leituras, abas, nomes, animando, registrar) {
  const vistos = new WeakMap();
  let timer, gestoAte = 0, y = window.scrollY;
  function umaVez(secao, etapa, origem) {
    if (!vistos.has(secao)) vistos.set(secao, new Set());
    if (vistos.get(secao).has(etapa)) return;
    vistos.get(secao).add(etapa);
    if (etapa === 'aba') registrar('recurso_visivel', nomes.get(secao), 'exibido', 'abas');
    else registrar('liturgia_secao', nomes.get(secao), etapa, origem);
  }
  function observar() {
    if (document.hidden || animando() || document.querySelector('dialog[open]')) return;
    const barra = abas.parentElement.getBoundingClientRect();
    const topo = barra.top <= 1 ? Math.max(0, barra.bottom) : 0;
    for (const [i, secao] of Array.from(leituras.children).entries()) {
      if (!nomes.has(secao)) continue;
      const aba = abas.children[i]?.getBoundingClientRect();
      if (aba?.height && Math.min(aba.bottom, innerHeight) - Math.max(0, aba.top) >= aba.height / 2)
        umaVez(secao, 'aba', 'abas');
      const caixa = secao.getBoundingClientRect();
      if (caixa.bottom <= topo || caixa.top >= innerHeight) continue;
      const linhas = Array.from(secao.querySelectorAll('.verse'), linha => linha.getBoundingClientRect());
      for (const etapa of marcos(linhas, topo, innerHeight)) umaVez(secao, etapa, 'liturgia');
    }
  }
  function agendar() {
    clearTimeout(timer);
    timer = setTimeout(observar, 220);
  }
  function gesto() { gestoAte = performance.now() + 500; }
  for (const tipo of ['wheel', 'touchmove']) window.addEventListener(tipo, gesto, { passive: true });
  window.addEventListener('keydown', e => {
    if (['ArrowDown','ArrowUp','PageDown','PageUp','Home','End',' '].includes(e.key)) gesto();
  });
  window.addEventListener('scroll', () => {
    const delta = window.scrollY - y;
    y = window.scrollY;
    if (delta && performance.now() < gestoAte && !animando() && !document.hidden) {
      const secao = Array.from(leituras.children).find(s => s.getBoundingClientRect().bottom > 0);
      if (secao && nomes.has(secao)) umaVez(secao, delta > 0 ? 'rolar_baixo' : 'rolar_cima', 'gesto');
    }
    agendar();
  }, { passive: true });
  window.addEventListener('resize', agendar);
  document.addEventListener('visibilitychange', agendar);
  document.addEventListener('close', agendar, true);
  leituras.addEventListener('click', e => {
    const secao = e.target.closest('section');
    if (!nomes.has(secao)) return;
    if (e.target.closest('.lit-capitulo, .vnum a'))
      registrar('liturgia_secao', nomes.get(secao), 'abrir_capitulo', 'referencia');
    const nota = e.target.closest('.fn-toggle');
    if (nota) queueMicrotask(() => {
      if (nota.getAttribute('aria-expanded') === 'true')
        registrar('liturgia_secao', nomes.get(secao), 'abrir_nota', 'nota');
    });
  });
  return { agendar, selecionar(secao, origem) {
    gestoAte = 0;
    if (nomes.has(secao)) registrar('liturgia_secao', nomes.get(secao), 'selecionar', origem);
    agendar();
  } };
}
