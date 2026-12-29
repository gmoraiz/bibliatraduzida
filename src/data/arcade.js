// Janelas da página inicial no desktop. O id escolhe o vitral em src/vitrais.
// Atos e Apocalipse não têm id: ocupam o fim da janela anterior, abaixo de uma rubrica própria.
// `width` é a largura do texto mais comprido, nome ou rubrica. O véu só clareia o vidro atrás dele.
// `wide` é a linha em torno da qual os nomes vão de borda a borda.
const GROUPS = {
  'Pentateuco': { id: 'pentateuco', width: '7em' },
  'Livros Históricos': { id: 'historicos', width: '5.6em' },
  'Livros Poéticos e Sapienciais': { id: 'poeticos', width: '5.7em', label: 'Poéticos e Sapienciais' },
  'Profetas Maiores': { id: 'maiores', width: '6.4em' },
  'Profetas Menores': { id: 'menores', width: '5.2em' },
  'Evangelhos': { id: 'evangelhos', width: '6.9rem' },
  'Atos': { label: 'Livro histórico' },
  'Epístolas Paulinas': { id: 'paulinas', width: '5.9em', wide: 8 },
  'Epístolas Católicas': { id: 'catolicas', width: '6.9rem' },
  'Apocalipse': { label: 'Livro profético' },
};

// Os dois nomes mais compridos ocupam duas linhas da janela.
const lines = book => book.tituloIndice.length > 17 ? 2 : 1;

export function buildArcade(catalog) {
  const testaments = [];
  let testament, pane, group;
  for (const book of catalog) {
    if (book.testamento !== testament?.name) {
      testament = { name: book.testamento, panes: [] };
      testaments.push(testament);
    }
    if (book.grupo !== group?.name) {
      const { label = book.grupo, ...settings } = GROUPS[book.grupo];
      group = { name: book.grupo, label, books: [] };
      if (settings.id) {
        pane = { ...settings, rows: 0, groups: [] };
        testament.panes.push(pane);
      } else {
        pane.rows += 1.5; // a travessa e a rubrica
      }
      pane.groups.push(group);
    }
    group.books.push({ id: book.id, name: book.tituloIndice, lines: lines(book) });
    pane.rows += lines(book);
  }
  return testaments;
}
