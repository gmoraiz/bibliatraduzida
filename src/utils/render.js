import { pdfLinks } from './chapter.js';

function correctionButton({ marker, id, direct, item, note }) {
  const label = escapeHtmlAttr(marker);
  if (direct) {
    return `<span class="fn-direct"><button type="button" class="fn-toggle fn-direct-toggle" aria-label="Ver trecho danificado ${label}" aria-expanded="false" aria-controls="${id}">${label}</button>${renderCorrection(item, id, note)}</span>`;
  }
  return `<button type="button" class="fn-correction" aria-label="Ver trecho danificado ${label}" aria-expanded="false" aria-controls="${id}">${label}</button>`;
}

function linkCorrections(html, remaining) {
  if (!remaining.length) return html;
  // Preserve note calls and HTML tags. Only bracketed text can identify a correction.
  return html.replace(/<sup data-nota="[\w-]+">[\s\S]*?<\/sup>|<[^>]+>|\[[^\[\]<>]+\]/g, token => {
    const index = remaining.findIndex(ref => ref.marker === token);
    if (index < 0) return token;
    return correctionButton(remaining.splice(index, 1)[0]);
  });
}

function renderCorrection(correction, id, directNote) {
  const { sugestao, imagem, pdf, local, descricao, explicacao, fonte } = correction;
  const imageUrl = escapeHtmlAttr(imagem);
  const sourceTitle = escapeHtmlAttr(fonte?.titulo);
  const source = /^(?:https?:\/\/|\/(?:edicoes|pdfs)\/)/i.test(fonte?.url) ? `<a href="${escapeHtmlAttr(pdfLinks(fonte.url))}" target="_blank" rel="noopener noreferrer">${sourceTitle}</a>` : sourceTitle;
  const page = pdf ? `<a href="${escapeHtmlAttr(pdfLinks(pdf))}" target="_blank" rel="noopener">Ver página no PDF</a> · ` : '';
  const title = sugestao ? `Sugestão editorial [${escapeHtmlAttr(sugestao)}]` : 'Trecho apagado';
  const context = directNote?.texto && directNote.texto !== explicacao ? `<span>${pdfLinks(directNote.texto)}</span>` : '';
  return `<span class="${directNote ? 'fn-popup' : 'fn-editorial'}" id="${id}" role="region" aria-labelledby="${id}_titulo" ${directNote ? '' : 'hidden'}>
    <span class="fn-editorial-heading"><strong id="${id}_titulo">${title}</strong><button type="button" class="${directNote ? 'fn-close' : 'fn-editorial-close'}" aria-label="Fechar imagem do trecho danificado">✕</button></span>
    <span class="fn-evidence${directNote ? ' fn-body' : ''}"><img src="${imageUrl}" alt="${escapeHtmlAttr(descricao)}" loading="lazy">
    ${context}
    <span>${escapeHtmlAttr(local)}</span><span>${escapeHtmlAttr(explicacao)} ${source}</span>
    <span>${page}<a href="${imageUrl}" target="_blank" rel="noopener">Abrir imagem em tamanho integral</a></span></span></span>`;
}

function directRefs(note, popupId) {
  return (note?.correcoes || []).map((item, index) => ({
    item, note, direct: true, id: `${popupId}_linha_${index + 1}`,
    marker: `[${item.sugestao || 'trecho apagado'}]`,
  }));
}

function legacyEditorialCall(label, note, passage) {
  if (!['[ed.]', '(ed.)'].includes(label) || !note?.correcoes?.length) return false;
  // Keep the existing note accessible if even one photograph lacks a passage link.
  for (const item of note.correcoes) {
    const marker = `[${item.sugestao || 'trecho apagado'}]`;
    if (!passage.includes(marker)) return false;
    passage = passage.replace(marker, '');
  }
  return true;
}

export function renderFootnote(note, label, popupId, inline = false, passageRefs = []) {
  const id = escapeHtmlAttr(popupId);
  const refs = (note.correcoes || []).map((item, index) => ({
    item, id: `${id}_linha_${index + 1}`, marker: `[${item.sugestao || 'trecho apagado'}]`,
  }));
  passageRefs.push(...refs);
  const remaining = [...refs];
  const heading = linkCorrections(note.rotulo, remaining);
  const body = linkCorrections(pdfLinks(note.texto), remaining);
  // When the bracket is in the verse, also offer its photograph from the editorial note.
  const otherLinks = remaining.map(ref => ' ' + correctionButton(ref)).join('');
  const panels = refs.map(ref => renderCorrection(ref.item, ref.id)).join('');
  return `<sup class="fnref${inline ? ' fn-inline' : ''}"><button type="button" class="fn-toggle" aria-expanded="false" aria-controls="${id}">${label}</button><span class="fn-popup" id="${id}"><button type="button" class="fn-close" aria-label="Fechar nota">✕</button><span class="fn-body"><span class="fn-label">${heading}</span> — <span>${body}${otherLinks}</span></span>${panels}</span></sup>`;
}

function endnoteKeys(item) {
  return [item.nota, item.notas].flat().flatMap(value =>
    typeof value === 'string' ? value.split(',').map(key => key.trim()).filter(Boolean) : []
  );
}

export function numberedNotes(chapter) {
  return [...new Set([...(chapter?.versiculos || []), ...(chapter?.bis?.versiculos || [])].flatMap(endnoteKeys)
    .filter(key => chapter.notas?.[key]))];
}

export function readingVerses(chapter) {
  const verses = [];
  let headings = [];
  for (const section of [chapter, chapter?.bis].filter(Boolean)) {
    const offset = verses[verses.length - 1]?.n || 0;
    const isSecondSection = section === chapter.bis;
    if (isSecondSection && (section.titulo || section.sumario || section.sumarioNota)) headings.push({ section });
    for (const item of section.versiculos || []) {
      if (item.tipo === 'bio') continue;
      if (item.tipo === 'estrofe') {
        headings.push(item);
        continue;
      }
      const verse = isSecondSection ? {
        ...item, n: offset + item.n, numeroImpresso: item.numeroImpresso ?? item.n,
        secao: section.titulo || 'segunda parte',
      } : item;
      verses.push(headings.length ? { ...verse, headings } : verse);
      headings = [];
    }
  }
  return verses;
}

// Na Vulgata, os nomes das vozes do Cântico vêm entre sinais angulares.
function verseMarkup(text = '') {
  return text.replace(/<(Sponsa|Sponsus|Chorus(?: Fratrum| Adolescentularum)?)>/g, '&lt;$1&gt;');
}

export function renderVerseHtml(item, notes, numbered, prefix, comparison = false, chapterUrl = '') {
  const verseId = `v${item.n}`;
  const name = comparison ? `${verseId}_${prefix}` : verseId;
  const popupBase = `popup_${prefix}_${verseId}_`;
  let index = 0;
  const inlineKeys = new Set();
  const editorialRefs = directRefs(notes[item.notaEditorial], popupBase + 'ed');
  const passageRefs = [];
  const source = verseMarkup(item.texto || '');
  const calls = /<sup data-nota="([\w-]+)">([\s\S]*?)<\/sup>/g;
  const passage = source.replace(calls, '') + (item.margem || '');
  const inlineNotes = Array.from(source.matchAll(calls), ([, key, label]) => {
    if (!notes[key]) return label;
    inlineKeys.add(key);
    if (legacyEditorialCall(label, notes[key], passage)) {
      editorialRefs.push(...directRefs(notes[key], popupBase + ++index));
      return '';
    }
    return renderFootnote(notes[key], label, popupBase + ++index, true, passageRefs);
  });
  const endnotes = endnoteKeys(item)
    .filter(key => notes[key] && !inlineKeys.has(key))
    .map(key => renderFootnote(notes[key], `[${numbered.indexOf(key) + 1}]`, popupBase + ++index, false, passageRefs))
    .join('');
  let callIndex = 0;
  passageRefs.unshift(...editorialRefs);
  const text = linkCorrections(source, passageRefs).replace(calls, () => inlineNotes[callIndex++]);
  if (item.tipo === 'estrofe') {
    const title = `<em>${escapeHtmlAttr(item.titulo)}</em>`;
    const note = text + endnotes;
    return (item.chamadaAntes ? [note, title] : [title, note]).filter(Boolean).join(' ');
  }
  const margin = item.margem ? `<small class="verse-margin"><strong>À margem</strong> ${linkCorrections(item.margem, passageRefs)}</small>` : '';
  const number = item.n === 0 ? '' : (item.numeroImpresso ?? item.n);
  const headings = (item.headings || []).map((heading, i) => {
    const key = `${prefix}_${verseId}_h${i}`;
    if (heading.section) {
      const { titulo, tituloEmItalico, ...section } = heading.section;
      const summary = renderChapterSummary({ ...section, notas: notes }, key);
      const element = tituloEmItalico ? 'em' : 'strong';
      const title = titulo ? `<${element}>${escapeHtmlAttr(titulo)}</${element}>` : '';
      return [title, summary].filter(Boolean).join('<br>') + '<br>';
    }
    return renderVerseHtml({ ...heading, n: item.n }, notes, numbered, key, comparison) + '<br>';
  }).join('');
  const link = chapterUrl
    ? `href="${escapeHtmlAttr(chapterUrl)}?v=${item.n}" aria-label="Abrir versículo ${escapeHtmlAttr(number)} no capítulo"`
    : `href="#${verseId}" name="${name}" onclick="onVerseNumberClick(event,${item.n});return false;"`;
  return `${headings}<span class="vnum"><a ${link}>${escapeHtmlAttr(number)}</a></span>${text}${endnotes}${margin}`;
}

export function renderChapterHtml(chapter, prefix = 'main') {
  if (!chapter?.versiculos) return '';
  const notes = chapter.notas || {};
  const numbered = numberedNotes(chapter);
  const verses = readingVerses(chapter);
  const bios = chapter.versiculos.filter(item => item.tipo === 'bio');
  return [
    ...verses.map(item => `<p class="verse" id="v-${item.n}" data-v="${item.n}">${renderVerseHtml(item, notes, numbered, prefix)}</p>`),
    ...bios.map(item => `<div class="bio"><div class="bio-title">${escapeHtmlAttr(item.titulo)}</div><p>${pdfLinks(item.texto)}</p></div>`),
  ].join('\n');
}

export function dismissFootnote(restoreFocus = false) {
  closeCorrection();
  const popup = document.querySelector('.fn-popup.active');
  if (!popup) return;
  popup.classList.remove('active');
  const trigger = popup.previousElementSibling;
  trigger.setAttribute('aria-expanded', 'false');
  if (restoreFocus) trigger.focus();
}

let activeCorrection;

function setCorrectionExpanded(panel, expanded) {
  panel.hidden = !expanded;
  updateSheetScroll(panel.closest('.fn-popup'));
  for (const button of document.querySelectorAll(`.fn-correction[aria-controls="${CSS.escape(panel.id)}"]`)) {
    button.setAttribute('aria-expanded', String(expanded));
  }
}

function closeCorrection(restoreFocus = false) {
  if (!activeCorrection) return;
  const { panel, button } = activeCorrection;
  setCorrectionExpanded(panel, false);
  if (restoreFocus) button.focus();
  activeCorrection = null;
}

function openFootnote(popup) {
  dismissFootnote();
  popup.previousElementSibling.setAttribute('aria-expanded', 'true');
  popup.classList.add('active');
  const evidenceImage = popup.querySelector('.fn-body.fn-evidence img');
  if (evidenceImage) evidenceImage.loading = 'eager';
  popup.querySelector('.fn-body').scrollTop = 0;
  positionFootnote(popup);
  updateSheetScroll(popup);
}

// Indicador de rolagem próprio: as barras nativas do celular somem
// quando o texto está parado e não avisam que a nota continua.
function updateSheetScroll(popup) {
  const body = popup?.querySelector('.fn-body');
  if (!body) return;
  const overflow = body.scrollHeight - body.clientHeight;
  popup.classList.toggle('is-scrollable', overflow > 1);
  if (overflow <= 1) return;
  popup.classList.toggle('at-end', body.scrollTop >= overflow - 1);
  let bar = popup.querySelector(':scope > .fn-scrollbar');
  if (!bar) {
    bar = document.createElement('span');
    bar.className = 'fn-scrollbar';
    bar.setAttribute('aria-hidden', 'true');
    bar.innerHTML = '<span class="fn-scrollthumb"></span>';
    popup.append(bar);
  }
  // A trilha começa abaixo do botão de fechar.
  const close = popup.querySelector(':scope > .fn-close');
  const top = Math.max(body.offsetTop + 10, close ? close.offsetTop + close.offsetHeight + 6 : 0);
  const track = Math.max(0, body.offsetTop + body.clientHeight - 12 - top);
  const thumb = Math.min(track, Math.max(32, track * body.clientHeight / body.scrollHeight));
  bar.style.top = `${top}px`;
  bar.style.height = `${track}px`;
  bar.firstChild.style.height = `${thumb}px`;
  bar.firstChild.style.transform = `translateY(${(track - thumb) * body.scrollTop / overflow}px)`;
}

function positionFootnote(popup) {
  const left = popup.previousElementSibling.getBoundingClientRect().left;
  const right = document.documentElement.clientWidth - 10;
  const offset = Math.max(10 - left, Math.min(0, right - left - popup.offsetWidth));
  popup.style.setProperty('--note-left', `${offset}px`);
}

export function bindFootnotes() {
  document.addEventListener('click', event => {
    const button = event.target.closest('.fn-correction');
    if (button) {
      const panel = document.getElementById(button.getAttribute('aria-controls'));
      const open = panel.hidden;
      closeCorrection();
      if (open) {
        const popup = panel.closest('.fn-popup');
        if (!popup.classList.contains('active')) openFootnote(popup);
        setCorrectionExpanded(panel, true);
        activeCorrection = { panel, button };
        panel.querySelector('.fn-evidence').scrollTop = 0;
        if (popup.contains(button)) button.scrollIntoView({ block: 'nearest' });
        panel.querySelector('.fn-editorial-close').focus();
        panel.scrollIntoView({ block: 'nearest' });
      }
      return;
    }
    if (event.target.closest('.fn-editorial-close')) {
      closeCorrection(true);
      return;
    }
    const trigger = event.target.closest('.fn-toggle');
    if (trigger) {
      if (trigger.getAttribute('aria-expanded') === 'true') dismissFootnote();
      else openFootnote(document.getElementById(trigger.getAttribute('aria-controls')));
    } else if (event.target.closest('.fn-close')) {
      dismissFootnote(true);
    } else if (!event.target.closest('.fn-popup')) {
      dismissFootnote();
    }
  });
  document.addEventListener('keydown', event => {
    if (event.key !== 'Escape' || !document.querySelector('.fn-popup.active')) return;
    event.stopPropagation();
    if (activeCorrection) closeCorrection(true);
    else dismissFootnote(true);
  }, true);
  window.addEventListener('resize', () => {
    const popup = document.querySelector('.fn-popup.active');
    if (popup) {
      positionFootnote(popup);
      updateSheetScroll(popup);
    }
  });
  // Eventos de rolagem e de carga de imagem não sobem: capturados no documento.
  const refreshScroll = event => {
    const popup = event.target.closest?.('.fn-popup.active');
    if (popup) updateSheetScroll(popup);
  };
  document.addEventListener('scroll', refreshScroll, true);
  document.addEventListener('load', refreshScroll, true);
  bindSheetDrag();
}

// No celular a nota abre como painel inferior: arrastar para baixo fecha.
const SHEET_MEDIA = '(max-width: 1024px)';
const SHEET_CLOSE_DISTANCE = 80;

function bindSheetDrag() {
  let drag = null;
  document.addEventListener('touchstart', event => {
    const popup = event.target.closest('.fn-popup.active');
    if (!popup || event.touches.length !== 1 || !window.matchMedia(SHEET_MEDIA).matches) return;
    // Enquanto o texto da nota estiver rolado, o gesto rola o texto.
    const scroller = event.target.closest('.fn-body, .fn-evidence');
    if (scroller && scroller.scrollTop > 0) return;
    drag = { popup, startY: event.touches[0].clientY, distance: 0 };
  }, { passive: true });
  document.addEventListener('touchmove', event => {
    if (!drag) return;
    drag.distance = Math.max(0, event.touches[0].clientY - drag.startY);
    drag.popup.style.transition = 'none';
    drag.popup.style.transform = drag.distance ? `translateY(${drag.distance}px)` : '';
  }, { passive: true });
  const end = () => {
    if (!drag) return;
    const { popup, distance } = drag;
    drag = null;
    popup.style.transition = '';
    popup.style.transform = '';
    if (distance > SHEET_CLOSE_DISTANCE) dismissFootnote();
  };
  document.addEventListener('touchend', end);
  document.addEventListener('touchcancel', end);
}

export function versePlainText(verse, notes = {}) {
  const template = document.createElement('template');
  template.innerHTML = verseMarkup(verse?.texto || '');
  for (const sup of template.content.querySelectorAll('sup[data-nota]')) {
    if (legacyEditorialCall(sup.textContent, notes[sup.dataset.nota], verse.texto + (verse.margem || ''))) sup.remove();
  }
  for (const br of template.content.querySelectorAll('br')) br.replaceWith(' ');
  return template.content.textContent.trim();
}

function escapeHtmlAttr(str) {
  if (!str) return '';
  return String(str).replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

export { getChapterAssets } from './chapter.js';

function headingMarkup(text) {
  return escapeHtmlAttr(text)
    .replace(/&lt;(\/?(?:em|strong|i|b))&gt;/g, '<$1>');
}

export function renderChapterTitleNote(chapter, prefix) {
  const note = chapter.tituloNota && chapter.notas?.[chapter.tituloNota];
  if (!note) return '';
  const label = headingMarkup(chapter.tituloNotaSinal || note.rotulo);
  return renderFootnote(note, label, `popup_${prefix}_tituloNota`, true);
}

export function renderChapterSummary(chapter, prefix) {
  const summaryHtml = headingMarkup(chapter.sumario);
  const note = chapter.notas?.[chapter.sumarioNota];
  if (!note) return summaryHtml;
  if (legacyEditorialCall(chapter.sumarioNotaSinal, note, chapter.sumario)) {
    return linkCorrections(summaryHtml, directRefs(note, `popup_${prefix}_sumarioNota`));
  }
  const refs = [];
  const footnote = renderFootnote(note, escapeHtmlAttr(chapter.sumarioNotaSinal || '(*)'), `popup_${prefix}_sumarioNota`, false, refs);
  return linkCorrections(summaryHtml, refs) + footnote;
}
