// Os dois frisos aparecem em pseudoelementos. Só passamos a URL ao CSS depois
// de decodificar a imagem, com a mesma recuperação usada nos retratos.
const borders = {
  historicos: new URL('../vitrais/friso-samuel.webp', import.meta.url).href,
  menores: new URL('../vitrais/profetas-menores.webp', import.meta.url).href,
};

// Enquanto a imagem está a caminho, o foco e a fila de fundo compartilham
// o pedido. Uma falha libera a tentativa, sem apagar o elemento da janela.
const images = new Map();
function decode(url, priority) {
  if (images.has(url)) return images.get(url);
  const image = new Image();
  image.fetchPriority = priority;
  image.src = url;
  const timeout = setTimeout(() => image.removeAttribute('src'), 15000);
  const pending = image.decode().then(() => image, () => {
    images.delete(url);
    return null;
  }).finally(() => clearTimeout(timeout));
  images.set(url, pending);
  return pending;
}

export async function prepare(scene, priority = 'high') {
  const jobs = [...scene.querySelectorAll('.foto:not(.pronta)')].map(async photo => {
    const image = await decode(photo.dataset.src, priority);
    if (!image) return false;
    if (!photo.classList.contains('pronta')) {
      const source = photo instanceof HTMLImageElement ? 'src' : 'href';
      photo.addEventListener('error', () => {
        photo.classList.remove('pronta');
        photo.removeAttribute(source);
        images.delete(photo.dataset.src);
      }, { once: true });
      photo.setAttribute(source, image.src);
      photo.classList.add('pronta');
      // Se o desenho já estava aceso por falta de rede, suavizar a recuperação.
      if (photo.closest('.lit')) {
        photo.animate([{ opacity: 0, offset: 0 }], { duration: 260, easing: 'ease-out' });
      }
    }
    return true;
  });
  const border = borders[scene.dataset.scene];
  if (border && !scene.style.getPropertyValue('--friso')) {
    jobs.push(decode(border, priority).then(image => {
      if (!image) return false;
      scene.style.setProperty('--friso', `url("${image.src}")`);
      return true;
    }));
  }
  return (await Promise.all(jobs)).every(Boolean);
}

export function canPreload() {
  const connection = navigator.connection;
  return !document.hidden && navigator.onLine && !connection?.saveData &&
    !['slow-2g', '2g'].includes(connection?.effectiveType) &&
    matchMedia('(min-width: 64em) and (forced-colors: none)').matches;
}
