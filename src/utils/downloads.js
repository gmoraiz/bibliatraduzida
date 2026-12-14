export function downloadState(packages, saved) {
  const pending = [];
  const editions = new Map();
  let size = 0;
  let total = 0;
  let done = 0;
  let updating = false;
  for (const pack of packages) {
    const previous = saved.get(pack.id);
    const current = previous?.revision === pack.revision;
    if (!current) {
      pending.push(pack);
      size += pack.size;
      if (previous) updating = true;
    }
    // O catálogo pode mudar sozinho. Ele conta no tamanho, mas não é um livro.
    if (!pack.chapters) continue;
    const [id] = pack.id.split('/');
    if (!editions.has(id)) editions.set(id, { total: 0, done: 0, size: 0 });
    const edition = editions.get(id);
    total++;
    edition.total++;
    if (current) {
      done++;
      edition.done++;
    }
    edition.size += pack.size;
  }
  const state = !pending.length ? 'complete' : updating ? 'update' : saved.size ? 'paused' : 'new';
  return { state, pending, size, editions, total, done };
}

export function downloadSize(bytes) {
  const kb = bytes < 1e6;
  const value = kb ? Math.ceil(bytes / 1e3) : bytes / 1e6;
  return value.toLocaleString('pt-BR', { maximumFractionDigits: 1 }) + (kb ? ' kB' : ' MB');
}
