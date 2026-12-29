import { execFileSync } from 'node:child_process';

const catalog = 'edicoes/index.json';
const sources = [catalog, ':(glob)edicoes/*/*/*.json'];
const routes = [
  'src/pages/[edicao]/index.astro',
  'src/pages/[edicao]/[livro]/index.astro',
  'src/pages/[edicao]/[livro]/[capitulo].astro',
  // A primeira publicação desses metadados altera títulos, alternativas e
  // dados estruturados de todos os capítulos. Refatorações não renovam a data.
  'src/utils/seo.js',
];

function git(...args) {
  return execFileSync('git', args, {
    encoding: 'utf8', maxBuffer: 16 * 1024 * 1024, stdio: ['ignore', 'pipe', 'pipe'],
  });
}

function editorialDates(run) {
  // Em checkout raso o Git registra falsos acréscimos na fronteira do histórico.
  if (run('rev-parse', '--is-shallow-repository').trim() !== 'false') return new Map();

  const changed = new Map();
  const dirty = run('--no-optional-locks', 'status', '--porcelain=v1', '--no-renames',
    '--untracked-files=all', '--', ...sources);
  for (const line of dirty.split(/\r?\n/)) {
    if (line) changed.set(line.slice(3), NaN);
  }
  if (changed.has(catalog)) return new Map();

  // Um único percurso da linha de publicação. A data de introdução da rota
  // impede que o conteúdo anterior à migração para Astro anteceda sua URL.
  const history = run('log', '--first-parent', '--no-renames', '--format=%ct',
    '--name-status', '--', ...sources, ...routes.map(path => ':(literal)' + path));
  let time;
  for (const line of history.split(/\r?\n/)) {
    if (/^\d+$/.test(line)) time = Number(line) * 1000;
    const [status, file] = line.split('\t');
    if (!file || changed.has(file)) continue;
    // Mudanças de layout não renovam a data de milhares de capítulos.
    if (routes.includes(file) && status !== 'A') continue;
    // Uma exclusão já publicada não remete à antiga versão do arquivo.
    changed.set(file, status === 'D' ? undefined : time);
  }

  const [editionStart, bookStart, chapterStart, metadataStart] = routes.map(path => changed.get(path));
  const dates = new Map();
  for (const [file, date] of changed) {
    if (date === undefined) continue;
    const match = /^edicoes\/([\w-]+)\/([\w-]+)\/(index|\d+)\.json$/.exec(file);
    if (!match) continue;
    const [, edition, book, n] = match;
    const editionPath = '/' + edition + '/';
    const bookPath = editionPath + book + '/';
    const index = changed.get('edicoes' + bookPath + 'index.json');
    if (n === 'index') {
      // O catálogo da edição lista livros e quantidades de capítulos.
      dates.set(editionPath, Math.max(editionStart, changed.get(catalog), date, dates.get(editionPath) ?? 0));
    } else {
      // O leitor incorpora também a introdução e o título do índice.
      dates.set(bookPath + n + '/', Math.max(chapterStart, metadataStart ?? 0, index, date));
    }
    // O índice do livro inclui os sumários dos capítulos.
    dates.set(bookPath, Math.max(bookStart, index, date, dates.get(bookPath) ?? 0));
  }
  return dates;
}

export function createLastmodSerializer(run = git) {
  let dates;
  return item => {
    // A opção serialize só é chamada na geração do sitemap, nunca no dev.
    if (!dates) {
      try { dates = editorialDates(run); }
      catch (error) {
        console.warn('Sitemap sem lastmod. Histórico Git indisponível.', error.message);
        dates = new Map();
      }
    }
    const date = dates.get(new URL(item.url).pathname);
    if (!(date > 0 && date <= Date.now())) return item;
    return { ...item, lastmod: new Date(date).toISOString() };
  };
}
