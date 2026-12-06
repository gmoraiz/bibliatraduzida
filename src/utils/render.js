function renderCorrection(correction, id) {
  const { sugestao, imagem, pdf, local, descricao, explicacao, fonte } = correction;
  const imageUrl = escapeHtmlAttr(imagem);
  const sourceTitle = escapeHtmlAttr(fonte?.titulo);
  const source = /^https?:\/\//i.test(fonte?.url) ? `<a href="${escapeHtmlAttr(fonte.url)}" target="_blank" rel="noopener noreferrer">${sourceTitle}</a>` : sourceTitle;
  const page = pdf ? ` <a href="${escapeHtmlAttr(pdf)}" target="_blank" rel="noopener">Ver página no PDF</a> ·` : '';
  const suggestion = sugestao ? ` · Sugestão editorial <b>[${escapeHtmlAttr(sugestao)}]</b>` : '';
  return `<span class="fn-editorial"><strong>Trecho danificado</strong>${suggestion}
    <span class="fn-evidence"><button type="button" class="fn-scan-toggle" aria-expanded="false" aria-controls="${id}">Ver linha ampliada</button>
    <span class="fn-scan" id="${id}" hidden><span class="fn-scan-scroll" tabindex="0" role="region" aria-label="Linha do exemplar ampliada"><img src="${imageUrl}" alt="${escapeHtmlAttr(descricao)}" loading="lazy"></span>
    <span>${escapeHtmlAttr(local)}${page} <a href="${imageUrl}" target="_blank" rel="noopener">Abrir imagem em tamanho integral</a></span></span></span>
    <span class="fn-explanation">${escapeHtmlAttr(explicacao)} ${source}</span></span>`;
}

export function renderFootnote(note, label, popupId, inline = false) {
  const id = escapeHtmlAttr(popupId);
  const corrections = (note.correcoes || []).map((item, index) => renderCorrection(item, `${id}_linha_${index + 1}`)).join('');
  return `<sup class="fnref${inline ? ' fn-inline' : ''}"><button type="button" class="fn-toggle" aria-expanded="false" aria-controls="${id}">${label}</button><span class="fn-popup" id="${id}"><button type="button" class="fn-close" aria-label="Fechar nota">✕</button>${corrections}<span class="fn-label">${note.rotulo}</span> — <span>${note.texto}</span></span></sup>`;
}

function endnoteKeys(item) {
  return [item.nota, item.notas].flat().flatMap(value =>
    typeof value === 'string' ? value.split(',').map(key => key.trim()).filter(Boolean) : []
  );
}

export function numberedNotes(chapter) {
  return [...new Set((chapter?.versiculos || []).flatMap(endnoteKeys)
    .filter(key => chapter.notas?.[key]))];
}

export function renderVerseHtml(item, notes, numbered, prefix, comparison = false) {
  const verseId = `v${item.n}`;
  const name = comparison ? `${verseId}_${prefix}` : verseId;
  const popupBase = `popup_${prefix}_${verseId}_`;
  let index = 0;
  const inlineKeys = new Set();
  const text = (item.texto || '').replace(/<sup data-nota="([\w-]+)">([\s\S]*?)<\/sup>/g, (_, key, label) => {
    if (!notes[key]) return label;
    inlineKeys.add(key);
    return renderFootnote(notes[key], label, popupBase + ++index, true);
  });
  const endnotes = endnoteKeys(item)
    .filter(key => notes[key] && !inlineKeys.has(key))
    .map(key => renderFootnote(notes[key], `[${numbered.indexOf(key) + 1}]`, popupBase + ++index))
    .join('');
  const margin = item.margem ? `<small class="verse-margin">À margem — ${item.margem}</small>` : '';
  const number = item.n === 0 ? '' : (item.numeroImpresso ?? item.n);
  return `<span class="vnum"><a href="#${verseId}" name="${name}" onclick="onVerseNumberClick(event,${item.n});return false;">${escapeHtmlAttr(number)}</a></span>${text}${endnotes}${margin}`;
}

export function renderChapterHtml(chapter, prefix = 'main') {
  if (!chapter?.versiculos) return '';
  const notes = chapter.notas || {};
  const numbered = numberedNotes(chapter);
  const verses = chapter.versiculos.filter(item => item.tipo !== 'bio');
  const bios = chapter.versiculos.filter(item => item.tipo === 'bio');
  return [
    ...verses.map(item => `<p class="verse" id="v-${item.n}" data-v="${item.n}">${renderVerseHtml(item, notes, numbered, prefix)}</p>`),
    ...bios.map(item => `<div class="bio"><div class="bio-title">${escapeHtmlAttr(item.titulo)}</div><p>${item.texto}</p></div>`),
  ].join('\n');
}

export function dismissFootnote(restoreFocus = false) {
  const popup = document.querySelector('.fn-popup.active');
  if (!popup) return;
  popup.classList.remove('active');
  const trigger = popup.previousElementSibling;
  trigger.setAttribute('aria-expanded', 'false');
  if (restoreFocus) trigger.focus();
}

function positionFootnote(popup) {
  const left = popup.previousElementSibling.getBoundingClientRect().left;
  const right = document.documentElement.clientWidth - 10;
  const offset = Math.max(10 - left, Math.min(0, right - left - popup.offsetWidth));
  popup.style.setProperty('--note-left', `${offset}px`);
}

export function bindFootnotes() {
  document.addEventListener('click', event => {
    const scan = event.target.closest('.fn-scan-toggle');
    if (scan) {
      const panel = document.getElementById(scan.getAttribute('aria-controls'));
      panel.hidden = !panel.hidden;
      scan.setAttribute('aria-expanded', String(!panel.hidden));
      scan.textContent = panel.hidden ? 'Ver linha ampliada' : 'Recolher linha ampliada';
      return;
    }
    const trigger = event.target.closest('.fn-toggle');
    if (trigger) {
      const open = trigger.getAttribute('aria-expanded') === 'false';
      dismissFootnote();
      if (open) {
        const popup = document.getElementById(trigger.getAttribute('aria-controls'));
        trigger.setAttribute('aria-expanded', 'true');
        popup.classList.add('active');
        positionFootnote(popup);
      }
    } else if (event.target.closest('.fn-close')) {
      dismissFootnote(true);
    } else if (!event.target.closest('.fn-popup')) {
      dismissFootnote();
    }
  });
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape') dismissFootnote(true);
  });
  window.addEventListener('resize', () => {
    const popup = document.querySelector('.fn-popup.active');
    if (popup) positionFootnote(popup);
  });
}

export function versePlainText(verse) {
  const template = document.createElement('template');
  template.innerHTML = verse?.texto || '';
  return template.content.textContent.trim();
}

function escapeHtmlAttr(str) {
  if (!str) return '';
  return String(str).replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

export { getChapterAssets } from './chapter.js';

export function renderChapterSummary(chapter, prefix) {
  const summaryHtml = escapeHtmlAttr(chapter.sumario)
    .replace(/&lt;(\/?(?:em|strong|i|b))&gt;/g, '<$1>');
  const note = chapter.notas?.[chapter.sumarioNota];
  return note ? summaryHtml + renderFootnote(note, '(*)', `popup_${prefix}_sumarioNota`) : summaryHtml;
}
