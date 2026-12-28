// As linhas são decorativas. O leitor de tela recebe uma só mensagem por operação.
export function skeleton(lines) {
  const block = document.createElement('span');
  block.className = 'skeleton';
  block.setAttribute('aria-hidden', 'true');
  for (let i = 0; i < lines; i++) block.append(document.createElement('span'));
  return block;
}

export function showLoading(container, message, lines) {
  const status = document.createElement('span');
  status.className = 'visually-hidden';
  status.textContent = message;
  if (!container.hasAttribute('role')) status.setAttribute('role', 'status');
  container.replaceChildren(status);
  if (lines) container.append(skeleton(lines));
}
