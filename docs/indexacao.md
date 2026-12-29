# Indexação dos capítulos

## Antes de publicar

Com Node 24 e as dependências instaladas, rode `node --test tests/*.test.js`, `npm run build` e `npm run verificar:site`. O [fluxo do Pages](../.github/workflows/deploy.yml) executa as conferências antes de enviar o site. O relatório mostra os bytes por extensão e o total descompactado. O aviso de 900 MB é uma margem de operação do projeto. O [guia dos PDFs](hospedagem-pdfs.md) explica como reduzir o tamanho da publicação.

O verificador cruza HTML, catálogo, sitemap, canônicas, idiomas, dados estruturados e links. Lê o HTML sem executar JavaScript e conta a distância de cada capítulo à página inicial, incluindo os links dos seletores. A abertura de cada livro dá acesso aos demais capítulos da edição na própria grade. Todos os capítulos também têm link no índice do livro. A página de apoio do leitor offline em `/leitura/` fica fora do sitemap e tem `noindex`.

O [gerador de datas](../scripts/sitemap.mjs) usa o histórico de publicação do Git. Um capítulo considera o JSON do texto, o índice que contém a introdução e as estreias da rota e dos novos metadados. O índice do livro também incorpora os sumários. Datas incertas são omitidas, inclusive em clones rasos. A página inicial e a liturgia ficam sem data automática. O [Google recomenda que lastmod reflita alterações significativas](https://developers.google.com/search/docs/crawling-indexing/sitemaps/build-sitemap?hl=pt-br).

## Depois de publicar

1. Confira no [sitemap](https://bibliatraduzida.com/sitemap-0.xml) as URLs e datas da versão publicada. Inspecione uma das páginas prioritárias no [Search Console](https://search.google.com/search-console/index?resource_id=sc-domain%3Abibliatraduzida.com). Compare o teste ao vivo com o último rastreamento, observando data, título, versículos no HTML e canônica escolhida.
2. Para a edição de 1950, acompanhe [Ezequiel 33](https://bibliatraduzida.com/figueiredo/ezequiel/33/), [Jeremias](https://bibliatraduzida.com/figueiredo/jeremias/) e [Jó](https://bibliatraduzida.com/figueiredo/jo/). Na Douay-Rheims, compare os [Salmos](https://bibliatraduzida.com/douay-rheims/salmos/) e confira a distinção entre [1 Samuel 4](https://bibliatraduzida.com/douay-rheims/1-samuel/4/) e [3 Kings 4](https://bibliatraduzida.com/douay-rheims/1-reis/4/). Para descoberta, observe também [2 Crônicas na Vulgata](https://bibliatraduzida.com/vulgata/2-cronicas/) e [2 Samuel na original](https://bibliatraduzida.com/figueiredo-original/2-samuel/).
3. Em **Indexação → Páginas**, filtre por `https://bibliatraduzida.com/sitemap-0.xml`. Acompanhe 404, soft 404 e canônicas em **Ver detalhes**. [Aguarde cada validação terminar](https://support.google.com/webmasters/answer/7440203?hl=pt-BR) antes de reiniciar. Se falhar, confira as URLs apontadas pelo Google. Mantenha as páginas de livros distintos separadas.
4. Depois de novo rastreamento, compare as mesmas URLs por motivo de exclusão, edição e livro. Registre o número de páginas que entraram no índice e as que permaneceram fora. Compare impressões, cliques e CTR das páginas internas em períodos de mesma duração. Separe a página inicial e as buscas pelo nome do site. O sucesso do build e o HTTP 200 confirmam a disponibilidade técnica. A inclusão e a escolha da canônica dependem do Google.

