export function getEditionStartUrl(edition) {
  const firstBook = edition.livros?.[0];
  return firstBook ? firstBook.replace(/^edicoes\//, '/').replace(/index\.json$/, '1/') : null;
}

// Os textos e os pacotes já baixados conservam as referências editoriais.
// Converta apenas os PDFs locais, inclusive nos href de introduções e notas.
export function pdfLinks(value) {
  return value?.replace(/(^|["'])\/edicoes\/(figueiredo(?:-original)?\/[a-z0-9-]+\/[a-z0-9-]+\.pdf)(?=[#?"'\\]|$)/g, '$1/pdfs/$2');
}

export function getChapterAssets(bookDir, chapterNumber) {
  const hasPdf = /\/figueiredo(?:-original)?\//.test(bookDir);
  bookDir = bookDir.replace(/^\/edicoes\//, '/pdfs/');
  const recentDir = bookDir.replace('/figueiredo-original/', '/figueiredo/');
  const originalDir = bookDir.replace('/figueiredo/', '/figueiredo-original/');
  return {
    hasPdf,
    pdfUrl: hasPdf ? `${recentDir}/${chapterNumber}.pdf` : null,
    pdfOldUrl: hasPdf ? `${originalDir}/${chapterNumber}.pdf` : null,
  };
}
