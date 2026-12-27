# Leitura sem internet

## Leituras salvas automaticamente

O leitor guarda as páginas abertas, as prévias de capítulos carregadas e os JSONs
consultados na comparação. A primeira visita por link direto também é salva
quando o serviço offline assume o controle. A instalação precisa terminar com
internet. O modo de desenvolvimento do Astro não registra o serviço.

A instalação inclui `/liturgia/` e seu índice de leituras. Para consultar um
dia ainda não aberto sem internet, conclua o download dos livros antes de
desconectar. A liturgia usa Pe. Figueiredo (1950) mesmo com outra edição
no histórico. Com o serviço ativo, cada consulta salva os capítulos lidos,
os índices dos livros e o catálogo. Assim, **Abrir capítulo** também funciona
sem conexão. Se faltar texto, reconecte e toque em **Tentar novamente**.
Um aviso de revisão indica uma pendência editorial ou um corte incompatível
com o texto instalado. O acesso à CNBB requer internet.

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

Na página inicial ou em qualquer capítulo, toque na **seta de download**
ao lado do botão de tema. O atalho **Leitura sem internet**, depois das
edições na página inicial, abre o mesmo painel. No celular, arraste o painel
para baixo para fechar.

Quem ainda não baixou os livros vê a dica até duas vezes por navegador,
em páginas ou visitas diferentes. A bolinha vermelha indica que há textos para baixar, um download
pausado ou uma atualização disponível. Durante a transferência, um círculo
mostra o progresso no próprio ícone. Quando todos os textos estão em dia,
o ícone fica sem marca.

Confira o tamanho por edição e escolha **Baixar tudo**. Você pode fechar
o painel durante o download. Mantenha a página aberta até a conclusão.
Se sair antes, abra o painel de novo para ver os livros pendentes e
escolha **Retomar**. O navegador precisa oferecer IndexedDB e descompressão gzip
por `DecompressionStream`. Quando disponível, a estimativa de espaço livre
é consultada antes da transferência. Se faltar espaço, libere armazenamento
no aparelho e retome o download.

**Disponível offline** indica que o catálogo e todos os livros das quatro
edições foram conferidos e salvos. É possível abrir capítulos inéditos,
introduções, notas e comparações. Imagens, PDFs e links externos precisam de
internet. O leitor carrega o visualizador de PDF somente quando solicitado.

Quando o serviço offline recebe uma nova publicação, o leitor compara
as revisões dos livros com as cópias salvas. Uma mudança só na interface
mantém os textos em dia. Se houver novos textos, escolha **Atualizar textos**
para baixar apenas os pacotes que mudaram. Até a troca de cada livro,
continua disponível a última revisão completa daquele livro.
**Remover download** apaga o acervo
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
  O cabeçalho consulta essa lista no cache local por `/pwa-pacotes.json?resumo`.
  Para baixar, o serviço combina a lista com o índice de revisões de cada
  capítulo em `/pwa-pacotes.json`.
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
   Use o endereço local do preview. Em um perfil novo, confira a dica ao lado
   do ícone de download. Dispense a dica e recarregue para vê-la pela segunda
   vez. Dispense e recarregue de novo. Só a bolinha deve ficar.
   Teste o painel na página inicial e pelo cabeçalho de um capítulo.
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
