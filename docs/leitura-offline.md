# Leitura sem internet

## O que já funciona no build

O leitor guarda as páginas abertas, as prévias de capítulos carregadas e os JSONs
consultados na comparação. A primeira visita por link direto também é salva
quando o serviço offline assume o controle. A instalação precisa terminar com
internet. O modo de desenvolvimento do Astro não registra o serviço.

- `biblia-traduzida-app-<versão>` guarda a página inicial, os ícones, o manifesto,
  o CSS, o JavaScript e o índice de revisões. O build calcula a versão a partir
  dos arquivos publicados.
- `biblia-traduzida-leituras` permanece entre versões. Ao abrir uma leitura,
  o serviço confere a assinatura do arquivo salvo. Se mudou, tenta baixar a
  revisão nova. Se a conexão falhar ou a resposta divergir do índice, mantém a
  cópia anterior. As páginas antigas ainda podem usar o CSS e o JavaScript
  identificados pelo nome original do Astro.
- A atualização migra as leituras reconhecidas dos caches antigos do site.
  Preserva outros caches, inclusive os reservados a downloads. Os PDFs e as
  imagens do acervo continuam dependendo da internet.

O navegador ou o usuário ainda podem remover os dados do site. A página inicial
guarda o histórico de leitura separadamente. Uma entrada no histórico, por si
só, não confirma que o capítulo esteja salvo.

## Próxima etapa proposta — todos os textos no aparelho

O objetivo é abrir qualquer capítulo, nota textual ou comparação das quatro
edições sem internet, mesmo que o leitor nunca tenha visitado aquela passagem.
O download integral ainda não está implementado.

### Tamanho estimado

O acervo medido contém 5.336 capítulos, 292 índices de livros e um catálogo.
Os 5.629 arquivos JSON somam 36,7 MB. Para estimar a transferência, agrupei
em memória os textos originais dos JSONs por livro e edição, com o caminho como
chave, e comprimi cada pacote com gzip. O resultado foi de aproximadamente
10,6 MB com o catálogo. O espaço ocupado no dispositivo depende do navegador
e das estruturas de armazenamento.

| Edição | Livros | Capítulos | Transferência estimada |
| --- | ---: | ---: | ---: |
| Pe. Figueiredo (1950) | 73 | 1.334 | 3,45 MB |
| Pe. Figueiredo (original) | 73 | 1.334 | 3,81 MB |
| Vulgata Clementina | 73 | 1.334 | 1,67 MB |
| Douay-Rheims | 73 | 1.334 | 1,71 MB |

### Implementação sugerida

1. **Preparar os pacotes no build.** Gerar um pacote por livro e edição, com
   o índice e todos os capítulos, mantendo os JSONs individuais para o site.
   Publicar uma lista com endereço, tamanho e assinatura de cada pacote.
   Excluir PDFs e imagens. Manter no JSON as referências às imagens das notas.
2. **Oferecer “Baixar todos os textos” na página inicial.** Mostrar o tamanho
   estimado, verificar espaço livre, permitir pausar, retomar e remover o
   download. Buscar poucos livros por vez. Indicar quantos foram concluídos
   e quais ainda faltam. Só mostrar “Disponível offline” após conferir o catálogo
   e todas as edições.
3. **Salvar por livro no IndexedDB.** Usar o caminho de cada JSON como chave e
   registrar a revisão concluída. Conferir as assinaturas antes de substituir
   o livro em uma única transação. Em caso de interrupção, preservar o livro
   anterior e retomar pelos pacotes pendentes. Reutilizar as assinaturas de
   `scripts/pwa.mjs` para evitar duas cópias do mesmo JSON.
4. **Abrir capítulos inéditos.** Hoje o Astro entrega o texto principal dentro
   do HTML. Baixar os JSONs sozinho não resolve essa navegação. Incluir na
   interface uma página de leitura reutilizável. Quando faltar o HTML, o
   serviço entrega essa página mantendo o endereço solicitado. A página lê a
   edição, o livro e o capítulo da URL, monta os dados de navegação e usa
   `src/utils/render.js` para exibir versículos, sumários e notas. A comparação
   deve consultar o mesmo armazenamento e respeitar `?compare=` e `?v=`.
5. **Manter o texto independente da mídia.** Carregar o visualizador de PDF
   somente ao solicitá-lo. Se a imagem ou o PDF não abrir por falta de conexão,
   manter visíveis o texto e a nota, com a indicação “Requer internet”.
6. **Atualizar apenas os livros alterados.** Comparar as assinaturas após uma
   publicação. Enquanto uma nova revisão estiver pendente, exibir a última
   versão completa do livro. Uma página HTML antiga não deve ocultar um JSON
   mais recente já baixado.

### Como verificar

Para testar a versão atual, executar `node --test tests/*.test.js`,
`npm run build` e `npm run preview`. Abrir um capítulo com comparação, aguardar
a ativação do serviço e testar outra aba sem rede. Depois de publicar uma
segunda versão no mesmo endereço, repetir o teste e conferir se o capítulo,
os estilos e a comparação continuam disponíveis.

Para aceitar o download integral, fechar o aplicativo, desligar a conexão,
reabri-lo e escolher um capítulo nunca visitado de cada edição. Testar notas,
troca de capítulos, comparação e links de versículos. Repetir com um download
interrompido, pouco espaço livre e uma atualização que altere somente um livro.
