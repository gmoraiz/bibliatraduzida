export function getEditionStartUrl(edition) {
  const firstBook = edition.livros?.[0];
  return firstBook ? firstBook.replace(/^edicoes\//, '/').replace(/index\.json$/, '1/') : null;
}

export function getChapterAssets(bookDir, chapterNumber) {
  const hasPdf = /\/figueiredo(?:-original)?\//.test(bookDir);
  const recentDir = bookDir.replace('/figueiredo-original/', '/figueiredo/');
  const originalDir = bookDir.replace('/figueiredo/', '/figueiredo-original/');
  return {
    hasPdf,
    pdfUrl: hasPdf ? `${recentDir}/${chapterNumber}.pdf` : null,
    pdfOldUrl: hasPdf ? `${originalDir}/${chapterNumber}.pdf` : null,
  };
}
