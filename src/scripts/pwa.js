const worker = '/service-worker.js';
const options = { scope: '/', updateViaCache: 'none' };

async function checkVersion(window) {
  const workers = window.navigator.serviceWorker;
  const registration = await workers.getRegistration('/');
  if (registration?.installing || registration?.waiting) return;

  // Uma aba antiga pode continuar aberta durante várias publicações. Só o
  // servidor escolhe a revisão, nunca o HTML que iniciou esta consulta.
  let release;
  try {
    const response = await window.fetch('/pwa-versao.json', { cache: 'no-store' });
    if (response.ok) release = await response.json();
  } catch { /* Sem rede ou publicação incompleta. */ }

  if (!/^[a-f0-9]{24}$/.test(release?.version)) {
    // Compatível com uma publicação anterior à lista de versões.
    if (registration) return registration.update();
    return workers.register(worker, options);
  }
  if (release.version === release.installed) return;
  // A CDN pode manter o JS sem parâmetros mesmo com updateViaCache: 'none'.
  // A consulta muda a chave da CDN e mantém o escopo e a instalação existentes.
  return workers.register(worker + '?rev=' + release.version, options);
}

export function watchPwaUpdates(window) {
  const { document, navigator } = window;
  let pending;
  function check() {
    if (navigator.onLine === false || pending) return;
    pending = checkVersion(window)
      .catch(error => console.warn('Não foi possível atualizar o PWA', error))
      .finally(() => { pending = null; });
  }
  // O PWA instalado pode retomar um capítulo sem permanecer na página inicial.
  window.addEventListener('online', check);
  window.addEventListener('pageshow', event => { if (event.persisted) check(); });
  document.addEventListener('visibilitychange', () => { if (!document.hidden) check(); });
  check();
}
