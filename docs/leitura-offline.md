# Leitura sem internet

## Atualização do site e do PWA

Ao abrir uma página, voltar a uma aba ou recuperar a conexão, o leitor
consulta `/pwa-versao.json` sem usar o cache HTTP. O serviço ativo acrescenta
sua própria versão à resposta. Se houver diferença, o navegador pede
`/service-worker.js?rev=<versão publicada>` no mesmo escopo `/`. Assim, mesmo
que a CDN ainda tenha a cópia anterior do JavaScript, a atualização usa uma
chave nova. Uma aba antiga não escolhe a versão com base no próprio HTML.

O serviço confere a página inicial, Gênesis 1, o leitor dos livros baixados,
a liturgia e os índices antes de ativar. Se uma página vier de outra publicação,
repete a consulta com a revisão esperada. Se ainda houver divergência, a
instalação anterior continua ativa. Quando o início muda, só as abas abertas
nele são reabertas. Uma leitura em curso recebe a interface nova ao navegar.
Histórico, tema, livros baixados e preferências de estatísticas permanecem.

**Primeira migração.** Mantenha o arquivo em `/service-worker.js`. Os PWAs
antigos consultam diretamente esse endereço ao navegar com internet. Depois
de publicar no Pages, confira se `version` em `/pwa-versao.json` coincide com
`self.BIBLIA_BUILD.version` no início de `/service-worker.js`. Se a CDN ainda
servir a versão anterior, invalide apenas `https://bibliatraduzida.com/service-worker.js`
na Cloudflare. Uma regra de cache **Bypass cache** para esse caminho evita
a espera nas próximas publicações. Não é preciso limpar os dados do leitor.
Um aparelho desconectado só poderá atualizar quando voltar a acessar o site
com rede.

## Atualização do ícone instalado

Mantenha o endereço `/manifest.webmanifest`, o escopo e a URL de início.
Ao gerar os ícones, `node scripts/gerar-icones.mjs` acrescenta às URLs uma
versão calculada a partir de cada PNG. Se os arquivos de `public/icons/`
forem substituídos diretamente, execute `node scripts/versionar-icones.mjs`.
O serviço offline instala os PNGs junto com o manifesto e localiza cada
arquivo pelo caminho, mesmo quando o endereço inclui a versão.

Após publicar, abra o PWA conectado à internet. No [Chrome para Android](https://developer.chrome.com/blog/improvements-to-web-app-updates),
a atualização do ícone pode pedir confirmação. No [Safari do iOS](https://web.dev/learn/pwa/update),
se o ícone antigo persistir, adicione o site novamente à Tela de Início.
Confira a nova instalação antes de remover a anterior, pois o histórico e os
livros baixados podem ficar separados.

## Leituras salvas automaticamente

O leitor guarda as páginas abertas, as prévias de capítulos carregadas e os JSONs
consultados na comparação. A primeira visita por link direto também é salva
quando o serviço offline assume o controle. A instalação precisa terminar com
internet. O modo de desenvolvimento do Astro não registra o serviço.

A instalação inclui as letras latinas da fonte Literata, Gênesis 1 de 1950, `/liturgia/` e seu índice de leituras.
A fonte completa só é baixada, e então guardada, quando aparece outro alfabeto, como ao abrir a nota em grego de
1 Macabeus 1 na edição original. Sem ela, essas palavras aparecem na fonte do aparelho. Para consultar um
dia ainda não aberto sem internet, conclua o download dos livros antes de
desconectar. A liturgia usa Pe. Figueiredo (1950) mesmo com outra edição
no histórico. Com o serviço ativo, cada consulta salva os capítulos lidos,
os índices dos livros e o catálogo. Assim, **Abrir capítulo** também funciona
sem conexão. Se faltar texto, reconecte e toque em **Tentar novamente**.
Um aviso de revisão indica uma pendência editorial ou um corte incompatível
com o texto instalado. O acesso à CNBB requer internet.

- `biblia-traduzida-app-<versão>` guarda a página inicial, os ícones, o manifesto,
  o CSS, o JavaScript e o índice de revisões. O build calcula a versão a partir
  dos arquivos publicados. Os evangelistas, as fotografias dos vitrais e as
  iluminuras ficam fora da instalação. Os traços vetoriais das janelas vêm
  com a arcada.
- `biblia-traduzida-leituras` permanece entre versões. Ao abrir uma leitura,
  o serviço confere a assinatura do arquivo salvo. Se mudou, tenta baixar a
  revisão nova. Se a conexão falhar ou a resposta divergir do índice, mantém a
  cópia anterior. As páginas antigas ainda podem usar o CSS e o JavaScript
  identificados pelo nome original do Astro. Ao acender cada janela, o serviço
  guarda as iluminuras do Pentateuco, dos Livros Históricos, dos Poéticos e Sapienciais,
  dos Profetas Maiores e Menores e das Epístolas Paulinas, os frisos dos Livros Históricos,
  os evangelistas, a fotografia dos Evangelhos e os quatro retratos das Epístolas Católicas.
  As cartas do mesmo autor usam o mesmo arquivo. As fotografias de Pentecostes
  e da Nova Jerusalém só são solicitadas quando aparecem as cenas de Atos dos
  Apóstolos e do Apocalipse, respectivamente.
- A atualização migra as leituras reconhecidas dos caches antigos do site.
  Preserva outros caches, inclusive os reservados a downloads. Os PDFs e as
  imagens do acervo continuam dependendo da internet.

O PWA instalado abre a última leitura, incluindo edições em comparação e
posição no versículo. Sem histórico válido, começa em Gênesis 1 de 1950.
A consulta à liturgia e aos índices preserva a posição. Um link direto abre
seu próprio destino. No desktop, a casinha abre a página inicial do PWA (`/#inicio`),
inclusive sem rede. Na página inicial, **Continuar lendo** oferece os quatro
livros recentes em telas menores. No desktop, o atalho **Continuar lendo** da
barra abre a última leitura. O histórico fica separado do cache.

O navegador ou o usuário ainda podem remover os dados do site. Uma entrada no histórico, por si
só, não confirma que o capítulo esteja salvo.

## Baixar todos os textos

Na barra ampla, use o ícone de download. Em telas menores, abra **Menu → Textos e atualizações**. A bolinha no ícone ou no menu
indica que há textos para baixar, um download pausado ou uma atualização
disponível. Durante a transferência, um círculo mostra o progresso no ícone
do download. No celular, arraste o painel para baixo para fechar.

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
   No endereço local do preview, abra o painel pelo ícone ou pelo menu na página inicial
   e no capítulo. Confira a indicação de pendência. Depois da instalação do
   serviço, abra pelo ícone sem rede e confira Gênesis 1 em um perfil novo.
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
