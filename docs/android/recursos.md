# Recursos do site e componentes do Android

[Plano](../plano-android.md) · [Identidade e comparação visual](paridade.md) · [Acervo e atualizações](acervo.md)

A coluna **Site** descreve a referência existente. A coluna **Android** orienta a implementação nativa em Kotlin, Jetpack Compose e Material 3. Os códigos identificam os fluxos nas revisões do monorepo. Cada seção pode ser trabalhada separadamente.

Base de 20/12/2026, commit `f92d6fef`. Conferi no [site publicado](https://bibliatraduzida.com/) o início, a grade de Gênesis, o índice, o capítulo 1, a nota (1), a seleção das quatro edições e a abertura do painel de download em janela de 390 × 844 px. Conferi a comparação em 1.280 × 800 px e, em 800 × 1.024 px, os dois temas e o retorno de foco ao fechar a nota. Os outros fluxos e estados de erro foram levantados no código e no acervo. As janelas simulam larguras de navegador. A validação do Android abrange o emulador e o Robolectric. Ainda falta conferir em aparelhos físicos.

### Estado do leitor Android

O [primeiro leitor](leitor-inicial.md) implementou L01 e N01, notas e preferência de tema em Gênesis 1. Na [etapa 2.1](navegacao.md), O01 abrange os 5.336 capítulos das quatro edições. O app implementa a navegação de N02–N06 dentro do leitor e reconhece os formatos de L02–L03 e chamadas de R01. Na [etapa 2.2](indices.md), a abertura permanece no leitor, com dica inicial, menu, índices e retomada da última passagem. A [etapa 2.3](refinamento.md) acrescenta retomada por linha, controles por teclado e ajustes de acessibilidade. Permanecem previstos mídia, comparação, atualização e painéis laterais. A conferência automatizada da estrutura do texto não equivale à revisão editorial nem à validação visual de cada capítulo.

A [etapa 3](passagens.md) implementa o compartilhamento individual, o destaque, os destinos públicos e os detalhes editoriais. O Android precisa da associação de domínio de produção antes de poder abrir automaticamente links da web em aparelhos de terceiros. As verificações desta etapa tratam os JSONs como fonte pronta.

## Início e índices

| ID | Site | Android proposto |
| --- | --- | --- |
| I01 | Título, subtítulo, tema, downloads e 73 livros agrupados em ordem canônica. No celular, abas Antigo e Novo Testamento com a última seleção salva. Em tela maior, listas lado a lado. | O leitor abre diretamente. A primeira abertura ensina a trocar de livro. Os 46 livros do AT e 27 do NT ficam nas abas dos índices de edição e na seleção rápida. A grade se adapta à janela e à escala de texto. Celulares em retrato, tablets a partir de 600 dp na menor dimensão com rotação livre. |
| I02 | **Continuar lendo** aparece só com histórico. Até quatro livros distintos em ordem de uso. Trocar a edição de um livro substitui sua entrada. No celular, a faixa horizontal fica na parte de baixo e se solta no fim. | Retomar uma única posição ao abrir o app. Guardar edição, livro, capítulo, versículo e ocorrência, item da lista, deslocamento e posição da barra. Na mesma largura e escala, restaurar os pixels. Em outra, localizar o caractere da linha pela ocorrência e pela identidade do texto. A lista de recentes fica para avaliação futura. |
| I03 | A lista de livros usa a edição mais recente ou Figueiredo 1950. Quatro cartões identificam edição e idioma. Online vão ao índice da edição. O PWA sem rede tenta abrir seu início. | O menu de qualquer tela abre os quatro cartões, com idioma e nome. Cada cartão leva ao índice da edição mesmo sem conexão. O seletor na barra do leitor mantém sua função de trocar de tradução na passagem. |
| I04 | Índice da edição com descrição, ler Gênesis 1, comparar, saltar de testamento, grupos, contagem de capítulos, fonte, exemplo de citação e voltar ao início. | Apresentação, acesso a Gênesis 1, abas por testamento, grupos, contagens, fonte e exemplo de citação. A fonte externa requer navegador e rede. Comparação fica para a etapa 4. |
| I05 | Índice do livro com caminho de navegação, grupo, título da edição, contagem de salmos ou capítulos, sumários ou números, outras edições e retorno ao topo. | A barra identifica a edição e dá acesso ao índice dela. Botões segmentados alternam números e sumários para livros com vários capítulos e pelo menos um cabeçalho. Manter notas, caixa, itálicos e seções. Nas lacunas aparecem apenas os números. Outras edições no fim do índice. |
| I06 | Introdução expansível no índice com links internos, fac-símile quando disponível, atalho aos capítulos e opção de recolher. No capítulo também abre pelo seletor. | Expandir no índice ou chegar com a introdução aberta pela grade do leitor. Navegar por âncoras e referências de capítulo, ir aos capítulos e recolher. Links editoriais de mídia abrem no navegador externo. Ocultar se ausente. |

Referências no [início](../../src/pages/index.astro), [catálogo](../../src/data/catalog.js), [índice de edição](../../src/pages/%5Bedicao%5D/index.astro), [índice de livro](../../src/pages/%5Bedicao%5D/%5Blivro%5D/index.astro), [regras de sumários](../../src/utils/book-index.js) e [estilos dos índices](../../src/styles/indices.css). Os nomes canônicos de navegação vêm do catálogo do site. As descrições do app foram adaptadas para a instalação offline. Ao mudar as fontes do Astro, conferir também os endereços em `CatalogScreen.kt`.

## Navegação e gestos

| ID | Site | Android proposto |
| --- | --- | --- |
| N01 | Edição no canto superior esquerdo, início, download e tema. O cabeçalho sai junto com o texto. Livro, capítulo e sumário estão abaixo. | A barra retrátil conserva os seletores de livro, edição e capítulo. No menu ficam Índice do livro, Índice da edição, Edições disponíveis e tema. A barra reaparece na inversão da rolagem e o sumário permanece no corpo. |
| N02 | A edição ativa vem marcada. A troca preserva o livro e o capítulo quando possível. Há destino alternativo se o livro faltar. | Tocar na edição abre uma folha com quatro opções e indicação da ativa. Mantém o livro, capítulo e primeiro versículo da lista por número lógico e ocorrência quando possível. |
| N03 | Tocar no livro durante a leitura abre a lista agrupada, depois a grade com o capítulo atual, **Ver índice do livro** e voltar à lista. No início, o livro já abre a grade. Livros de capítulo único abrem diretamente. | O ícone ou nome do livro abre a lista por testamento com contagens. Voltar da grade retorna à lista se veio dela. Livros de capítulo único abrem diretamente pela lista. No índice da edição esses livros têm página própria. |
| N04 | Tocar no título do capítulo abre a grade do próprio livro, com o atual destacado e entrada para a introdução. Menus fecham ao tocar fora ou usar Esc. | Título ou ícone abre a grade no capítulo ativo. Há atalhos para Livros, Índice do livro e Introdução quando disponível. Voltar do índice retorna à passagem na mesma posição. |
| N05 | Rodapé com anterior e próximo, passagem entre livros, trilha até os índices, voltar ao topo e relatar problema por e-mail. Os extremos não dão a volta. | O rodapé mantém os destinos adjacentes e o topo, sem dar a volta. O acesso aos índices fica no menu da barra. Relatar por e-mail segue previsto. |
| N06 | Arrastar à esquerda avança, à direita volta. Permite cancelar e mostra prévia da edição principal. Não dispara em seleção, toque em controle, zoom, multitouch, painel aberto ou rolagem vertical. | Virada com prévia do vizinho, sombra e luz na borda. No topo, a barra fica parada. O movimento acompanha o dedo. Recuar 56 dp depois de avançar cancela a virada mesmo quando o dedo para antes de soltar. Reservar as bordas do sistema, respeitar o toque longo e a escala de animação. Confirmar a passagem apenas ao terminar a virada. |
| N07 | Ações de comparar e abrir fontes ficam fixas embaixo até 1.071 px. Na tela larga, flutuam à direita. | `BottomAppBar` com **Comparar** e fontes pertinentes. Se faltar largura, agrupar as fontes num menu. Em tablet, reservar espaço lateral para não cobrir a última coluna. |

A rolagem do cabeçalho deve acompanhar apenas a leitura ativa. Abrir ou rolar uma nota, restaurar um link ou girar o aparelho não deve fazer a barra oscilar nem deslocar o versículo de referência. Conservar os controles acessíveis com fonte ampliada.

Referências no [layout do capítulo](../../src/layouts/Chapter.astro), [cliente](../../src/scripts/client.js), [gesto de troca](../../src/scripts/chapter-swipe.js) e [testes de gesto](../../tests/chapter-swipe.test.js).

## Leitura e compartilhamento

| ID | Site | Android proposto |
| --- | --- | --- |
| L01 | Texto em Literata, alternância manual claro/escuro, coluna central, sumário em itálico, números menores em vermelho na margem e linhas seguintes alinhadas com o texto. | `LazyColumn` com chaves estáveis, tipografia escalável e a [paleta do leitor](../../shared/tema.json). Conservar a hierarquia visual e a largura confortável na paisagem. |
| L02 | Epígrafe de número zero sem algarismo visível, estrofes antes do versículo e biografias após a leitura. Trechos proféticos, ênfases, quebras, vozes do Cântico e anotações “À margem”. | Modelo de blocos e [texto anotado e selecionável](https://developer.android.com/develop/ui/compose/text/user-interactions) com `AnnotatedString`, `LinkAnnotation` e `SelectionContainer`. Usar itálico real. Respeitar idioma e grafia de cada edição. |
| L03 | A seção `bis` mantém título, sumário e numeração próprios. O número para navegação pode divergir do número impresso. | Separar identificador lógico, número visível e seção. Reproduzir a normalização de `readingVerses`. Nunca usar posição na lista ou algarismo impresso como identificador único. |
| L04 | Tocar em número positivo marca o versículo, atualiza `?v=` e oferece compartilhar texto, referência e link. Em navegador sem compartilhamento, oferece cópia. | O [painel de compartilhamento](compartilhamento.md) abre pelo número, pelas alças de seleção ou pelo menu do leitor. A passagem escolhida aparece no painel, sem marcar a página. Texto numerado com link opcional, link avulso, até cinco imagens e PDF para capítulos. A referência conserva a numeração impressa e o link abre no primeiro versículo lógico. |
| L05 | O link direto restaura a comparação antes de marcar e rolar até o versículo. O histórico do início guarda o capítulo. | O filtro de [Android App Links](passagens.md#associação-pública-do-domínio) abrange raiz, edições, livros e capítulos. A publicação no Pages usa a impressão do certificado de distribuição. O app recebe o link a frio ou já aberto e marca o versículo sem compartilhar. Tocar no texto ou abrir o compartilhamento dispensa o destaque. Até a etapa 4, abre apenas a edição principal. A raiz retoma a leitura. |

Exemplo de rota pública em `/figueiredo/salmos/9/?compare=all&v=22`. Na edição principal, a âncora 22 é o número impresso 1 do Salmo 10. Ao mudar de capítulo, preservar as comparações e limpar o destaque. Abrir caminhos inválidos com uma saída para o índice. Manter arquivos de mídia fora das rotas capturadas.

## Notas e correções

| ID | Site | Android proposto |
| --- | --- | --- |
| R01 | Chamadas no título, sumário, estrofe, dentro do versículo ou ao fim. O sinal pode ser diferente do rótulo do rodapé. Há várias chamadas por versículo. | Anotar o intervalo exato do texto. Manter sinal, ênfase, posição e rótulo. Resolver pela edição, passagem, chave e ocorrência. Ampliar o toque nas proximidades do sinal. Oferecer cada chamada também como ação de acessibilidade, preservando o link de teclado. |
| R02 | No celular, nota em painel inferior com alça, fechar, fundo escurecido, rolagem, indicador e esmaecimento quando há mais texto. Em tela maior, nota junto à chamada. | [ModalBottomSheet](https://developer.android.com/develop/ui/compose/components/bottom-sheets) com rolagem própria. Rótulos com mais de duas linhas acompanham o corpo. Fechar fica à vista. Reabrir no início da nota. Em tablet amplo, está previsto um [painel lateral](https://developer.android.com/develop/ui/compose/layouts/adaptive/build-a-supporting-pane-layout). |
| R03 | Uma correção pode abrir diretamente do texto, da margem ou do sumário, ou dentro de uma nota. Cada trecho tem seu próprio destino. | Uma folha mostra sugestão ou trecho apagado, descrição, contexto, localização, explicação e fonte conforme o JSON. O recorte é solicitado por toque. Uma falha mantém o texto e permite tentar novamente. O PDF e a foto integral abrem externamente. |
| R04 | Toque fora, fechar, Esc ou arrasto para baixo no topo encerram o painel. Correção aninhada pode ser fechada antes da nota. | Voltar ou Esc dentro da evidência aninhada retorna à nota com sua rolagem. Uma chamada direta volta ao leitor ou índice. O botão de fechar encerra a folha inteira. |

Nos campos legados `nota` e `notas`, resolver listas e chaves separadas por vírgula e numerar pela primeira ocorrência. Se a chave já tiver chamada no texto, evitar duplicação. Preservar `sumarioNota`, `tituloNota`, seus sinais, `notaEditorial` e as referências a correções. Tratar as indicações de voz entre sinais angulares como texto. Registrar marcação desconhecida para conferência, sem descartá-la silenciosamente.

O acervo analisado tem 18.627 entradas de notas. Encontramos marcação em 12.045 rótulos ou corpos e listas de correções em 737 notas, com sobreposição. Um menu de ações simples perderia informações.

Referências na [renderização](../../src/utils/render.js), [leitura offline](../../src/scripts/offline-reader.js) e [estilos do leitor](../../src/styles/global.css).

## Comparação

| ID | Site | Android proposto |
| --- | --- | --- |
| C01 | **Comparar** oferece até três edições adicionais, **Todas as edições**, marcação parcial e contador de extras. Alteração imediata. Remover a última restaura a leitura individual. | Painel com [Checkbox e TriStateCheckbox](https://developer.android.com/develop/ui/compose/components/checkbox) e contador. Preservar a passagem ao selecionar ou remover edições. |
| C02 | `?compare=all` ou lista de IDs por vírgula. A ordem vem do catálogo. Ignora repetidos, desconhecidos e edição principal. Ao trocar a principal, a nova sai da lista de extras. | Modelo único de seleção. Manter as demais escolhas ao navegar. Carregar em paralelo, descartar respostas atrasadas e sinalizar indisponibilidade por edição. |
| C03 | A grade reúne os números lógicos das edições em ordem. Lacunas ficam vazias. As biografias aparecem ao fim. Um toque marca a mesma posição em todas. | Uma linha por número lógico, com mapa de versículos por edição. A ausência em uma tradução não desloca as outras. Distinguir ausência de versículo de erro ao abrir o capítulo. |
| C04 | Até 600 px, edições empilhadas por versículo, rótulo na primeira ocorrência e filetes laterais. Preserva o sumário principal e as notas de título. Acima disso, duas a quatro colunas com cabeçalhos, sumários, fontes e ação de desfazer. | Empilhar quando a largura útil por coluna for insuficiente, mesmo no tablet. Manter as linhas alinhadas em modo amplo. Permitir consultar sumários e fontes secundárias também no modo compacto. Anunciar a edição de cada célula no TalkBack. |

**Diferença intencional no tablet em retrato.** Em 800 × 1.024 px, a web ainda mostra as quatro colunas. Algumas linhas de Gênesis 1 ficam com duas ou três palavras e a nota (1) aberta cobre as colunas centrais. Para o app, testar duas edições lado a lado e empilhar três ou quatro por versículo nessa largura. Abrir a nota embaixo se o painel lateral deixar pouco espaço. Nunca encolher a letra para encaixar mais colunas. Ao mudar de disposição, manter o mesmo versículo à vista.

Referências no [seletor](../../src/utils/comparison.js), em `renderCompareGrid` e `loadCompareChapter` do [cliente](../../src/scripts/client.js).

## Fontes e mídia

| ID | Site | Android proposto |
| --- | --- | --- |
| M01 | Nas duas edições portuguesas, abrir PDF original ou de 1950. Introduções podem compartilhar o mesmo fac-símile. Fotos e links de correções podem indicar página específica. | Resolver endereços relativos no domínio público e preservar a página indicada. Carregar somente após solicitação. Manter contexto e posição ao voltar. |
| M02 | Abaixo de 768 px, PDF em tela modal com carregamento, erro, páginas, pinça, ampliar, reduzir, 100% e ajustar à largura. Em janela maior, painel lateral. | Visualizador nativo sob demanda, em tela inteira ou ao lado do texto. Avaliar [PdfRenderer](https://developer.android.com/reference/android/graphics/pdf/PdfRenderer) com páginas visíveis e cache limitado. Manter centro do zoom e permitir nova tentativa. |
| M03 | Wikisource só aparece se houver `link` no capítulo. No celular abre fora, na tela maior usa painel. Mídia indisponível avisa que requer internet. | Abrir fontes externas no navegador. Não oferecer link inexistente. Distinguir falta de rede e recurso indisponível sem interromper a leitura. |
| M04 | Existe uma tela alternativa para capítulo português sem transcrição, com seleção dos dois PDFs. Oculta comparação e gesto de troca. | Estado de contingência com descrição, acesso às fontes e saída para o índice. Uma falha de atualização deve recuperar o texto anterior. Todos os capítulos da revisão analisada têm texto. |

Referências nos [caminhos de PDF](../../src/utils/chapter.js) e [controles](../../src/scripts/client.js).

## Instalação e textos offline

| ID | Site | Android proposto |
| --- | --- | --- |
| O01 | Manifesto, instalação pelo navegador, instruções de iOS, dispensa do convite, armazenamento de visitas, prévias e comparações pelo service worker. | Recursos específicos da web. No app, a instalação já inclui as quatro edições e os índices. Não mostrar “Instalar” nem “Baixar tudo”. |
| O02 | Atalho no início e no capítulo, dica até duas vezes, ponto de pendência e círculo de progresso. Painel com tamanho por edição, livros incluídos e aviso sobre mídia. | **Textos e atualizações** mostra revisão instalada, última consulta, diferenças por livro e bytes para atualizar. Indicador somente quando houver novidades ou tarefa pendente. |
| O03 | Baixar, pausar, retomar, ver pendências, concluir e atualizar apenas pacotes alterados. O leitor pode fechar o painel durante a transferência. | Atualizações iniciadas pelo usuário, progresso recuperável e leitura da revisão válida durante a tarefa. Indicar falha de rede, espaço ou validação. |
| O04 | Remover download com confirmação preserva histórico e páginas visitadas. Atualizações da interface são comunicadas separadamente. | Remover só as atualizações locais. Explicar a volta aos textos do APK. Separar a versão do conteúdo da versão instalada do aplicativo. |
| O05 | O favicon, o atalho iOS e o PWA conservam os PNGs em `public/icons/`. | [Ícone do aplicativo](../../shared/icones/README.md) com retrato do Pe. Figueiredo sobre amarelo de pergaminho. O Android aplica a máscara. A versão temática usa a silhueta e a Bíblia aberta. O recurso para notificações está disponível para uso futuro. |

Referências no [painel](../../src/components/Downloads.astro), [fluxo de download](../../src/scripts/downloads.js), [estados](../../src/utils/downloads.js), [armazenamento](../../src/utils/offline-store.js) e [guia do PWA](../leitura-offline.md). O [plano do acervo nativo](acervo.md) descreve como testar a instalação e as trocas de revisão.
