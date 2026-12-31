# Bíblia Traduzida

Acervo da tradução do Pe. Antônio Pereira de Figueiredo, com as edições portuguesas original e de 1950, a Vulgata Clementina em latim e a Douay-Rheims (Challoner) em inglês. O leitor usa os JSONs de `edicoes/` para mostrar e comparar os capítulos.

## Pedidos curtos no Codex

Abra este projeto e escreva a mesma frase no PC ou no celular. A [skill Bíblia](.agents/skills/biblia/SKILL.md) guarda como executar cada tarefa. Você pode escrever com suas próprias palavras.

| Para fazer | Escreva no chat |
| --- | --- |
| Conferir o OCR com o impresso | `Revisar Gênesis 1 a 3` ou `Revisar Gênesis inteiro` |
| Conferir só um trecho | `Revisar só a nota de Gênesis 1:1` |
| Gerar os PDFs por capítulo | `Separar 1 Samuel e 2 Samuel na original` |
| Transcrever capítulos de um livro | `OCR 2 Samuel 1 a 3` |
| Preparar uma cópia de referência | `Buscar 1 Samuel em inglês` ou `Buscar 1 Samuel na Vulgata` |
| Ver o planejamento ou assumir um trabalho | `Mostrar o quadro`, `O que precisa da minha revisão?` ou `Pegar a próxima tarefa de Samuel` |

Todo trabalho em português começa pelo recorte conferido de **1950**. Ao pedir a `original`, o Codex verifica também o OCR de 1950 de cada capítulo antes de trabalhar no exemplar antigo. Isso vale para revisões de textos existentes. **Revisar** devolve as diferenças encontradas e registra dúvidas no [quadro editorial](editorial/README.md). Escreva **revisar e corrigir** para aplicar leituras confirmadas. Para fazer OCR de dois livros em paralelo, abra um chat por livro na mesma pasta do projeto.

No celular, conecte o ChatGPT ao PC e escolha o projeto local `bibliatraduzida`, onde estão os volumes de `material/`. Faça o pareamento em **Configurações → Conexões** no computador. Use a mesma conta e o mesmo workspace nos dois aparelhos e mantenha o aplicativo do PC aberto e o computador acordado e conectado. [Guia de conexão remota](https://learn.chatgpt.com/docs/remote-connections)

## Digitalização

1. Guarde os volumes de cada edição em sua própria pasta dentro de `material/`. O [guia do material](material/README.md) traz as duas coleções de origem, os nomes locais e os comandos de recorte.
2. Para transcrever ou revisar um capítulo, siga o [AGENTS.md](AGENTS.md). Os utilitários ficam em [scripts/](scripts/).
3. Para retomar um livro, consulte os arquivos presentes. Por exemplo, `python scripts/conferir_ocr.py 1950 1-samuel`. O [levantamento de abril](docs/revisao-recortes-2026-04.md) registra os recortes antigos que merecem conferência visual.

## Retomada por Samuel

| Livro | Edição de 1950 | Edição original |
| --- | --- | --- |
| 1 Samuel (`1-samuel`) | [Introdução e 31 capítulos](edicoes/figueiredo/1-samuel/index.json) em texto e PDF. [Conferência no volume III](editorial/pendencias/1950-1-samuel-livro-ocr.md). | [Prefação e 31 capítulos](edicoes/figueiredo-original/1-samuel/index.json) em texto e PDF. [Conferência no tomo V](editorial/pendencias/original-1-samuel-livro-ocr.md). |
| 2 Samuel (`2-samuel`) | [24 capítulos em texto e PDF](edicoes/figueiredo/2-samuel/). [Conferência nas páginas físicas 117–204 do volume III](editorial/pendencias/1950-2-samuel-livro-ocr.md). | [24 capítulos em texto e PDF](edicoes/figueiredo-original/2-samuel/). [Conferência nas páginas físicas 229–401 do tomo V](editorial/pendencias/original-2-samuel-livro-ocr.md). |

O capítulo 1 de **1 Samuel** começa na página física **25** de `material/biblia-figueiredo-original/at-05.pdf` e na página física **9** de `material/biblia-figueiredo-1950/volume-03.pdf`. Ambos trazem “Reis” e “Primeiro Livro de Samuel” na abertura. A introdução aos quatro livros precede o capítulo em cada exemplar. [Coleção original](https://drive.google.com/drive/folders/1mvO_FCFjprnPMe1lRw9zQQ5FbRCMVkFC) · [Sumário e volumes de 1950](https://alexandriacatolica.blogspot.com/2021/01/colecao-biblia-vulgata-pe-figueiredo.html)

Na Douay-Rheims, **2 Samuel** tem 24 capítulos conferidos com o Wikisource. O mesmo cotejo na Vulgata Clementina, sob o título *Liber II Regum*, recuperou a continuação de 19:40. [Conferência do inglês e do latim](editorial/pendencias/douay-rheims-2-samuel-livro-cotejo.md)

A [Douay-Rheims de 1 Samuel](edicoes/douay-rheims/1-samuel/index.json) tem 31 capítulos e 811 versículos. O livro começa com Elcana e termina com o sepultamento em Jabes. [Conferência de 1 Samuel](editorial/pendencias/douay-rheims-1-samuel-livro-cotejo.md) · [Extrator](scripts/extrair_wikisource.py)

## Leitor local

Com Node.js 24 e npm instalados, execute `npm ci` e `npm run dev`. O comando `npm run build` gera o site estático em `dist/`, incluindo os PDFs por padrão. Execute `npm run verificar:site` para conferir o tamanho, os links e a [indexação dos capítulos](docs/indexacao.md).

O [guia de publicação dos fac-símiles](docs/hospedagem-pdfs.md) explica a configuração da Cloudflare, o envio dos PDFs e a volta ao GitHub Pages. O leitor e o Android acessam os PDFs em `/pdfs/` nas duas configurações. Veja a ordem da migração no guia antes de publicar.

O [guia de estatísticas de uso](docs/estatisticas.md) explica a participação opcional em produção, os eventos de navegação e a análise de descoberta de recursos no site e no Android.

Para testar o PWA, execute `npm run build` e `npm run preview`. O [guia de leitura sem internet](docs/leitura-offline.md) explica como baixar as quatro edições e atualizar os livros no aparelho.

## Android

O [leitor Android nativo](apps/android/README.md) começa em Gênesis 1 de 1950 e retoma a última leitura ao reabrir. Permite [comparar até quatro edições offline](docs/android/comparacao.md), consultar [fac-símiles e diagramas](docs/android/fontes.md) e usar [índices, introduções e sumários](docs/android/indices.md), notas, dois temas e [navegação entre capítulos e livros](docs/android/navegacao.md). O menu inclui [atualizações por livro](docs/android/acervo.md), conforme o [plano](docs/plano-android.md). O [inventário de recursos](docs/android/recursos.md) e o [roteiro de comparação](docs/android/paridade.md) orientam as mudanças nas duas plataformas.
