// O ID do fluxo web é público. Nunca usar aqui credenciais do Firebase ou da API.
const fluxo = 'G-LRWY5EXZW4';
const site = 'https://bibliatraduzida.com';
const chave = 'biblia:estatisticas:v1';
const eventos = new Set([
  'tela_aberta', 'painel_aberto', 'recurso_visivel', 'acao_recurso',
  'navegacao', 'resultado_fluxo', 'erro_fluxo', 'visita_diaria', 'liturgia_secao',
]);

// Só categorias de telas. Nunca usar a URL, o título ou o referenciador reais
// como parâmetros do GA. O caminho pode identificar a passagem em leitura.
export function telaDaPagina(caminho) {
  const partes = caminho.replace(/\/index\.html$/, '/').split('/').filter(Boolean);
  if (!partes.length) return 'inicio';
  if (['privacidade', 'creditos', 'liturgia', 'leitura'].includes(partes[0])) return partes[0];
  if (['figueiredo', 'figueiredo-original', 'vulgata', 'douay-rheims'].includes(partes[0])) {
    return ['indice_edicao', 'indice_livro', 'leitura'][partes.length - 1];
  }
}

function anterior(referrer) {
  if (!referrer) return 'direto';
  try {
    const url = new URL(referrer);
    return url.origin === site ? telaDaPagina(url.pathname) || 'direto' : 'externo';
  } catch { return 'direto'; }
}

let enviar;
export function registrar(evento, recurso, etapa, origem = 'direto') {
  if (!enviar || !eventos.has(evento)) return;
  if (![recurso, etapa, origem].every(v => typeof v === 'string' && /^[a-z][a-z0-9_]{0,39}$/.test(v))) return;
  // Uma extensão ou falha no Analytics nunca deve interromper o leitor.
  try { enviar(evento, { recurso, etapa, origem }); } catch {}
}

export function iniciarEstatisticas(janela, producao, observar) {
  enviar = undefined;
  const { document: doc, location } = janela;
  if (!producao || location.origin !== site || doc.documentElement.classList.contains('resuming')) return;
  const pagina = telaDaPagina(location.pathname);
  if (!pagina) return;
  const ultimoDia = 'biblia:ultimo-dia';
  const alterar = doc.getElementById('preferencia-estatisticas');
  const status = doc.getElementById('estado-estatisticas');
  const bloqueio = 'ga-disable-' + fluxo;
  let tag, pararObservacao;
  const telaAtual = () => doc.querySelector('#main-area[data-comparacao-exibida]') ? 'comparacao' : pagina;

  function escolha() {
    try { return janela.localStorage.getItem(chave); } catch { return 'nao'; }
  }

  function permitido() {
    const valor = escolha();
    return valor === null || valor === 'sim';
  }

  function retorno() {
    try {
      const hoje = Math.floor(Date.now() / 86400000);
      const ultimo = janela.localStorage.getItem(ultimoDia);
      const dias = hoje - Number(ultimo);
      if (dias === 0) return;
      janela.localStorage.setItem(ultimoDia, String(hoje));
      const etapa = !ultimo || dias < 0 ? 'primeira' : dias === 1 ? 'ontem'
        : dias <= 7 ? 'semana' : dias <= 30 ? 'mes' : 'mais_de_mes';
      registrar('visita_diaria', 'retorno', etapa, 'site');
    } catch { /* Sem armazenamento, não estimar o retorno. */ }
  }

  function gtag() { janela.dataLayer.push(arguments); }

  function ativar() {
    janela[bloqueio] = false;
    janela.dataLayer ??= [];
    gtag('consent', 'default', {
      analytics_storage: 'denied', ad_storage: 'denied',
      ad_user_data: 'denied', ad_personalization: 'denied',
    });
    gtag('js', new Date());
    let tela = telaAtual();
    const contexto = () => ({
      page_location: site + '/' + tela + '/', page_title: tela, page_referrer: '',
    });
    gtag('config', fluxo, {
      send_page_view: false, allow_google_signals: false, allow_ad_personalization_signals: false,
      ads_data_redaction: true,
      ...contexto(),
    });
    enviar = (evento, params) => {
      if (janela[bloqueio] || !permitido()) return;
      if (evento === 'tela_aberta') {
        tela = params.recurso;
        gtag('event', 'page_view', { send_to: fluxo, ...contexto() });
      }
      gtag('event', evento, { ...params, send_to: fluxo, ...contexto() });
    };
    registrar('tela_aberta', tela, 'exibida', anterior(doc.referrer));
    retorno();
    tag = doc.createElement('script');
    tag.async = true;
    tag.referrerPolicy = 'no-referrer';
    tag.src = 'https://www.googletagmanager.com/gtag/js?id=' + fluxo;
    tag.onerror = () => {
      enviar = undefined;
      pararObservacao?.();
    };
    doc.head.append(tag);
    pararObservacao = observar?.();
  }

  function sincronizar(permitir = permitido()) {
    if (status) status.textContent = permitir ? 'Participação ativada neste navegador.' : 'Participação desativada neste navegador.';
    if (alterar) alterar.textContent = permitir ? 'Desativar estatísticas' : 'Ativar estatísticas';
    if (permitir) {
      if (!tag) ativar();
      else if (janela[bloqueio]) location.reload();
    } else if (tag && !janela[bloqueio]) {
      janela[bloqueio] = true;
      enviar = undefined;
      pararObservacao?.();
      tag.remove();
      gtag('consent', 'update', { analytics_storage: 'denied' });
      try { janela.localStorage.removeItem(ultimoDia); } catch {}
    }
  }

  if (alterar) {
    alterar.hidden = false;
    alterar.onclick = () => {
      const desligar = Boolean(tag) && !janela[bloqueio];
      try {
        janela.localStorage.setItem(chave, desligar ? 'nao' : 'sim');
      } catch {
        if (desligar) sincronizar(false);
        if (status) status.textContent = 'O navegador não permitiu salvar a escolha.';
        return;
      }
      sincronizar();
    };
  }
  janela.addEventListener('storage', event => {
    if (event.key === chave || event.key === null) sincronizar();
  });
  janela.addEventListener('pageshow', event => {
    if (!event.persisted) return;
    const ativo = Boolean(enviar);
    sincronizar();
    if (ativo) registrar('tela_aberta', telaAtual(), 'exibida', 'historico');
  });
  // Limpar cookies legados de quem havia ativado a versão anterior.
  for (const nome of ['_ga', '_ga_' + fluxo.slice(2)]) {
    try { doc.cookie = nome + '=; Max-Age=0; Path=/; Secure'; } catch {}
  }
  sincronizar();
}
