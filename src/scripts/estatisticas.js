// O ID do fluxo web é público. Nunca usar aqui credenciais do Firebase ou da API.
const fluxo = 'G-LRWY5EXZW4';
const site = 'https://bibliatraduzida.com';
const chave = 'biblia:estatisticas:v1';
const eventos = new Set([
  'tela_aberta', 'painel_aberto', 'recurso_visivel', 'acao_recurso',
  'navegacao', 'resultado_fluxo', 'erro_fluxo',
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
  const { document: doc, location } = janela;
  if (!producao || location.origin !== site || doc.documentElement.classList.contains('resuming')) return;
  const pagina = telaDaPagina(location.pathname);
  if (!pagina) return;
  const dialogo = doc.getElementById('estatisticas');
  const alterar = doc.getElementById('preferencia-estatisticas');
  const status = doc.getElementById('estado-estatisticas');
  const bloqueio = 'ga-disable-' + fluxo;
  let tag, pararObservacao;
  const telaAtual = () => doc.querySelector('#main-area[data-comparacao-exibida]') ? 'comparacao' : pagina;

  function escolha() {
    try { return janela.localStorage.getItem(chave); } catch { return 'nao'; }
  }

  function gtag() { janela.dataLayer.push(arguments); }

  function ativar() {
    janela[bloqueio] = false;
    janela.dataLayer ??= [];
    gtag('consent', 'default', {
      analytics_storage: 'granted', ad_storage: 'denied',
      ad_user_data: 'denied', ad_personalization: 'denied',
    });
    gtag('js', new Date());
    let tela = telaAtual();
    const contexto = () => ({
      page_location: site + '/' + tela + '/', page_title: tela, page_referrer: '',
    });
    gtag('config', fluxo, {
      send_page_view: false, allow_google_signals: false, allow_ad_personalization_signals: false,
      cookie_domain: 'none', cookie_expires: 60 * 60 * 24 * 90, cookie_update: false,
      ...contexto(),
    });
    enviar = (evento, params) => {
      if (janela[bloqueio] || escolha() !== 'sim') return;
      if (evento === 'tela_aberta') {
        tela = params.recurso;
        gtag('event', 'page_view', { send_to: fluxo, ...contexto() });
      }
      gtag('event', evento, { ...params, send_to: fluxo, ...contexto() });
    };
    registrar('tela_aberta', tela, 'exibida', anterior(doc.referrer));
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

  function sincronizar(permitir = escolha() === 'sim') {
    if (status) status.textContent = permitir ? 'Participação ativada neste navegador.' : 'Participação desativada neste navegador.';
    if (alterar) alterar.textContent = permitir ? 'Desativar estatísticas' : 'Escolher se quero participar';
    if (permitir) {
      if (!tag) ativar();
      else if (janela[bloqueio]) location.reload();
    } else if (tag && !janela[bloqueio]) {
      janela[bloqueio] = true;
      enviar = undefined;
      pararObservacao?.();
      tag.remove();
      gtag('consent', 'update', { analytics_storage: 'denied' });
      for (const nome of ['_ga', '_ga_' + fluxo.slice(2)]) {
        doc.cookie = nome + '=; Max-Age=0; Path=/; Secure';
      }
    }
  }

  if (alterar) {
    alterar.hidden = false;
    alterar.onclick = () => {
      if (escolha() !== 'sim') return dialogo.showModal();
      salvar('nao');
    };
  }
  function salvar(valor) {
    try { janela.localStorage.setItem(chave, valor); }
    catch {
      if (valor === 'nao') {
        try { janela.localStorage.removeItem(chave); } catch {}
        sincronizar(false);
      }
      if (status) status.textContent = 'O navegador não permitiu salvar a escolha.';
      return;
    }
    sincronizar();
  }
  dialogo.addEventListener('close', () => {
    const resposta = dialogo.returnValue;
    dialogo.returnValue = '';
    if (!resposta && escolha() !== null) return;
    salvar(resposta === 'sim' ? 'sim' : 'nao');
  });
  janela.addEventListener('storage', event => {
    if (event.key === chave || event.key === null) sincronizar();
  });
  janela.addEventListener('pageshow', event => {
    if (!event.persisted) return;
    const ativo = Boolean(enviar);
    sincronizar();
    if (ativo) registrar('tela_aberta', telaAtual(), 'exibida', 'historico');
  });
  sincronizar();
  if (escolha() === null && pagina !== 'privacidade') dialogo.showModal();
}
