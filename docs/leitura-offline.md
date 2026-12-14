# Leitura sem internet

## Leituras salvas automaticamente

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

## Baixar todos os textos

Na página inicial, depois das edições, escolha **Baixar todos os textos**.
Mantenha essa aba aberta enquanto baixa. O painel mostra o tamanho restante,
o progresso e a lista dos livros pendentes. É possível pausar, fechar a aba
e retomar depois. O navegador precisa oferecer IndexedDB e descompressão gzip
por `DecompressionStream`. Quando disponível, a estimativa de espaço livre
é consultada antes da transferência. Se faltar espaço, libere armazenamento
no aparelho e retome o download.

**Disponível offline** indica que o catálogo e todos os livros das quatro
edições foram conferidos e salvos. É possível abrir capítulos inéditos,
introduções, notas e comparações. Imagens, PDFs e links externos precisam de
internet. O leitor carrega o visualizador de PDF somente quando solicitado.

Depois de uma publicação, escolha **Atualizar textos** para baixar apenas
os pacotes que mudaram. Até a troca de cada livro, continua disponível a
última revisão completa daquele livro. **Remover download** apaga o acervo
do IndexedDB e preserva o histórico e as páginas salvas automaticamente.

### Tamanho estimado

O acervo medido contém 5.336 capítulos, 292 índices de livros e um catálogo.
Os 5.629 arquivos JSON somam 36,7 MB. Os pacotes
gzip gerados pelo build somam aproximadamente 10,6 MB com o catálogo.
O espaço ocupado no dispositivo depende do navegador
e das estruturas de armazenamento.

| Edição | Livros | Capítulos | Transferência estimada |
| --- | ---: | ---: | ---: |
| Pe. Figueiredo (1950) | 73 | 1.334 | 3,45 MB |
| Pe. Figueiredo (original) | 73 | 1.334 | 3,81 MB |
| Vulgata Clementina | 73 | 1.334 | 1,67 MB |
| Douay-Rheims | 73 | 1.334 | 1,71 MB |

### Funcionamento

- `scripts/pwa.mjs` publica os JSONs individuais, um pacote gzip por livro
  e um para o catálogo. Cada arquivo `.bin` contém um mapa de caminho para
  texto JSON original. A lista versionada em `/pacotes/` inclui endereço,
  tamanho comprimido, tamanho dos textos, capítulos e assinatura de cada pacote.
  O serviço combina essa lista com o índice de revisões em `/pwa-pacotes.json`.
- `src/scripts/downloads.js` baixa o catálogo primeiro e depois até três livros
  por vez. `src/utils/offline-store.js` confere o pacote e os arquivos com os
  primeiros 96 bits do SHA-256. Grava os textos por caminho e a revisão do livro
  em uma transação. Após a gravação, o leitor descarta os JSONs correspondentes
  do cache de leituras. A retomada verifica as revisões e a presença das chaves.
- `public/service-worker.js` consulta primeiro o IndexedDB para capítulos e
  JSONs. Para um capítulo baixado, entrega a estrutura de `src/pages/leitura.astro`
  no endereço solicitado, com catálogo, índice, capítulo e dados de navegação.
  `src/scripts/offline-reader.js` usa o mesmo layout e as funções de
  `src/utils/render.js` na leitura e na prévia ao deslizar. O cliente aplica
  a comparação e o destaque indicados por `?compare=` e `?v=`.

### Como verificar

1. Execute `node --test tests/*.test.js`, `npm run build` e `npm run preview`.
   Use o endereço local do preview. Aguarde o painel de download aparecer.
2. Teste uma visita direta com comparação sem baixar o acervo. Abra a mesma
   passagem em outra aba sem rede e confira texto, estilos e comparação.
3. Simule pouco espaço livre, depois restaure a cota. Inicie o download,
   pause, recarregue a página e retome. Confira os livros pendentes.
4. Ao ver **Disponível offline**, feche o navegador e reabra o mesmo perfil
   sem rede. Escolha um capítulo inédito de cada edição. Teste notas, troca de
   capítulos, comparação, links de versículos e os avisos de mídia indisponível.
5. Publique uma revisão de um livro no mesmo endereço. Confira que o leitor
   mantém o texto anterior até a atualização, baixa somente o pacote alterado
   e mostra a revisão nova mesmo com HTML antigo salvo. O teste em
   `tests/pwa.test.js` simula duas publicações e falhas de integridade.
6. Remova o download e confira que o histórico continua disponível.
