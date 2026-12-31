import { registrar } from './estatisticas.js';

// O seletor nativo fica disponível só em alguns navegadores. O cancelamento
// é uma escolha explícita e não deve substituir o conteúdo da área de transferência.
export async function shareLink(title, url, origem, text) {
  registrar('acao_recurso', 'compartilhar', 'iniciar', origem);
  const resultado = etapa => registrar('resultado_fluxo', 'compartilhar', etapa, origem);
  if (navigator.share) {
    try {
      await navigator.share(text ? { title, url, text } : { title, url });
      return resultado('sucesso');
    } catch (error) {
      if (error?.name === 'AbortError') return resultado('cancelar');
    }
  }
  const subject = origem === 'liturgia' ? 'da liturgia' : 'do capítulo';
  const content = text ? `${text}\n\n${url}` : url;
  try {
    await navigator.clipboard.writeText(content);
    resultado('copiar');
    if (text) return;
    const notice = document.createElement('div');
    notice.className = 'update-notice';
    notice.setAttribute('role', 'status');
    notice.textContent = `Link ${subject} copiado`;
    document.body.append(notice);
    setTimeout(() => notice.remove(), 3000);
  } catch {
    resultado('copia_manual');
    window.prompt(text ? 'Copie o versículo:' : `Copie o link ${subject}`, content);
  }
}
