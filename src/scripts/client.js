// ══════════════════════════════════════════════════════════════
//  CLIENT-SIDE JS FOR ASTRO STATIC PAGES
//  Adapted from app.js - reads pageData embedded in page
// ══════════════════════════════════════════════════════════════

import { bindFootnotes, getChapterAssets, numberedNotes, readingVerses, renderChapterSummary, renderChapterTitleNote, renderVerseHtml, versePlainText } from '../utils/render.js';

import { addRemoveComparisonButton, configureComparisonPicker, parseComparison } from '../utils/comparison.js';
import { initChapterSwipe } from './chapter-swipe.js';
import { initFloatingTools } from './floating-tools.js';
import { initBookPicker, initReaderNavigation } from './reader-navigation.js';
import { readingPosition, restorePosition, trackReading } from './reading-position.js';
import { populateReader } from './offline-reader.js';
import { showLoading, skeleton } from './loading.js';
import { shareLink } from './share-link.js';
import { registrar } from './estatisticas.js';

const THEME_STORAGE_KEY = 'biblia:theme';
const THEME_ICON_MOON = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M20.8 14.5A9 9 0 1 1 9.5 3.2A8.5 8.5 0 0 0 20.8 14.5Z"/></svg>';
const THEME_ICON_SUN = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" aria-hidden="true"><path d="M17 12A5 5 0 1 1 7 12A5 5 0 1 1 17 12M12 2V4M12 20V22M2 12H4M20 12H22M5 5L6.4 6.4M17.6 17.6L19 19M5 19L6.4 17.6M17.6 6.4L19 5"/></svg>';
const INSTALL_POPUP_STORAGE_KEY = 'biblia:hide-install-popup-until';
const PLAY_STORAGE_KEY = 'biblia:hide-google-play-until';
const INSTALL_POPUP_DISMISS_DAYS = 7;
const INSTALL_POPUP_MODE_NATIVE = 'native';
const INSTALL_POPUP_MODE_IOS_MANUAL = 'ios-manual';
const MOBILE_PDF_INITIAL_SCALE = 1;
const comparisonVerses = new WeakMap();

// Read page data embedded by Astro
populateReader(document, location.href);
let pageData = {};
try {
  const el = document.getElementById('page-data');
  if (el) pageData = JSON.parse(el.textContent || '{}');
} catch (_) {}

// PDF viewer state (per viewer key: 'inline' or 'modal')
const pdfViewers = {
  inline: createPdfViewerState(),
  modal: createPdfViewerState(),
};


let pdfModalHistoryActive = false;
let ignoreNextModalPopstate = false;
let pdfModalGesturesBound = false;
let pdfPinchGesturesBound = false;
let pdfPinchState = null;
let deferredInstallPrompt = null;

// ── THEME ──────────────────────────────────────────────────────

function applyTheme(theme) {
  const isDark = theme === 'dark';
  document.body.classList.toggle('dark-mode', isDark);
  const btn = document.getElementById('theme-toggle-btn');
  if (!btn) return;
  const label = isDark ? 'Ativar tema claro' : 'Ativar tema escuro';
  btn.innerHTML = (isDark ? THEME_ICON_SUN : THEME_ICON_MOON) + (btn.closest('#topbar') ? label : '');
  document.querySelector('meta[name="theme-color"]').content = getComputedStyle(document.body).getPropertyValue('--paper').trim();
  // Na barra o próprio nome diz a ação. Informar também o estado contradiz o leitor de tela.
  if (btn.hasAttribute('aria-pressed')) btn.setAttribute('aria-pressed', String(isDark));
  btn.title = label;
}

function initTheme() {
  let saved = null;
  try { saved = localStorage.getItem(THEME_STORAGE_KEY); } catch (_) {}
  applyTheme(saved === 'dark' ? 'dark' : 'light');
}

function toggleDarkMode() {
  const next = document.body.classList.contains('dark-mode') ? 'light' : 'dark';
  applyTheme(next);
  try { localStorage.setItem(THEME_STORAGE_KEY, next); } catch (_) {}
}

// ── INSTALL POPUP ─────────────────────────────────────────────

function isIOSMobile() {
  const ua = navigator.userAgent || '';
  return /iP(hone|ad|od)/.test(ua) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
}

function isRunningStandaloneMode() {
  return Boolean(
    (window.matchMedia && window.matchMedia('(display-mode: standalone)').matches) ||
    (window.navigator && window.navigator.standalone === true)
  );
}

function parseInstallDismissUntil(key = INSTALL_POPUP_STORAGE_KEY) {
  try {
    const raw = localStorage.getItem(key);
    const n = Number.parseInt(raw || '', 10);
    return Number.isFinite(n) ? n : 0;
  } catch (_) { return 0; }
}

function dismissInstallPopupForDays(days, key = INSTALL_POPUP_STORAGE_KEY) {
  try {
    localStorage.setItem(key, String(Date.now() + (Math.max(1, days) * 86400000)));
  } catch (_) {}
}

function canShowInstallPopup() {
  return !isRunningStandaloneMode() && parseInstallDismissUntil() < Date.now();
}

function setInstallPopupContent(mode) {
  const popup = document.getElementById('install-popup');
  const textEl = popup ? popup.querySelector('.install-popup-text') : null;
  const installBtn = document.getElementById('install-popup-install');
  const closeBtn = document.getElementById('install-popup-close');
  if (!popup || !textEl || !installBtn || !closeBtn) return;
  popup.dataset.installMode = mode;
  if (mode === INSTALL_POPUP_MODE_IOS_MANUAL) {
    textEl.innerHTML = 'Instale o app <strong>Bíblia Traduzida</strong>. No iPhone/iPad, toque em <strong>Compartilhar</strong> e depois em <strong>Adicionar à Tela de Início</strong>.';
    installBtn.textContent = 'Entendi';
    closeBtn.textContent = 'Não mostrar novamente';
  } else {
    textEl.innerHTML = 'Instale o app <strong>Bíblia Traduzida</strong> para retomar a leitura ao abrir.';
    installBtn.textContent = 'Instalar';
    closeBtn.textContent = 'Agora não';
  }
}

function setInstallPopupVisibility(visible) {
  const popup = document.getElementById('install-popup');
  if (!popup) return;
  popup.hidden = !visible;
}

function showInstallPopup(mode) {
  setInstallPopupContent(mode);
  setInstallPopupVisibility(true);
  registrar('painel_aberto', 'instalacao', 'exibido', mode === INSTALL_POPUP_MODE_NATIVE ? 'nativo' : 'manual');
}

async function promptInstallApp() {
  if (!deferredInstallPrompt) return;
  try {
    await deferredInstallPrompt.prompt();
    const choice = await deferredInstallPrompt.userChoice;
    if (choice.outcome === 'dismissed') registrar('resultado_fluxo', 'instalacao', 'cancelar', 'nativo');
  } catch { registrar('erro_fluxo', 'instalacao', 'falha', 'nativo'); }
  deferredInstallPrompt = null;
  setInstallPopupVisibility(false);
}

function showPlayBadges(selector, onClick) {
  for (const template of document.querySelectorAll(selector)) {
    if (onClick) template.content.querySelector('a').addEventListener('click', onClick);
    template.replaceWith(template.content);
  }
}

function initInstallPopup() {
  const installBtn = document.getElementById('install-popup-install');
  const closeBtn = document.getElementById('install-popup-close');
  const popup = document.getElementById('install-popup');
  if (!installBtn || !closeBtn || !popup) return;

  // A oferta da loja independe da instalação e da dispensa do PWA.
  if (navigator.userAgentData?.platform === 'Android' || /Android/i.test(navigator.userAgent)) {
    window.addEventListener('beforeinstallprompt', event => event.preventDefault());
    const hide = action => {
      registrar('acao_recurso', 'instalacao', action, 'google_play');
      dismissInstallPopupForDays(INSTALL_POPUP_DISMISS_DAYS, PLAY_STORAGE_KEY);
      popup.hidden = true;
    };
    const refresh = () => {
      const visible = navigator.onLine && parseInstallDismissUntil(PLAY_STORAGE_KEY) < Date.now();
      if (visible && popup.hidden) registrar('painel_aberto', 'instalacao', 'exibido', 'google_play');
      popup.hidden = !visible;
    };
    popup.dataset.installMode = 'play';
    popup.querySelector('.install-popup-text').innerHTML = 'Baixe o app <strong>Bíblia Traduzida</strong> no Google Play e leia as quatro edições sem internet.';
    installBtn.hidden = true;
    closeBtn.addEventListener('click', () => hide('dispensar'));
    showPlayBadges('template[data-play-badge]', () => hide('iniciar'));
    window.addEventListener('online', refresh);
    window.addEventListener('offline', refresh);
    window.addEventListener('pageshow', refresh);
    refresh();
    return;
  }

  // No computador o leitor pode enviar o app para o celular. O iPad também
  // pode se identificar como Mac, por isso conferimos o toque em isIOSMobile.
  const ios = isIOSMobile();
  if (!ios && !document.getElementById('home-page') && !navigator.userAgentData?.mobile && /Windows|Macintosh|X11|CrOS/i.test(navigator.userAgent)) {
    showPlayBadges('.site-footer template[data-play-badge]');
  }

  // Nas demais plataformas, manter o convite do navegador apenas nos capítulos.
  if (!document.querySelector('.chapter-page')) return;
  setInstallPopupContent(INSTALL_POPUP_MODE_NATIVE);
  setInstallPopupVisibility(false);

  installBtn.addEventListener('click', () => {
    const mode = popup.dataset.installMode || INSTALL_POPUP_MODE_NATIVE;
    registrar('acao_recurso', 'instalacao', mode === INSTALL_POPUP_MODE_NATIVE ? 'iniciar' : 'entendi', 'convite');
    if (mode === INSTALL_POPUP_MODE_IOS_MANUAL) {
      dismissInstallPopupForDays(1);
      setInstallPopupVisibility(false);
      return;
    }
    promptInstallApp();
  });

  closeBtn.addEventListener('click', () => {
    registrar('acao_recurso', 'instalacao', 'dispensar', 'convite');
    const mode = popup.dataset.installMode || INSTALL_POPUP_MODE_NATIVE;
    dismissInstallPopupForDays(mode === INSTALL_POPUP_MODE_IOS_MANUAL ? 3650 : INSTALL_POPUP_DISMISS_DAYS);
    setInstallPopupVisibility(false);
  });

  if (ios && canShowInstallPopup()) showInstallPopup(INSTALL_POPUP_MODE_IOS_MANUAL);

  window.addEventListener('beforeinstallprompt', (event) => {
    event.preventDefault();
    deferredInstallPrompt = event;
    if (canShowInstallPopup()) showInstallPopup(INSTALL_POPUP_MODE_NATIVE);
  });

  window.addEventListener('appinstalled', () => {
    registrar('resultado_fluxo', 'instalacao', 'sucesso', 'nativo');
    deferredInstallPrompt = null;
    setInstallPopupVisibility(false);
    dismissInstallPopupForDays(3650);
  });
}

// ── SERVICE WORKER ────────────────────────────────────────────

async function registerPwaServiceWorker() {
  if (import.meta.env.DEV || !('serviceWorker' in navigator)) return;
  const workers = navigator.serviceWorker;
  let controlled = Boolean(workers.controller);
  workers.addEventListener('controllerchange', () => {
    if (!workers.controller) return;
    if (!controlled) {
      controlled = true;
      // O primeiro acesso por link direto ocorreu antes da ativação do serviço.
      if (location.pathname !== '/') fetch(location.pathname).catch(() => {});
      for (const id of compareEditionIds) {
        fetch(`/edicoes/${id}/${pageData.book}/${pageData.chapter}.json`).catch(() => {});
      }
      return;
    }
    const notice = document.createElement('div');
    notice.className = 'update-notice';
    notice.setAttribute('role', 'status');
    notice.textContent = 'Aplicativo atualizado. As mudanças aparecem ao navegar.';
    document.body.append(notice);
    setTimeout(() => notice.remove(), 6000);
  });
  try {
    const registration = await workers.register('/service-worker.js', { scope: '/', updateViaCache: 'none' });
    if (document.getElementById('home-page')) {
      const check = () => registration.update().catch(() => {});
      window.addEventListener('online', check);
      window.addEventListener('pageshow', event => { if (event.persisted) check(); });
      document.addEventListener('visibilitychange', () => {
        if (!document.hidden && navigator.onLine) check();
      });
    }
  } catch (e) {
    console.warn('SW registration failed:', e);
  }
}

// ── VERSE CLICK ───────────────────────────────────────────────

function clearVerseMark() {
  document.querySelectorAll('.verse.verse-marked').forEach(el => el.classList.remove('verse-marked'));
}

function highlightSelectedVerses(verseNumber) {
  clearVerseMark();
  if (!verseNumber) return;
  const main = document.querySelector(`#content .verse[data-v="${verseNumber}"]`);
  if (main) main.classList.add('verse-marked');
  document.querySelectorAll(`#compare-grid .compare-verse[data-v="${verseNumber}"]`).forEach(el => el.classList.add('verse-marked'));
}

async function onVerseNumberClick(e, verseNumber) {
  if (e) e.preventDefault();
  const n = Number.parseInt(String(verseNumber), 10);
  if (!Number.isFinite(n) || n <= 0) return;
  highlightSelectedVerses(n);

  // Update URL with verse via query string, preserving compare mode if active
  const url = new URL(window.location);
  url.searchParams.set('v', String(n));
  window.history.replaceState(null, '', url.toString());

  // Share
  const cell = e?.currentTarget?.closest('.cg-cell');
  const compared = comparisonVerses.get(cell);
  const verse = compared?.item || readingVerses(pageData.chapterData).find(v => v.n === n);
  const text = versePlainText(verse, compared?.notas || pageData.chapterData.notas);
  const bookTitle = pageData.bookTitulo || '';
  const section = verse?.secao ? ` (${verse.secao})` : '';
  const ref = `${bookTitle} ${pageData.chapter}${section}, ${verse?.numeroImpresso ?? n}`;
  const shareText = text ? `${ref} — ${text}` : ref;
  return shareLink('Bíblia Sagrada', window.location.href, 'versiculo', shareText);
}

// ── EDITION SELECTOR ──────────────────────────────────────────

function onEditionChange(editionId) {
  const edition = pageData.editions.find(e => e.id === editionId);
  if (!edition || editionId === pageData.edition) return;
  const path = edition.hasBook ? `/${editionId}/${pageData.book}/${pageData.chapter}/` : edition.startUrl;
  if (!path) return;
  const url = new URL(path, window.location.href);
  const ids = compareEditionIds.filter(id => id !== editionId);
  if (ids.length) url.searchParams.set('compare', ids.join(','));
  if (edition.hasBook) {
    const { verse } = readingPosition(compareEditionIds);
    if (verse) url.hash = 'ler-' + verse;
  }
  registrar('navegacao', 'leitura', 'trocar_edicao', 'edicao');
  window.location.href = url.href;
}

// ── COMPARE MODE ──────────────────────────────────────────────

function getPanelIconByLabel(label) {
  return label === 'Ver no Wikisource' ? '🔗' : '📄';
}

function renderCompareGrid(ch1, bookDir1, compareEntries) {
  const grid = document.getElementById('compare-grid');
  if (!grid) return;
  grid.innerHTML = '';

  if (!ch1) {
    grid.innerHTML = '<p class="error-msg" style="grid-column:1/-1">Capítulo não encontrado.</p>';
    return;
  }

  const numCols = 1 + compareEntries.length;
  grid.style.setProperty('--columns', numCols);
  const currentEdition = (pageData.editions || []).find(e => e.id === pageData.edition);

  const makeHeaderCell = (ed, ch, bookDir) => {
    const div = document.createElement('div');
    div.className = 'cg-cell cg-header-cell';
    if (!ch) {
      div.innerHTML = `<div class="cg-edition-label">${ed?.edicao || ''}</div><div class="cg-summary-text compare-unavailable">Não disponível nesta edição</div>`;
      return div;
    }
    const prefix = `cg_${ed?.id || 'main'}_${ch.num}`;
    const titleNote = renderChapterTitleNote(ch, prefix);
    const chapterSummary = renderChapterSummary(ch, prefix);
    const { hasPdf, pdfUrl, pdfOldUrl } = getChapterAssets(`/${bookDir}`, ch.num);
    let buttonsHtml = '';
    if (ch.link) {
      buttonsHtml += `<button class="ver-original-btn" onclick="openPdfPanel('${ch.link}', 'Ver no Wikisource', 'link')">Ver no Wikisource</button>`;
    }
    if (hasPdf && pdfUrl) {
      const original = ed.id === 'figueiredo-original';
      buttonsHtml += `<button class="ver-original-btn" onclick="openPdfPanel('${original ? pdfOldUrl : pdfUrl}', 'Ver PDF ${original ? 'original' : '1950'}', '${original ? 'original' : 'recent'}')">Ver PDF</button>`;
    }
    const actionsHtml = buttonsHtml ? `<div class="chapter-header-actions">${buttonsHtml}</div>` : '';
    div.innerHTML = `<div class="cg-edition-label">${ed?.edicao || ''}</div>${titleNote}<div class="cg-summary-text">${chapterSummary}</div>${actionsHtml}`;
    const source = div.querySelector('.ver-original-btn');
    if (source) source.setAttribute('aria-label', source.textContent + ' · ' + ed.edicao);
    return div;
  };

  grid.appendChild(makeHeaderCell(currentEdition, ch1, bookDir1));
  for (const entry of compareEntries) {
    const ed = (pageData.editions || []).find(e => e.id === entry.editionId);
    const header = makeHeaderCell(ed, entry.ch, entry.bookDir);
    addRemoveComparisonButton(header, ed, removeComparison);
    grid.appendChild(header);
  }

  const rule = document.createElement('div');
  rule.className = 'cg-rule';
  grid.appendChild(rule);

  const allVersesList = [ch1, ...compareEntries.map(e => e.ch)].map(readingVerses);
  const allNotaKeys = [ch1, ...compareEntries.map(e => e.ch)].map(numberedNotes);
  const allBios = [ch1, ...compareEntries.map(e => e.ch)].map(ch =>
    ch ? ch.versiculos.filter(i => i.tipo === 'bio') : []
  );

  const allNums = [...new Set(allVersesList.flatMap(vs => vs.map(v => v.n)))].sort((a, b) => a - b);
  const editionLabels = [currentEdition, ...compareEntries.map(entry =>
    (pageData.editions || []).find(e => e.id === entry.editionId))].map(ed => ed?.edicao || '');

  for (const num of allNums) {
    for (let col = 0; col < numCols; col++) {
      const verses = allVersesList[col];
      const ch = col === 0 ? ch1 : compareEntries[col - 1].ch;
      const notas = ch?.notas || {};
      const notaKeys = allNotaKeys[col];
      const item = verses.find(v => v.n === num);
      const cell = document.createElement('div');
      cell.className = 'cg-cell';
      cell.dataset.col = String(col);
      if (item) {
        cell.dataset.edicao = editionLabels[col];
        comparisonVerses.set(cell, { item, notas });
        cell.innerHTML = `<p class="verse compare-verse" data-v="${item.n}">${renderVerseHtml(item, notas, notaKeys, `cg${col + 1}`, true)}</p>`;
        for (const number of cell.querySelectorAll('.vnum a')) {
          number.setAttribute('aria-label', editionLabels[col] + ', versículo ' + number.textContent);
        }
      }
      grid.appendChild(cell);
    }
    const divider = document.createElement('div');
    divider.className = 'cg-divider';
    grid.appendChild(divider);
  }

  const maxBios = Math.max(0, ...allBios.map(b => b.length));
  for (let i = 0; i < maxBios; i++) {
    for (let col = 0; col < numCols; col++) {
      const b = allBios[col][i];
      const bcell = document.createElement('div');
      bcell.className = 'cg-cell';
      if (b) bcell.innerHTML = `<div class="bio"><div class="bio-title">${b.titulo}</div><p>${b.texto}</p></div>`;
      grid.appendChild(bcell);
    }
    const bdivider = document.createElement('div');
    bdivider.className = 'cg-divider';
    grid.appendChild(bdivider);
  }
}

let compareEditionIds = [];
let syncComparisonPicker;

async function loadCompareChapter() {
  const grid = document.getElementById('compare-grid');
  if (!grid) return;

  grid.style.setProperty('--columns', compareEditionIds.length + 1);
  showLoading(grid, 'Carregando edições…', 9);
  for (const id of compareEditionIds) grid.append(skeleton(9));

  const ch1 = pageData.chapterData;
  const bookDir1 = pageData.bookDir;

  const selection = compareEditionIds;
  const compareEntries = await Promise.all(selection.map(async (compareEdId) => {
    const ed = (pageData.editions || []).find(e => e.id === compareEdId);
    if (!ed) return { editionId: compareEdId, ch: null, bookDir: null, error: 'Edição não encontrada' };

    const bookDir2 = `edicoes/${compareEdId}/${pageData.book}`;
    try {
      const res = await fetch(`/${bookDir2}/${pageData.chapter}.json`);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const ch2 = await res.json();
      return { editionId: compareEdId, ch: ch2, bookDir: bookDir2 };
    } catch (e) {
      return { editionId: compareEdId, ch: null, bookDir: null, error: e.message };
    }
  }));

  if (selection !== compareEditionIds) return;
  renderCompareGrid(ch1, bookDir1, compareEntries);
  checkEvidenceImages(grid);
  return Boolean(ch1 && compareEntries.every(entry => entry.ch));
}

function focusComparison() {
  const controls = document.querySelectorAll('[data-sheet="compare-picker"], #reader-menu summary');
  [...controls].find(control => control.offsetWidth)?.focus({ preventScroll: true });
}

function removeComparison(id) {
  setComparison(compareEditionIds.filter(selected => selected !== id), 'cabecalho');
  focusComparison();
}

// O leitor Compose reserva 15 vezes o corpo da fonte e 32 px para o número.
function updateComparisonLayout() {
  const area = document.getElementById('main-area');
  const columns = compareEditionIds.length + 1;
  const size = parseFloat(getComputedStyle(document.documentElement).fontSize);
  const stacked = columns > 1 && area.clientWidth + 32 < columns * (15 * 1.125 * size + 32);
  document.getElementById('content-wrapper').classList.toggle('stacked', stacked);
}

let comparisonAnchor;
async function setComparison(ids, origem = 'seletor') {
  if (origem !== 'link') {
    const etapa = !ids.length ? 'encerrar' : ids.length === pageData.editions.length - 1 ? 'todas'
      : ids.length > compareEditionIds.length ? 'adicionar' : 'remover';
    registrar('acao_recurso', 'comparacao', etapa, origem);
  }
  // A grade é reconstruída a cada seleção. Conserve o ponto da leitura mesmo
  // se a próxima opção for marcada antes de a anterior terminar de carregar.
  comparisonAnchor ??= readingPosition(compareEditionIds);
  compareEditionIds = ids;
  syncComparisonPicker(ids);
  const count = document.getElementById('compare-count');
  count.hidden = !ids.length;
  count.querySelector('span').textContent = '+' + ids.length;
  count.setAttribute('aria-label', 'Comparar edições, ' + ids.length + (ids.length === 1 ? ' adicional' : ' adicionais'));
  document.getElementById('compare-end').hidden = !ids.length;
  document.getElementById('compare-done').textContent = ids.length ? `Ler em ${ids.length + 1} edições` : 'Voltar à Bíblia';
  const area = document.getElementById('main-area');
  area.classList.toggle('compare', ids.length > 0);
  area.classList.toggle('single', ids.length === 0);
  updateComparisonLayout();

  const updateUrl = target => {
    if (ids.length) target.searchParams.set('compare', ids.join(','));
    else target.searchParams.delete('compare');
  };
  const url = new URL(window.location.href);
  updateUrl(url);
  window.history.replaceState(window.history.state, '', url.href);
  const links = document.querySelectorAll('#bottomnav .pager-link[href], #book-selector a[data-book-id]');
  for (const link of links) {
    const target = new URL(link.href);
    updateUrl(target);
    link.href = target.pathname + target.search;
  }

  if (ids.length) {
    const carregada = await loadCompareChapter();
    // Mudanças rápidas descartam a resposta anterior. Contar apenas a grade atual.
    if (ids !== compareEditionIds) return;
    if (carregada) {
      if (!area.hasAttribute('data-comparacao-exibida')) registrar('tela_aberta', 'comparacao', 'exibida', origem);
      area.setAttribute('data-comparacao-exibida', '');
      registrar('resultado_fluxo', 'comparacao', 'sucesso', origem);
    } else registrar('erro_fluxo', 'comparacao', 'incompleta', origem);
  } else {
    document.getElementById('compare-grid').replaceChildren();
    if (area.hasAttribute('data-comparacao-exibida')) registrar('tela_aberta', 'leitura', 'exibida', 'comparacao');
    area.removeAttribute('data-comparacao-exibida');
  }
  if (comparisonAnchor.y) restorePosition(comparisonAnchor, ids);
  comparisonAnchor = null;
}

// ── PDF VIEWER STATE ──────────────────────────────────────────

function createPdfViewerState() {
  return { pdfDoc: null, loadingTask: null, scale: 1, url: null, token: 0 };
}

function isPdfModalOpen() {
  return Boolean(document.getElementById('pdf-modal')?.classList.contains('open'));
}

let pdfLibrary;
function getPdfJsLib() {
  if (!pdfLibrary) {
    pdfLibrary = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      const base = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/';
      script.src = base + 'pdf.min.js';
      script.onload = () => {
        window.pdfjsLib.GlobalWorkerOptions.workerSrc = base + 'pdf.worker.min.js';
        resolve(window.pdfjsLib);
      };
      script.onerror = () => { pdfLibrary = null; reject(new Error('Requer internet')); };
      document.head.append(script);
    });
  }
  return pdfLibrary;
}

function getPdfViewerDom(viewerKey) {
  if (viewerKey === 'inline') {
    return {
      pages: document.getElementById('chapter-pdf-pages'),
      status: document.getElementById('chapter-pdf-status'),
      zoomLabel: document.getElementById('chapter-pdf-zoom-label'),
    };
  }
  if (viewerKey === 'modal') {
    return {
      pages: document.getElementById('modal-pdf-pages'),
      status: document.getElementById('modal-pdf-status'),
      zoomLabel: document.getElementById('modal-pdf-zoom-label'),
    };
  }
  return null;
}

function updatePdfViewerToolbar(viewerKey) {
  const viewer = pdfViewers[viewerKey];
  const dom = getPdfViewerDom(viewerKey);
  if (!viewer || !dom || !dom.zoomLabel) return;
  dom.zoomLabel.textContent = `${Math.round((viewer.scale || 1) * 100)}%`;
}

function setPdfViewerStatus(viewerKey, text, isError = false) {
  if (isError) registrar('erro_fluxo', 'pdf', 'falha', 'visualizador');
  const dom = getPdfViewerDom(viewerKey);
  if (!dom || !dom.status) return;
  if (text && !isError) showLoading(dom.status, text, 12);
  else dom.status.textContent = text || '';
  dom.status.classList.toggle('error-msg', Boolean(isError && text));
}

function clearPdfViewerPages(viewerKey) {
  const dom = getPdfViewerDom(viewerKey);
  if (!dom || !dom.pages) return;
  dom.pages.innerHTML = '';
}

function capturePdfViewerScrollCenter(viewerKey) {
  const dom = getPdfViewerDom(viewerKey);
  const scrollHost = dom?.pages?.parentElement;
  if (!scrollHost) return null;
  return {
    xRatio: (scrollHost.scrollLeft + scrollHost.clientWidth / 2) / Math.max(1, scrollHost.scrollWidth),
    yRatio: (scrollHost.scrollTop + scrollHost.clientHeight / 2) / Math.max(1, scrollHost.scrollHeight),
  };
}

function restorePdfViewerScrollCenter(viewerKey, center) {
  if (!center) return;
  const dom = getPdfViewerDom(viewerKey);
  const scrollHost = dom?.pages?.parentElement;
  if (!scrollHost) return;
  const left = center.xRatio * scrollHost.scrollWidth - scrollHost.clientWidth / 2;
  const top = center.yRatio * scrollHost.scrollHeight - scrollHost.clientHeight / 2;
  scrollHost.scrollLeft = Math.max(0, Math.min(scrollHost.scrollWidth - scrollHost.clientWidth, Math.round(left)));
  scrollHost.scrollTop = Math.max(0, Math.min(scrollHost.scrollHeight - scrollHost.clientHeight, Math.round(top)));
}

function centerPdfViewerHorizontallyAtTop(viewerKey) {
  const dom = getPdfViewerDom(viewerKey);
  const scrollHost = dom?.pages?.parentElement;
  if (!scrollHost) return;
  scrollHost.scrollLeft = 0;
  scrollHost.scrollTop = 0;
}

async function destroyPdfViewerSession(viewerKey) {
  const viewer = pdfViewers[viewerKey];
  if (!viewer) return;
  viewer.token += 1;
  if (viewer.loadingTask) { try { viewer.loadingTask.destroy(); } catch (_) {} viewer.loadingTask = null; }
  if (viewer.pdfDoc) { try { await viewer.pdfDoc.destroy(); } catch (_) {} viewer.pdfDoc = null; }
  viewer.url = null;
  clearPdfViewerPages(viewerKey);
  setPdfViewerStatus(viewerKey, '');
}

async function loadPdfInViewer(viewerKey, url, options = {}) {
  const viewer = pdfViewers[viewerKey];
  if (!viewer) return;
  if (!url) {
    setPdfViewerStatus(viewerKey, 'PDF indisponível para este capítulo.', true);
    return;
  }
  await destroyPdfViewerSession(viewerKey);
  viewer.url = url;
  viewer.scale = Number.isFinite(options.scale) ? options.scale : viewer.scale;
  updatePdfViewerToolbar(viewerKey);
  viewer.token += 1;
  const token = viewer.token;
  setPdfViewerStatus(viewerKey, 'Carregando PDF…');
  try {
    const lib = await getPdfJsLib();
    if (viewer.token !== token) return;
    const loadingTask = lib.getDocument(url);
    viewer.loadingTask = loadingTask;
    const pdfDoc = await loadingTask.promise;
    if (viewer.token !== token) { try { await pdfDoc.destroy(); } catch (_) {} return; }
    viewer.pdfDoc = pdfDoc;
    await renderPdfViewerDocument(viewerKey);
  } catch (error) {
    if (viewer.token !== token) return;
    setPdfViewerStatus(viewerKey, 'Não foi possível abrir o PDF. Requer internet.', true);
  } finally {
    if (viewer.token === token) viewer.loadingTask = null;
  }
}

async function renderPdfViewerDocument(viewerKey, options = {}) {
  const viewer = pdfViewers[viewerKey];
  if (!viewer || !viewer.pdfDoc) return;
  const dom = getPdfViewerDom(viewerKey);
  if (!dom || !dom.pages) return;
  clearPdfViewerPages(viewerKey);
  const token = viewer.token;
  setPdfViewerStatus(viewerKey, `Renderizando ${viewer.pdfDoc.numPages} páginas…`);
  try {
    const firstPage = await viewer.pdfDoc.getPage(1);
    if (viewer.token !== token) return;
    const baseViewport = firstPage.getViewport({ scale: 1 });
    const scrollHost = dom.pages.parentElement;
    const hostClientWidth = scrollHost ? Math.floor(scrollHost.clientWidth) : 0;
    const measuredPagesWidth = Math.floor(dom.pages.getBoundingClientRect().width);
    const pagesWidth = hostClientWidth || measuredPagesWidth || baseViewport.width;
    const fitScale = pagesWidth > 0 ? (pagesWidth / baseViewport.width) : 1;
    const zoomScale = Number.isFinite(viewer.scale) && viewer.scale > 0 ? viewer.scale : 1;
    const displayScale = Math.max(0.5, fitScale * zoomScale);
    const qualityBoost = window.innerWidth < 768 ? 1.35 : 1.65;
    const maxCanvasPixels = 16_000_000;
    const hasExplicitCenter = Boolean(options.preserveCenter);
    let centeredOnFirstPage = false;

    for (let n = 1; n <= viewer.pdfDoc.numPages; n++) {
      if (viewer.token !== token) return;
      const page = n === 1 ? firstPage : await viewer.pdfDoc.getPage(n);
      if (viewer.token !== token) return;

      const displayViewport = page.getViewport({ scale: displayScale });
      let renderScale = displayScale * qualityBoost;
      let renderViewport = page.getViewport({ scale: renderScale });
      let outputScale = Math.max(1, Math.min(2, window.devicePixelRatio || 1));
      let targetPixels = renderViewport.width * outputScale * renderViewport.height * outputScale;
      if (targetPixels > maxCanvasPixels) {
        const reduction = Math.sqrt(maxCanvasPixels / targetPixels);
        renderScale *= reduction;
        renderViewport = page.getViewport({ scale: renderScale });
        targetPixels = renderViewport.width * outputScale * renderViewport.height * outputScale;
        if (targetPixels > maxCanvasPixels) outputScale = 1;
      }

      const canvas = document.createElement('canvas');
      const ctx = canvas.getContext('2d', { alpha: false });
      canvas.width = Math.floor(renderViewport.width * outputScale);
      canvas.height = Math.floor(renderViewport.height * outputScale);
      canvas.style.width = `${Math.floor(displayViewport.width)}px`;
      canvas.style.height = 'auto';
      dom.pages.appendChild(canvas);

      await page.render({
        canvasContext: ctx,
        viewport: renderViewport,
        transform: outputScale !== 1 ? [outputScale, 0, 0, outputScale, 0, 0] : null,
      }).promise;
      if (viewer.token !== token) return;
      if (n === 1) setPdfViewerStatus(viewerKey, '');

      if (!hasExplicitCenter && !centeredOnFirstPage && n === 1) {
        centerPdfViewerHorizontallyAtTop(viewerKey);
        centeredOnFirstPage = true;
      }
    }
    setPdfViewerStatus(viewerKey, '');
    if (!hasExplicitCenter) registrar('resultado_fluxo', 'pdf', 'sucesso', 'visualizador');
    if (hasExplicitCenter) {
      requestAnimationFrame(() => restorePdfViewerScrollCenter(viewerKey, options.preserveCenter));
    }
  } catch (error) {
    if (viewer.token !== token) return;
    setPdfViewerStatus(viewerKey, `Erro ao renderizar PDF (${error?.message || 'falha'}).`, true);
  }
}

function setPdfViewerScale(viewerKey, scale) {
  const viewer = pdfViewers[viewerKey];
  if (!viewer) return;
  const next = Math.max(0.7, Math.min(3, scale));
  if (!Number.isFinite(next)) return;
  if (Math.abs(next - (viewer.scale || 0)) < 0.01) { updatePdfViewerToolbar(viewerKey); return; }
  registrar('acao_recurso', 'pdf', 'zoom', 'visualizador');
  viewer.scale = next;
  updatePdfViewerToolbar(viewerKey);
  if (viewer.pdfDoc) {
    const center = capturePdfViewerScrollCenter(viewerKey);
    viewer.token += 1;
    renderPdfViewerDocument(viewerKey, { preserveCenter: center });
  }
}

function pdfViewerZoomIn(viewerKey) { setPdfViewerScale(viewerKey, (pdfViewers[viewerKey]?.scale || 1) + 0.15); }
function pdfViewerZoomOut(viewerKey) { setPdfViewerScale(viewerKey, (pdfViewers[viewerKey]?.scale || 1) - 0.15); }
function pdfViewerZoomReset(viewerKey) { setPdfViewerScale(viewerKey, 1); }
function pdfViewerFitWidth(viewerKey) { setPdfViewerScale(viewerKey, 1); }

// ── PDF MODAL GESTURES ─────────────────────────────────────────

function getTouchDistance(t1, t2) {
  const dx = t2.clientX - t1.clientX;
  const dy = t2.clientY - t1.clientY;
  return Math.sqrt(dx * dx + dy * dy);
}

function getViewerKeyFromPdfWrap(wrap) {
  if (!wrap) return null;
  return wrap.classList.contains('pdfjs-canvas-wrap-modal') ? 'modal' : 'inline';
}

function resetPinchPreview(stateForPinch) {
  if (!stateForPinch?.pages) return;
  stateForPinch.pages.style.transform = '';
  stateForPinch.pages.style.transformOrigin = '';
  stateForPinch.pages.style.willChange = '';
}

function initPdfModalGestures() {
  if (pdfModalGesturesBound || !isIOSMobile()) return;
  const modal = document.getElementById('pdf-modal');
  const panel = document.getElementById('pdf-modal-panel');
  if (!modal || !panel) return;

  let touchState = null;
  panel.addEventListener('touchstart', (e) => {
    if (!isPdfModalOpen() || !e.touches || e.touches.length !== 1) return;
    const t = e.touches[0];
    touchState = { startX: t.clientX, startY: t.clientY, lastX: t.clientX, lastY: t.clientY, fromLeftEdge: t.clientX <= 24 };
  }, { passive: true });

  panel.addEventListener('touchmove', (e) => {
    if (!touchState || !e.touches || e.touches.length !== 1) return;
    touchState.lastX = e.touches[0].clientX;
    touchState.lastY = e.touches[0].clientY;
  }, { passive: true });

  panel.addEventListener('touchend', () => {
    if (!touchState || !isPdfModalOpen()) { touchState = null; return; }
    const dx = touchState.lastX - touchState.startX;
    const dy = Math.abs(touchState.lastY - touchState.startY);
    const shouldClose = touchState.fromLeftEdge && dx > 72 && dx > dy * 1.25;
    touchState = null;
    if (shouldClose) closePdfModal();
  }, { passive: true });

  panel.addEventListener('touchcancel', () => { touchState = null; }, { passive: true });
  pdfModalGesturesBound = true;
}

function initPdfPinchGestures() {
  if (pdfPinchGesturesBound) return;

  document.addEventListener('touchstart', (e) => {
    if (window.innerWidth >= 768 || !e.touches || e.touches.length !== 2) return;
    const wrap = e.target?.closest?.('.pdfjs-canvas-wrap');
    if (!wrap) return;
    const viewerKey = getViewerKeyFromPdfWrap(wrap);
    const viewer = viewerKey ? pdfViewers[viewerKey] : null;
    const dom = viewerKey ? getPdfViewerDom(viewerKey) : null;
    if (!viewer || !viewer.pdfDoc || !dom?.pages) return;

    const startDistance = getTouchDistance(e.touches[0], e.touches[1]);
    if (!Number.isFinite(startDistance) || startDistance <= 0) return;

    pdfPinchState = { viewerKey, pages: dom.pages, startDistance, startScale: viewer.scale || 1, nextScale: viewer.scale || 1 };
    dom.pages.style.transformOrigin = 'center top';
    dom.pages.style.willChange = 'transform';
    e.preventDefault();
  }, { passive: false });

  document.addEventListener('touchmove', (e) => {
    if (!pdfPinchState || !e.touches || e.touches.length < 2) return;
    const currentDistance = getTouchDistance(e.touches[0], e.touches[1]);
    if (!Number.isFinite(currentDistance) || currentDistance <= 0) return;
    const nextScale = Math.max(0.7, Math.min(3, pdfPinchState.startScale * (currentDistance / pdfPinchState.startDistance)));
    pdfPinchState.nextScale = nextScale;
    pdfPinchState.pages.style.transform = `scale(${nextScale / pdfPinchState.startScale})`;
    const dom = getPdfViewerDom(pdfPinchState.viewerKey);
    if (dom?.zoomLabel) dom.zoomLabel.textContent = `${Math.round(nextScale * 100)}%`;
    e.preventDefault();
  }, { passive: false });

  const finishPinch = () => {
    if (!pdfPinchState) return;
    const { viewerKey, nextScale } = pdfPinchState;
    resetPinchPreview(pdfPinchState);
    pdfPinchState = null;
    setPdfViewerScale(viewerKey, nextScale);
  };

  document.addEventListener('touchend', (e) => { if (!pdfPinchState || e.touches?.length >= 2) return; finishPinch(); }, { passive: true });
  document.addEventListener('touchcancel', () => { finishPinch(); }, { passive: true });
  pdfPinchGesturesBound = true;
}

// ── PDF PANEL/MODAL ───────────────────────────────────────────

function requiresInternet() {
  const notice = document.createElement('div');
  notice.className = 'update-notice';
  notice.setAttribute('role', 'status');
  notice.textContent = 'Requer internet';
  document.body.append(notice);
  setTimeout(() => notice.remove(), 4000);
}

async function openPdfPanel(url, label, panelType = 'pdf') {
  const recurso = panelType === 'link' ? 'wikisource' : 'pdf';
  const origem = document.querySelector('#action-bar[open]') ? 'fontes' : compareEditionIds.length ? 'comparacao' : 'atalho';
  registrar('acao_recurso', recurso, 'abrir', origem);
  const falha = () => {
    registrar('erro_fluxo', recurso, navigator.onLine ? 'falha' : 'sem_rede', origem);
    requiresInternet();
  };
  if (!navigator.onLine) return falha();
  if (panelType !== 'link' && window.innerWidth >= 768) {
    try {
      const response = await fetch(url, { method: 'HEAD', cache: 'no-store' });
      if (!response.ok) return falha();
    } catch { return falha(); }
  }
  if (window.innerWidth < 768) {
    if (panelType === 'link') {
      registrar('navegacao', 'wikisource', 'abrir', origem);
      window.open(url, '_blank');
      return;
    }
    openPdfModal(url, label);
    return;
  }
  const frame = document.getElementById('pdf-frame');
  const panel = document.getElementById('pdf-panel');
  if (!frame || !panel) return;
  if (label) document.getElementById('pdf-panel-title').textContent = getPanelIconByLabel(label) + ' ' + label;
  frame.src = url;
  const fromShortcut = document.activeElement.closest('.chapter-tools');
  panel.classList.add('open');
  registrar('painel_aberto', recurso, 'exibido', 'lateral');
  if (fromShortcut) document.getElementById('pdf-panel-close').focus({ preventScroll: true });
}

function closePdfPanel() {
  const panel = document.getElementById('pdf-panel');
  if (!panel) return;
  panel.classList.remove('open');
  closePdfModal();
  setTimeout(() => { const f = document.getElementById('pdf-frame'); if (f) f.src = ''; }, 300);
}

function openPdfModal(url, label) {
  const modal = document.getElementById('pdf-modal');
  if (!modal) return;
  if (label) {
    const t = document.getElementById('pdf-modal-title');
    if (t) t.textContent = getPanelIconByLabel(label) + ' ' + label;
  }
  if (!modal.classList.contains('open') && !pdfModalHistoryActive) {
    window.history.pushState({ pdfModal: true }, '', window.location.href);
    pdfModalHistoryActive = true;
  }
  modal.classList.add('open');
  registrar('painel_aberto', 'pdf', 'exibido', 'modal');
  document.body.classList.add('pdf-modal-open');
  loadPdfInViewer('modal', url, { scale: MOBILE_PDF_INITIAL_SCALE });
}

function closePdfModal(options = {}) {
  const modal = document.getElementById('pdf-modal');
  if (!modal) return;
  if (!options.fromPopstate && pdfModalHistoryActive) {
    ignoreNextModalPopstate = true;
    window.history.back();
  }
  modal.classList.remove('open');
  document.body.classList.remove('pdf-modal-open');
  destroyPdfViewerSession('modal');
  pdfModalHistoryActive = false;
}

function closePdfModalOverlay(e) {
  if (e.target === document.getElementById('pdf-modal')) closePdfModal();
}

// ── INTRO MODAL ───────────────────────────────────────────────

function openIntro() {
  document.getElementById('intro-modal')?.classList.add('open');
  registrar('painel_aberto', 'introducao', 'exibido', 'capitulos');
}

function closeIntro() {
  document.getElementById('intro-modal')?.classList.remove('open');
}

function closeIntroOverlay(e) {
  if (e.target === document.getElementById('intro-modal')) closeIntro();
}

// ── KEYBOARD SHORTCUTS ────────────────────────────────────────

document.addEventListener('keydown', (e) => {
  if (e.key !== 'Escape' || document.querySelector('dialog[open], .tool-menu[open]')) return;
  if (isPdfModalOpen()) closePdfModal();
  else if (document.querySelector('#pdf-panel.open')) closePdfPanel();
  else closeIntro();
});

// ── POPSTATE ──────────────────────────────────────────────────

window.addEventListener('popstate', () => {
  if (ignoreNextModalPopstate) { ignoreNextModalPopstate = false; return; }
  if (isPdfModalOpen()) closePdfModal({ fromPopstate: true });
});

// ── PDF FALLBACK (capítulo sem transcrição) ───────────────────

/**
 * Alterna entre PDF 1950 e PDF original no fallback inline.
 * Chamado pelos botões "Ver PDF 1950" / "Ver PDF original".
 */
function switchInlinePdfFallback(type) {
  registrar('acao_recurso', 'pdf', 'abrir', 'sem_transcricao');
  if (!navigator.onLine) return requiresInternet();
  const nextUrl = type === 'original' ? pageData.pdfOldUrl : pageData.pdfUrl;
  if (!nextUrl) return;

  const frame = document.getElementById('chapter-pdf-fallback-frame');
  const mobile = window.innerWidth < 768;
  frame.style.display = mobile ? 'none' : '';
  document.getElementById('chapter-pdf-toolbar').style.display = mobile ? '' : 'none';
  document.querySelector('.pdfjs-canvas-wrap').style.display = mobile ? '' : 'none';
  if (!mobile) {
    frame.src = nextUrl;
  } else {
    loadPdfInViewer('inline', nextUrl, { scale: 1 });
  }

  document.querySelectorAll('.inline-pdf-toggle').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.pdfType === type);
  });
}

// ── EXPOSE ON WINDOW ──────────────────────────────────────────

window.toggleDarkMode = toggleDarkMode;
window.onVerseNumberClick = onVerseNumberClick;
window.onEditionChange = onEditionChange;

window.openPdfPanel = openPdfPanel;
window.closePdfPanel = closePdfPanel;
window.openPdfModal = openPdfModal;
window.closePdfModal = closePdfModal;
window.closePdfModalOverlay = closePdfModalOverlay;
window.pdfViewerZoomIn = pdfViewerZoomIn;
window.pdfViewerZoomOut = pdfViewerZoomOut;
window.pdfViewerZoomReset = pdfViewerZoomReset;
window.pdfViewerFitWidth = pdfViewerFitWidth;
window.openIntro = openIntro;
window.closeIntro = closeIntro;
window.closeIntroOverlay = closeIntroOverlay;
window.switchInlinePdfFallback = switchInlinePdfFallback;

// ── INIT ──────────────────────────────────────────────────────
// ── FLOATING DARK MODE BUTTON (scroll behavior for mobile) ─────

function initFabScrollBehavior() {
  const fab = document.querySelector('.theme-fab');
  if (!fab) return;
  const THRESHOLD = 80;
  const isMobile = () => window.innerWidth < 640;

  function updateFabVisibility() {
    if (!isMobile()) {
      fab.classList.remove('fab-hidden');
      return;
    }
    const scrollY = window.scrollY;
    if (scrollY > THRESHOLD) {
      fab.classList.add('fab-hidden');
    } else {
      fab.classList.remove('fab-hidden');
    }
  }

  window.addEventListener('scroll', updateFabVisibility, { passive: true });
  window.addEventListener('resize', updateFabVisibility, { passive: true });
  updateFabVisibility();
}

// ── VERSE SCROLL SUPPORT ───────────────────────────────────────

async function initVerseAndCompareFromUrl() {
  const params = new URLSearchParams(window.location.search);
  // O número seleciona uma nova passagem para compartilhar. Os demais cliques
  // dispensam a marca visual sem alterar o link nem consumir a ação do usuário.
  document.addEventListener('click', event => {
    if (!event.target.closest('.vnum a')) clearVerseMark();
  });
  const picker = document.getElementById('compare-picker');
  if (picker) {
    // Ao entrar ou sair da comparação, o botão que abriu o painel pode ter sumido.
    picker.addEventListener('close', () => {
      if (document.activeElement !== document.body && !picker.contains(document.activeElement)) return;
      focusComparison();
    });
    window.addEventListener('resize', updateComparisonLayout);
    new ResizeObserver(updateComparisonLayout).observe(document.getElementById('main-area'));
    const grid = document.getElementById('compare-grid');
    grid.addEventListener('click', event => {
      const verse = event.target.closest('.compare-verse');
      if (!verse || event.target.closest('button, a, .fn-popup') || !window.getSelection()?.isCollapsed) return;
      const mark = !verse.matches('.highlighted, .verse-marked');
      registrar('acao_recurso', 'comparacao', mark ? 'marcar' : 'desmarcar', 'linha');
      for (const other of grid.querySelectorAll('.compare-verse')) {
        other.classList.toggle('highlighted', mark && verse.dataset.v === other.dataset.v);
      }
    });
    document.getElementById('compare-end').onclick = () => { picker.close(); setComparison([]); };
    const summary = document.getElementById('compare-summary');
    summary.onclick = () => summary.setAttribute('aria-expanded', String(summary.getAttribute('aria-expanded') !== 'true'));
    const editions = pageData.editions.filter(edition => edition.id !== pageData.edition);
    syncComparisonPicker = configureComparisonPicker(picker, editions, setComparison);
    if (params.has('compare')) await setComparison(parseComparison(params.get('compare'), editions), 'link');
  }

  const reading = location.hash.match(/^#ler-(\d+)$/);
  if (reading) history.replaceState(history.state, '', location.pathname + location.search);
  const verse = parseInt(params.get('v') || reading?.[1], 10);
  if (!Number.isFinite(verse) || verse <= 0) return;
  const container = compareEditionIds.length ? '#compare-grid' : '#content';
  const element = document.querySelector(`${container} .verse[data-v="${verse}"]`);
  if (!reading) {
    if (element) registrar('resultado_fluxo', 'passagem', 'sucesso', 'link');
    else registrar('erro_fluxo', 'passagem', 'indisponivel', 'link');
  }
  if (element) {
    if (!reading) highlightSelectedVerses(verse);
    await document.fonts?.ready;
    element.scrollIntoView({ behavior: 'instant', block: 'start' });
  }
}

// Usar DOMContentLoaded garante que o DOM está pronto mesmo em
// dev mode (Vite pode executar módulos antes de DOMContentLoaded).

// Fechar o menu ao sair dele ou pressionar Esc.
function initToolMenus() {
  const menus = () => document.querySelectorAll('details.tool-menu[open]');
  document.addEventListener('click', event => {
    for (const menu of menus()) {
      if (!menu.contains(event.target)) menu.open = false;
    }
  });
  document.addEventListener('keydown', event => {
    if (event.key !== 'Escape') return;
    for (const menu of menus()) {
      menu.open = false;
      menu.querySelector('summary')?.focus();
    }
  });
}

// No celular, livros e introdução abrem como painel inferior: arrastar para baixo fecha.
function initSheetDrag(panel, close) {
  if (!panel) return;
  const scroller = panel.querySelector('.sheet-body') || panel;
  let drag = null;
  panel.addEventListener('touchstart', event => {
    if (!window.matchMedia('(max-width: 1024px)').matches || scroller.scrollTop > 0 || event.touches.length !== 1) return;
    if (event.target.closest('[data-pending]')) return;
    drag = { startY: event.touches[0].clientY, distance: 0 };
  }, { passive: true });
  panel.addEventListener('touchmove', event => {
    if (!drag) return;
    drag.distance = Math.max(0, event.touches[0].clientY - drag.startY);
    panel.style.transition = 'none';
    panel.style.transform = drag.distance ? `translateY(${drag.distance}px)` : '';
  }, { passive: true });
  const end = () => {
    if (!drag) return;
    const { distance } = drag;
    drag = null;
    panel.style.transition = '';
    panel.style.transform = '';
    if (distance > 80) close();
  };
  panel.addEventListener('touchend', end);
  panel.addEventListener('touchcancel', end);
}

function checkEvidenceImages(root) {
  for (const image of root.querySelectorAll('.fn-evidence img')) {
    const unavailable = () => {
      const message = document.createElement('span');
      message.textContent = 'Requer internet';
      image.replaceWith(message);
    };
    image.onerror = unavailable;
    if (!navigator.onLine || (image.complete && !image.naturalWidth)) unavailable();
  }
}

function runInit() {
  // No HTML do capítulo, a Cloudflare reescreve o e-mail a cada resposta
  // e invalida a revisão conferida pelo PWA na instalação de Gênesis 1.
  const report = document.getElementById('report-problem');
  if (report) report.href = 'mailto:gmoraizsilva@gmail.com';
  checkEvidenceImages(document);
  document.addEventListener('click', event => {
    if (!navigator.onLine && event.target.closest('.fn-evidence a')) {
      event.preventDefault();
      requiresInternet();
    }
  }, true);
  bindFootnotes();
  try { initToolMenus(); } catch (_) {}
  initReaderNavigation(pageData);
  initFloatingTools();
  initBookPicker(pageData);
  try {
    for (const sheet of document.querySelectorAll('.reader-sheet')) {
      initSheetDrag(sheet, () => sheet.close());
    }
    initSheetDrag(document.getElementById('intro-panel'), closeIntro);
    const downloads = document.getElementById('downloads');
    initSheetDrag(downloads, () => downloads.close());
  } catch (_) {}
  initTheme();
  window.addEventListener('pageshow', event => { if (event.persisted) initTheme(); });
  try { initFabScrollBehavior(); } catch (_) {}
  try { initInstallPopup(); } catch (_) {}
  try { initPdfModalGestures(); } catch (_) {}
  try { initPdfPinchGestures(); } catch (_) {}
  if (pageData.chapter && !pageData.isPdfFallback) {
    initChapterSwipe();
    const resuming = location.hash === '#retomar';
    trackReading(pageData, () => compareEditionIds, initVerseAndCompareFromUrl());
    if (resuming && isRunningStandaloneMode() && !document.querySelector('#install-popup:not([hidden])')) {
      import('./liturgy-invitation.js').then(({ offerLiturgy }) => offerLiturgy());
    }
  }
  try { registerPwaServiceWorker(); } catch (_) {}
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', runInit, { once: true });
} else {
  runInit();
}
