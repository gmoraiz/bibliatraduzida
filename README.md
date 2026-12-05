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
| 2 Samuel (`2-samuel`) | 24 PDFs em `edicoes/figueiredo/2-samuel/`. Conferir e usar para o OCR. | Faltam os recortes e o texto. |

O capítulo 1 de **1 Samuel** começa na página física **25** de `material/biblia-figueiredo-original/at-05.pdf` e na página física **9** de `material/biblia-figueiredo-1950/volume-03.pdf`. Ambos trazem “Reis” e “Primeiro Livro de Samuel” na abertura. A introdução aos quatro livros precede o capítulo em cada exemplar. [Coleção original](https://drive.google.com/drive/folders/1mvO_FCFjprnPMe1lRw9zQQ5FbRCMVkFC) · [Sumário e volumes de 1950](https://alexandriacatolica.blogspot.com/2021/01/colecao-biblia-vulgata-pe-figueiredo.html)

**Pendência na comparação em inglês.** Os JSONs publicados da Douay-Rheims sob `1-samuel` e `2-samuel` contêm 1 e 2 Reis (22 e 25 capítulos). As cópias de Samuel para revisão ficam em `material/wikisource/douay-rheims/` e podem ser recriadas com o [extrator do Wikisource](scripts/extrair_wikisource.py). Antes de publicar, confira os 31 e 24 capítulos e reconcilie os índices e arquivos antigos, inclusive o capítulo 25 indevido em `2-samuel`. A Vulgata do projeto usa `Liber I Regum` e `Liber II Regum` para Samuel. [1 Samuel em inglês](https://en.wikisource.org/wiki/Bible_(Douay-Rheims,_Challoner)/1_Samuel) · [2 Samuel em inglês](https://en.wikisource.org/wiki/Bible_(Douay-Rheims,_Challoner)/2_Samuel)

## Leitor local

Com Node.js e npm instalados, execute `npm ci` e `npm run dev`. O comando `npm run build` gera o site estático em `dist/`. Os fac-símiles já publicados em `edicoes/` continuam nos endereços usados pelo leitor.
