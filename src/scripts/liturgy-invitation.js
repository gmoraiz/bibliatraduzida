import { consultarData } from '../../scripts/liturgia/lecionario.mjs';
import { dataLocal, tituloCelebracao } from '../utils/liturgia.js';
import { registrar } from './estatisticas.js';

// A consulta é independente da posição no capítulo. O X vale só para o dia local.
export async function offerLiturgy() {
  const day = dataLocal(new Date());
  const key = 'biblia:liturgia-dispensada';
  try { if (localStorage.getItem(key) === day) return; } catch {}
  const card = document.getElementById('lit-invitation');
  try {
    const response = await fetch('/liturgia/indice.json');
    const liturgy = consultarData(day, await response.json());
    document.getElementById('lit-invitation-name').textContent = tituloCelebracao(liturgy);
  } catch { /* Mesmo sem o calendário em cache, o atalho continua disponível. */ }
  if (document.hidden || document.querySelector('dialog[open]')) return;
  card.hidden = false;
  registrar('painel_aberto', 'convite', 'exibido', 'leitura');
  // O retângulo SVG começa depois do canto arredondado. Desloque o início até o centro.
  const edge = card.querySelector('rect');
  const start = (edge.getBoundingClientRect().width / 2 - 18) * 100 / edge.getTotalLength();
  edge.style.setProperty('--start', String(start));
  const hide = () => { card.hidden = true; };
  card.querySelector('button').onclick = () => {
    try { localStorage.setItem(key, day); } catch {}
    hide();
  };
  window.addEventListener('pagehide', hide, { once: true });
  setTimeout(() => {
    if (!card.matches(':focus-within, :hover')) hide();
    else {
      card.addEventListener('focusout', hide, { once: true });
      card.addEventListener('pointerleave', hide, { once: true });
    }
  }, 8000);
}
