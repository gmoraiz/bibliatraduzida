# Bíblia Traduzida no Android

**Decisão de 20/12/2026 — Android nativo com Kotlin, Jetpack Compose e Material 3.** O site continua com Astro e o PWA atual. Cada plataforma tem sua própria interface. O repositório compartilha o acervo, a identidade visual e os casos de teste. O aplicativo abre as quatro edições em modo avião desde a instalação. A versão 0.5.2 permite consultar as revisões e baixar os livros atualizados.

O [projeto Android](../apps/android/README.md) inclui os 5.336 capítulos das quatro edições. A versão 0.5.2 abre em Gênesis 1 de 1950 no primeiro acesso e retoma a última passagem e as edições escolhidas nas aberturas seguintes. Os índices, as introduções, as explicações editoriais, a comparação e a criação de imagens e PDFs funcionam em modo avião. Consulte o [primeiro leitor](android/leitor-inicial.md), a [navegação](android/navegacao.md), os [índices](android/indices.md), o [refinamento do leitor](android/refinamento.md), os [links, citações e notas](android/passagens.md), o [compartilhamento](android/compartilhamento.md), a [comparação de edições](android/comparacao.md), a [consulta às fontes](android/fontes.md) e a [atualização por livro](android/acervo.md).

| Para trabalhar em | Abrir |
| --- | --- |
| Telas, controles e gestos | [Inventário de 34 recursos do site e equivalentes nativos](android/recursos.md) |
| Fonte, cores e diferenças intencionais | [Regras e cenários de comparação](android/paridade.md) e [referência visual](../shared/tema.json) |
| JSONs do APK, tamanhos e atualizações | [Plano do acervo offline e ensaio reproduzível](android/acervo.md) |

## Experiência de leitura

- **Identidade.** Embutir Literata e manter as paletas clara e escura do site. A escala de texto, o espaço para toque e as quebras de linha respeitam o aparelho.
- **Celular.** Manter todas as telas em retrato quando a menor dimensão do aparelho for inferior a 600 dp. Ao avançar no capítulo, liberar espaço para o texto. Ao inverter a rolagem, mostrar de imediato o cabeçalho compacto com edição, livro e capítulo. Usar painéis inferiores para notas, seleção de livros e comparação.
- **Abertura e menu.** A leitura é a raiz da navegação. Uma dica ensina a trocar de livro na primeira abertura. O menu reúne os índices do livro e da edição, as quatro edições disponíveis e a escolha de tema. Manter à mão os seletores de livro, capítulo e edição. Usar o mesmo menu para ações ocasionais que surgirem, como preferências e consulta de atualizações. O início próprio da web não tem uma tela separada no Android.
- **Comparação.** Manter **Comparar edições** no menu e no seletor de edição. Durante a comparação, o contador na barra retrátil reabre as opções. Evitar controles fixos no rodapé. Empilhar traduções por versículo quando a largura ou a escala do texto prejudicar a leitura em colunas.
- **Tablet.** A partir de 600 dp na menor dimensão da tela, respeitar a rotação do sistema. Manter essa possibilidade quando o tablet dividir a tela. Adaptar o conteúdo à largura útil da janela. Preservar o ponto da leitura durante redimensionamento e rotação. Em etapas futuras, avaliar notas ou fontes ao lado da passagem.
- **Atualizações.** A base do APK é legível sem cadastro, rede ou download inicial. O usuário decide quando baixar os livros que mudaram. Uma transferência interrompida preserva a leitura.

## Organização no monorepo

| Local | Responsabilidade |
| --- | --- |
| `src/`, `public/`, `astro.config.mjs` | Web e PWA atuais. Manter os caminhos existentes. |
| `apps/android/` | Projeto Gradle independente, Kotlin, Compose, recursos, testes e Gradle Wrapper. |
| `edicoes/` | Fonte editorial única. Cada build gera seus próprios artefatos. |
| `shared/` | Referências comuns a web e Android. Começar com a identidade visual. |
| `scripts/`, `material/`, `editorial/` | Preservar o fluxo de edição. Incluir no app apenas o material de leitura previsto. |

A web continua com [publicação no Pages](../.github/workflows/deploy.yml). O Android terá build próprio. Gerar o APK de teste e, se distribuído no Google Play, o [AAB](https://developer.android.com/guide/app-bundle) do mesmo commit aprovado. Registrar a revisão do acervo para comparar com o site. Uma mudança em Compose não exige republicar o PWA.

## Implementar em partes

Cada etapa deve poder ser demonstrada e testada sozinha. Usar os códigos do inventário para ler apenas as seções pertinentes.

| Etapa | Recorte | Critério para concluir |
| --- | --- | --- |
| 1. Leitor mínimo | L01, L02, N01, R01 e R02 | Um APK de teste abre Gênesis 1 de 1950 offline com Literata e os dois temas. Rolar, revelar a barra, abrir a nota (1) e voltar ao mesmo ponto. |
| 2.1. Acervo e navegação no leitor | N02–N06, O01 | Abrir as quatro edições offline. Trocar edição, livro e capítulo. Avançar e voltar por gesto e rodapé. |
| 2.2. [Índices e retomada](android/indices.md) | I01, I03–I06, N01, N03–N04, parte de I02 | Abrir na leitura, ensinar a trocar de livro, consultar introduções, sumários e grade, voltar à passagem e retomar a rolagem ao reabrir. |
| 2.3. [Acessibilidade e robustez da leitura](android/refinamento.md) | I02, N06, L02–L03, R01–R04 | Retomar pela linha com mudança de fonte ou janela. Testar foco, toque, teclado e gestos. Medir abertura, navegação e memória. Manter apenas uma posição no aparelho. |
| 3. [Links, citações e notas](android/passagens.md) | L02–L05, R01–R04 | Usar os JSONs prontos. Manter as particularidades de cada edição no leitor e ao compartilhar. Resolver links pelo catálogo e detalhes pelo trecho. Antes da distribuição, validar a associação pública do domínio com o certificado de produção. |
| 3.1. [Compartilhamento de passagens](android/compartilhamento.md) | L02, L04–L05 | Selecionar palavras e versículos. Manter a numeração no texto. Gerar uma imagem alta ou até cinco com aviso de continuação. Oferecer PDF completo para capítulos. |
| 4. [Comparação adaptativa](android/comparacao.md) | C01–C04, N07, I04, L04–L05 | Duas a quatro edições em janelas compactas e amplas. Alterar a seleção, girar e abrir notas sem perder a referência. |
| 5.1. [Fontes e mídia](android/fontes.md) | M01–M04 | Consultar PDFs sob demanda, ampliar diagramas offline, abrir o Wikisource e oferecer saída quando faltar texto. |
| 5.2. [Atualização por livro](android/acervo.md) | O02–O04 | Aplicar uma revisão de um único livro, simular interrupção e confirmar leitura offline depois da atualização. |
| 6. [Teste interno](android/teste-interno.md) | Todas as telas disponíveis | Validar instalação limpa e atualização sobre uma versão anterior, fluidez, acessibilidade e diferenças visuais em aparelhos reais. Há resultados dos emuladores e do [Galaxy S26 no BrowserStack](android/teste-interno.md#galaxy-s26-no-browserstack). |

**Manter Gênesis 1 e a nota (1) como cenário de regressão.** Antes de ampliar os componentes, repetir o fluxo de rolagem, abertura e retorno em aparelho. A primeira versão pública deve incluir as quatro edições completas e o atualizador de textos.

## Desempenho

Proposta para validar em um celular de entrada e um intermediário, usando build de produção ou equivalente. Registrar modelo, sistema, revisão e tamanho de fonte. Medir com [Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics) e [APK Analyzer](https://developer.android.com/studio/debug/apk-analyzer). Comparar com o PWA já baixado no mesmo aparelho.

- Medir separadamente abertura a frio até o texto utilizável, troca de capítulo, abertura de nota e comparação. Como metas iniciais, mediana até 2 s na abertura e 95% das trocas simples até 200 ms, descontada a animação. Reavaliar após o primeiro APK.
- Testar o Salmo 118 em quatro edições, com 706 itens de leitura. Buscar 95% das primeiras telas de comparação em até 600 ms. Medir quadros atrasados na rolagem e verificar se a memória estabiliza após 100 trocas.
- Usar listas sob demanda e chaves estáveis por passagem. Manter a leitura de arquivos e a interpretação do texto fora da thread de interface. Evitar recompor todo o capítulo durante a rolagem da barra ou ao abrir uma nota.
- Registrar tamanho do APK, download estimado e espaço instalado. As [medições de compressão](android/acervo.md) cobrem apenas o conteúdo.
