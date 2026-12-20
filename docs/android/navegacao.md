# Navegação offline no Android 0.2.0

[Projeto e comandos](../../apps/android/README.md) · [Acervo](acervo.md) · [Inventário](recursos.md) · [Roteiro](paridade.md) · [Etapa anterior](leitor-inicial.md) · [Etapa 2.2](indices.md)

## Entrega da etapa 2.1

O leitor abre em Gênesis 1 de Pe. Figueiredo (1950). A barra permite escolher edição, livro, capítulo e tema. O nome do livro e o título do capítulo também abrem os seletores. A lista separa os testamentos e conserva a ordem dos grupos em cada edição. Há 73 livros e 1.334 capítulos por edição. O rodapé mostra a passagem anterior, a próxima e o retorno ao topo.

A referência local foi o checkout `f92d6fef`, com o último commit de `edicoes/` em `f091af42`. O [site publicado](https://bibliatraduzida.com/figueiredo/genesis/1/) não informou a revisão implantada. Os resultados abaixo cobrem os fluxos exercitados. O conteúdo bíblico e o site permaneceram intactos.

## Decisões do leitor

- [Preparação do acervo](../../apps/android/app/build.gradle.kts) no Gradle. O aplicativo lê um índice de navegação de 64.482 bytes. O [ViewModel](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ReaderViewModel.kt) interpreta o capítulo fora da thread principal e reaproveita até dois vizinhos. Um novo destino cancela a carga anterior. Os originais ficam em `edicoes/`.
- [Posição da leitura](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/Navigation.kt) por edição, livro e número de capítulo. Ao trocar apenas de edição, buscar o primeiro versículo da lista por número lógico e ocorrência. Sem correspondência exata, procurar a primeira ocorrência do número, depois o próximo número disponível ou o último item. Uma troca de capítulo começa pelo título.
- [Virada de página](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/PageTurn.kt) com camadas do Compose. A folha superior acompanha o dedo. A inferior percorre 14% da largura, com sombra e luz variáveis na borda. O texto conserva a escala. A barra é compartilhada no topo e acompanha a página quando contém a referência da leitura rolada. A prévia fica fora da navegação por acessibilidade.
- Arrastar para a esquerda avança. Arrastar para a direita volta. O movimento horizontal deve predominar sobre o vertical por um fator de 1,5. Reservar 28 dp nas bordas. Soltar depois de 30% da largura ou fazer um gesto rápido a partir de 56 dp confirma a virada. Recuar antes de soltar permite cancelar. A passagem só muda no fim da animação. Com escala de animação zero, o gesto funciona sem deslocar a página.
- [Leitura do capítulo](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/Chapter.kt) com intervalos de ênfase, chamadas explícitas e legadas, títulos de seção, estrofes, epígrafes, margens, biografias e numeração impressa independente das chaves da lista. Os colchetes de correção levam ao texto da nota. Fotografias e detalhes por trecho ainda estão previstos.

## Comparação e correções

A referência web principal foi o Chrome em 390 × 844 px. Também houve verificações da grade ou do seletor em 844 × 390, 800 × 1.024 e 1.280 × 800 px. No Android foram usados o Pixel API 37 temporário com WHPX, 1.080 × 2.400 px e 420 dpi, e o Robolectric API 35 nas janelas de 390 × 844, 800 × 1.024 e 1.280 × 800 dp.

| Fluxo | Resultado observado e diferença intencional |
| --- | --- |
| L01, N01, O01 | As capturas do Pixel antes e depois mostram Gênesis 1. A nova barra reúne as escolhas sem acrescentar uma linha ao corpo do capítulo. A versão 0.2.0 abriu em instalação limpa com modo avião ativo. A preferência escura sobreviveu ao reinício do processo. |
| N02 | Conferidas as quatro edições em Gênesis 1 no site e a troca em Gênesis 2 no Android. Também foram comparadas capturas de Gênesis 2 nas quatro edições. O app usa uma folha com opções grandes. Em Gênesis 1,12, o versículo 12 ficou visível na passagem de 1950 à Vulgata. |
| N03, N04 | O livro de Judas abriu direto nas duas plataformas. Na grade móvel do site foi preciso rolar para ver o Salmo 118. A grade nativa já exibe a seleção. Corrigido o Voltar da grade aberta pela lista, que fechava a folha inteira. A grade continuou aberta ao girar com fonte 1,6×. |
| N05, N06 | Gênesis 50 → Êxodo 1 e volta por rodapé e gesto. Os extremos em Gênesis 1 e Apocalipse 22 não dão a volta. O app informa o livro e o capítulo no rodapé. Arrastos curtos, diagonais, de borda e com palavra selecionada foram conferidos no site e no app. No Pixel, dois dedos e arrasto na nota também mantiveram o capítulo. |
| N06 | A gravação inicial mostrou controles duplicados. A barra passou a ficar parada no topo. Uma segunda falha permitia virar a página depois de selecionar uma palavra. O primeiro arrasto agora desfaz a seleção e preserva a leitura. Conferidos os temas claro e escuro e o retorno com escala de animação zero. |
| R01, R02, R04 | A nota (1) de Gênesis 1 rola separadamente e sobrevive à rotação. Fechar e Voltar preservam a posição. A nota (3) de Apocalipse 4,3 foi comparada no celular. Rótulos com mais de duas linhas rolam com o corpo para manter o botão de fechar acessível. |

## Evidência e medições

- APK de debug em `apps/android/app/build/outputs/apk/debug/app-debug.apk`, com **28.222.636 bytes**. Assinatura v1 e v2 conferida. SDK mínimo 23, alvo 37. O APK dispensa a permissão de internet.
- Conferência byte a byte dos 5.629 JSONs empacotados, três TTF e licença. Os JSONs ocupam 36.739.458 bytes brutos e 14.651.072 bytes comprimidos dentro do APK, sem contar os cabeçalhos do ZIP. Todos os caminhos do índice gerado foram conferidos no pacote.
- Passaram 19 testes locais, incluindo a leitura dos 5.336 capítulos, 143.351 itens numerados ou epígrafes e correspondência das chaves de notas. Passaram também 11 testes instrumentados no Pixel e 18 testes Node de tema, gestos, índices e renderização. Lint com zero erros e cinco avisos de versões mais novas.
- Em modo avião, 50 gestos levaram de Gênesis 1 a Êxodo 1 e 50 trouxeram a leitura de volta. As capturas a cada dez gestos coincidiram com os destinos esperados. O PSS de `dumpsys meminfo` começou em 69.395 KiB, chegou a 78.886 KiB nas amostras, marcou 78.830 KiB na centésima troca e caiu para 72.682 KiB após a pausa. Essa amostra de debug foi feita antes do último ajuste de seleção. Não mede a fluidez nem o consumo de um aparelho físico em produção.
- Artefatos locais desta execução em `apps/android/build/etapa21/`. A galeria `comparacao.html` incorpora o vídeo e os pares de capturas. `virada.mp4` registra avanço, retorno, cancelamento e novo avanço. `memoria.txt` e `ciclo-*.png` registram as trocas. `pixel-11.txt` contém a execução instrumentada. As capturas são saídas de build e podem ser apagadas por uma limpeza do projeto.
- Para repetir os testes, use os [comandos do projeto](../../apps/android/README.md). O argumento de instrumentação `-e evidence true` habilita as capturas de `NavigationUiTest` no cache do pacote de debug. A automação usa Espresso 3.7.0 para a API 37.

## Próximo recorte

Implementar a etapa 2.2 com início, cartões das edições, índices e introduções, alternando números e sumários. Manter uma única grade e resolver as passagens no mesmo catálogo. Em seguida, guardar a retomada e os livros recentes.

Ainda faltam validação com TalkBack, teclado e janela dividida de tablet, ensaios de produção em aparelho físico e conferência visual dos demais formatos editoriais. Início, índices detalhados, comparação simultânea, links, compartilhamento, visualizadores e atualização dos textos continuam fora desta versão.
