// O seletor nativo fica disponível só em alguns navegadores. O cancelamento
// é uma escolha explícita e não deve substituir o conteúdo da área de transferência.
export async function shareLink(title, url, subject) {
  if (navigator.share) {
    try {
      await navigator.share({ title, url });
      return;
    } catch (error) {
      if (error.name === 'AbortError') return;
    }
  }
  try {
    await navigator.clipboard.writeText(url);
    const notice = document.createElement('div');
    notice.className = 'update-notice';
    notice.setAttribute('role', 'status');
    notice.textContent = `Link ${subject} copiado`;
    document.body.append(notice);
    setTimeout(() => notice.remove(), 3000);
  } catch {
    window.prompt(`Copie o link ${subject}`, url);
  }
}
