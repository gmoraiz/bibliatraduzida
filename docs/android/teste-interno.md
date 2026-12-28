# Teste interno do Android

[Plano](../plano-android.md) · [Reprodução](../../apps/android/README.md#teste-interno-da-etapa-6) · [Cenários](paridade.md) · [Galeria local](../../apps/android/build/etapa6/conferencia.html) · [Evidências em ZIP](../../apps/android/build/etapa6/evidencias-0.5.2.zip)

## Rodada de 21/12/2026

Esta rodada da etapa 6 começou nos emuladores e incluiu um [ensaio de desempenho no Galaxy S26](#galaxy-s26-no-browserstack). A referência local é o checkout de `52a5ccf2` com a etapa 5.2 local e os ajustes descritos abaixo. A árvore Git de `edicoes/` é `4fc24441359f5f7b4b27ca336c73228cfbee36c2`. O APK de debug 0.5.2 tem código 9. O [APK](../../apps/android/build/etapa6/biblia-traduzida-0.5.2-debug.apk), os relatórios e a galeria ficam em diretórios de compilação locais. A limpeza desses diretórios remove as evidências.

## Instalação e retomada

O [ensaio de instalação](../../apps/android/scripts/testar_instalacao.py) verifica a edição, o livro, o capítulo e a dica na primeira abertura. Para a atualização, parte da versão anterior, muda o tema pelo menu, abre Salmos 118,100 em quatro edições e reabre o leitor sem o link. Assim, a marca de um link recebido não interfere na comparação. O script instala o novo APK com `adb install -r`, sem limpar os dados. Confere o estado salvo, a coordenada do número 100 na tela e a ação para voltar ao tema claro.

O celular virtual API 37 tinha 720 × 1.560 px, densidade de 280 dpi, fonte a 100%, modo avião e Wi-Fi desligado. A primeira inicialização do emulador sofreu travamentos de serviços do sistema, inclusive um aviso do Bem-estar digital sobre a leitura. Repetimos a instalação com o emulador estabilizado.

- **[Instalação limpa](../../apps/android/build/etapa6/limpa.txt).** A 0.5.2 abriu Gênesis 1 de 1950 com a dica. Dispensá-la revelou o texto.
- **[Atualização da 0.5.1 para a 0.5.2](../../apps/android/build/etapa6/atualizacao.txt).** Permaneceram a edição de 1950, as três comparações, o tema escuro e o versículo 100 do Salmo 118, item 101 com deslocamento de 21 px. A dica não reapareceu. A [comparação dos pixels](../../apps/android/build/etapa6/pixels.txt) encontrou a mesma área de leitura no tablet e no celular. Na repetição final, as duas capturas do celular foram idênticas.

### Falha de inicialização na variante otimizada

O primeiro APK otimizado falhou antes de mostrar a leitura. O [registro de falha](../../apps/android/build/etapa6/erro-antes.txt) indica `NoSuchMethodException` em `androidx.work.impl.WorkDatabase_Impl`. O [relatório do R8](../../apps/android/build/etapa6/r8-antes.txt) confirma que o construtor sem parâmetros tinha sido removido. O Room precisa dele para abrir o banco do WorkManager por reflexão. A [regra de preservação](../../apps/android/app/proguard-rules.pro) mantém esse construtor nas variantes de release e de medição.

Na [repetição com a regra](../../apps/android/build/etapa6/otimizado.log), o app abriu Gênesis 1. Pelo menu, verificamos as atualizações com o Wi-Fi desligado e o modo avião ativo. A [mensagem de falta de rede](../../apps/android/build/etapa6/celular/otimizado-sem-rede.png) confirmou a execução do trabalho. Fechar o painel voltou ao capítulo.

## Cobertura

Os códigos são os do [inventário](recursos.md). A amostra cobre os tipos de tela. Não representa todas as combinações de passagens, tamanhos e serviços do sistema.

- Os [77 testes locais](../../apps/android/app/build/reports/tests/testDebugUnitTest/index.html) passaram, sem exclusões. A [compilação final](../../apps/android/build/etapa6/verificado.log) usou os 292 pacotes recém-gerados pelo site em `ANDROID_TEXT_PACKAGES`. O [lint](../../apps/android/app/build/reports/lint-results-debug.html) terminou sem erros. Seis avisos tratam de versões de ferramentas ou dependências e dois apontam para a mesma consulta de espaço livre em `TextStore.kt`.
- No [tablet virtual API 37](../../apps/android/build/etapa6/tablet/instrumentacao.txt), em retrato a 600 × 1.024 dp, escala de fonte 1 e modo avião, passaram 71 cenários. Dos 72 listados pelo JUnit, um foi reservado para a rodada sem capturas. O tablet retomou Gênesis 6 de 1950 ao final. Em [Gênesis 6,13](../../apps/android/build/etapa6/tablet/6-atualizacoes-offline.png), a falha de rede permitiu tentar novamente. Fechar o painel não deslocou o versículo.
- No celular, após ajustar o contador, passaram os [17 testes de regressão](../../apps/android/build/etapa6/celular/regressao.txt) de leitura, comparação, acessibilidade e atualizações e os [cinco testes repetidos a 200%](../../apps/android/build/etapa6/celular/final.txt). Os totais incluem repetições de cenários do tablet.
- Com o [APK final no tablet](../../apps/android/build/etapa6/tablet/versao-final.png), Gênesis 6 permaneceu no início do capítulo ao passar para [paisagem](../../apps/android/build/etapa6/tablet/genesis6-paisagem.png) e voltar ao [retrato](../../apps/android/build/etapa6/tablet/genesis6-retrato.png). A coluna ficou centralizada em paisagem. As preferências de leitura e a rotação automática permaneceram intactas.
- O [APK Analyzer](https://developer.android.com/studio/debug/apk-analyzer) identificou 30.031.742 bytes no [debug](../../apps/android/build/etapa6/debug.txt) e 17.795.384 bytes na [variante otimizada](../../apps/android/build/etapa6/benchmark.txt). As estimativas de download foram 28.030.194 e 16.797.157 bytes, respectivamente. O Android indicou [21,10 MB usados](../../apps/android/build/etapa6/celular/icone-claro.png) pela variante otimizada. O `apksigner` confirmou as assinaturas v1 e v2 de teste nos dois arquivos. Nenhuma chave de produção foi usada.

| Fluxos | Verificações |
| --- | --- |
| I01–I06 | Primeira abertura, dica, cartões das edições, índices, alternância de testamento, introdução e retomada. |
| N01–N07 | Barra retrátil, seletores, gesto de virada e cancelamento, passagem entre livros, rodapé e contador da comparação. |
| L01–L05 | Temas, grafia e numeração, links, seleção, citação e prévias de imagens e PDF. O teste de link indica o pacote e não comprova a associação pública do domínio. |
| R01–R04 | Nota (1) de Gênesis 1, rolagem própria, fechar, reabrir e voltar. Teclado, ações distintas em 1 Samuel 13,1 da original e retorno de uma correção à nota. |
| C01–C04 | Seleções parciais e completas, mudança de principal, lacuna de Deuteronômio 21,20, Salmos 9,22 e redimensionamento em Salmos 118. |
| M01–M04 | PDFs de teste no cache, zoom, páginas, introdução, correção, diagramas de Lucas 3, opções do Wikisource e capítulo ausente simulado. Os PDFs permanecem fora do APK de leitura. |
| O01–O04 | Leitura offline, painel de atualização, armazenamento, retomada de transferências, pacotes inválidos e remoção. Os testes locais usam revisões de teste. O painel sem rede exercita o WorkManager. |
| O05 | Máscaras e margens em teste local. Retrato sem corte na [gaveta](../../apps/android/build/etapa6/celular/gaveta.png) e nas informações do app em tema [claro](../../apps/android/build/etapa6/celular/icone-claro.png) e [escuro](../../apps/android/build/etapa6/celular/icone-escuro.png). Os dois ícones da gaveta correspondem aos pacotes de debug e de medição. |

## Comparação visual e acessibilidade

Na web, as capturas usam o Astro do checkout em 390 × 844, 800 × 1.024 e 1.280 × 800 px, com Literata local. Os [28 testes web](../../apps/android/build/etapa6/web/testes.log) passaram. No Android, as capturas nas mesmas dimensões em dp usam Robolectric. Dos 54 PNGs de testes locais anteriores à rodada, 52 ficaram idênticos byte a byte. As duas diferenças aparecem nas telas de comparação ampliadas com o contador. Nos emuladores, as imagens incluem as barras do sistema.

Os [20 cenários no Chrome](../../apps/android/build/etapa6/web/dados.json) usaram perfis temporários e os arquivos locais da Literata e do PDF.js. Falhas no ambiente isolado exigiram retomar a [montagem do PWA](../../apps/android/build/etapa6/web/README.md) sobre os arquivos já gerados. A [conferência dos pacotes](../../apps/android/build/etapa6/web/pacotes.json) reproduziu os 5.629 JSONs das fontes. Depois de baixar os 292 livros, o navegador abriu [Gênesis 6 nas quatro edições](../../apps/android/build/etapa6/web/390-offline-genesis6.png) sem rede nem visita prévia ao capítulo.

- **Adaptação intencional.** O site tem uma página inicial e oferece baixar os livros. O Android abre a leitura, já contém as edições e oferece verificar revisões. A barra do leitor concentra as ações para liberar a base da tela.
- **Adaptação intencional.** Em 800 dp o Android empilha quatro traduções e mostra duas em colunas. A web mantém quatro colunas em 800 px. Em 1.280 as quatro ficam lado a lado. A folha de nota do Android fica embaixo para manter o acesso ao botão de fechar.
- **Correção no Android.** Na comparação, os dois botões “Ver PDF” e os dois “Ver no Wikisource” tinham nomes repetidos. A [descrição acessível](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ComparisonPage.kt) agora identifica o impresso ou a tradução. O teste verifica os quatro nomes e as ações. A escolha de um PDF no painel de fontes também passou a dispensar a presença da tradução correspondente no índice.
- **Correção no Android.** No celular com fonte a 200%, o contador das edições adicionais mostrava [apenas o sinal de mais](../../apps/android/build/etapa6/celular/rotacao-200.png). O botão passou a acompanhar a largura do texto com alvo mínimo de 48 dp. Na [repetição](../../apps/android/build/etapa6/celular/contador-200.png), o contador mostrou +3 em uma linha. O celular permaneceu em retrato sob solicitação de paisagem. A barra usa “Ed. de 1950” nessa escala e mantém o nome completo na descrição acessível. O teste de inversão da rolagem agora contempla essa apresentação compacta.
- **TalkBack no celular virtual.** Com o [serviço ativo](../../apps/android/build/etapa6/celular/talkback.txt), o contorno verde marcou [Gênesis 1,1](../../apps/android/build/etapa6/celular/talkback-ativo.png) e, com a nota aberta, [o botão de fechar](../../apps/android/build/etapa6/celular/talkback-teclado.png). O envio de [Enter por ADB](../../apps/android/build/etapa6/celular/talkback-apos-enter.png) com esse contorno manteve a nota aberta. O comando Voltar fechou a nota e [devolveu o foco ao versículo](../../apps/android/build/etapa6/celular/talkback-voltar.png). É preciso repetir a ativação com teclado físico e conferir a fala em português. O foco visual da acessibilidade pode diferir do foco do teclado.
- **Problema observado na web.** Em [Gênesis 1 a 1.280 px](../../apps/android/build/etapa6/web/1280-escuro-nota.png), o menu flutuante cobre parte da nota (1). A sobreposição também aparece sobre a [quarta coluna](../../apps/android/build/etapa6/web/1280-comparacao.png) e a parte inferior do [visualizador de PDF](../../apps/android/build/etapa6/web/1280-pdf1950.png). A rodada não alterou o site.

## Como interpretar os tempos

O [Macrobenchmark](../../apps/android/macrobenchmark/src/main/java/com/bibliatraduzida/macrobenchmark/ReadingBenchmark.kt) usa uma variante otimizada, com pacote próprio e assinatura de teste. A medição a frio separa o primeiro quadro do quadro em que o leitor informa a composição do capítulo com [ReportDrawn](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-metrics). O segundo percurso mede os quadros de três rolagens no Salmo 118 em quatro edições. Ambos usam `CompilationMode.None()`.

### Versão otimizada no celular virtual

Os [dois testes de medição](../../apps/android/build/etapa6/macro.txt) completaram o percurso. O [JSON do Macrobenchmark](../../apps/android/build/etapa6/medicoes/com.bibliatraduzida.macrobenchmark-benchmarkData.json) contém as amostras. Para permitir a execução neste ambiente, foi suprimida a restrição `EMULATOR`.

| Abertura a frio de Gênesis 1 | Amostras | Mínimo | Mediana | Máximo |
| --- | ---: | ---: | ---: | ---: |
| Primeiro quadro | 5 | 2.069 ms | 2.346 ms | 4.156 ms |
| Leitor com o capítulo | 5 | 3.929 ms | 4.061 ms | 6.532 ms |

Na rolagem do Salmo 118 em quatro edições, os 263 quadros medidos ultrapassaram o prazo de exibição. O atraso mediano foi de 80,4 ms e o P95 de 243,0 ms. O tempo de CPU por quadro foi de 70,0 ms na mediana e 165,2 ms no P95. A leitura nesse ambiente ficou abaixo das metas de fluidez. É preciso repetir a medição em hardware real antes de atribuir os atrasos ao leitor ou ao emulador.

### Percurso sem capturas no tablet virtual

O [percurso instrumentado](../../apps/android/app/src/androidTest/java/com/bibliatraduzida/ReaderExerciseTest.kt) usa debug e mede o tempo da ação até a confirmação pela árvore do Compose. A animação e a sincronização do teste entram na duração. O PSS é coletado fora do intervalo. As medições de comparação começam ao marcar todas as edições, com o seletor já aberto. Elas incluem a recomposição do seletor.

O [ensaio longo](../../apps/android/build/etapa6/endurance.log) passou. De Gênesis 1 até Êxodo 1 e de volta, o teste confirmou o número do capítulo após cada ação. Depois abriu a primeira nota de Gênesis cinco vezes e alternou a leitura individual e as quatro edições do Salmo 118. O teste conferiu a presença dos quatro capítulos carregados em cada volta.

| Ação em debug | Amostras | Mediana | P95 |
| --- | ---: | ---: | ---: |
| Trocar de capítulo pela ação acessível | 100 | 636 ms | 2.019 ms |
| Abrir a nota (1) | 5 | 735 ms | 1.277 ms |
| Selecionar as quatro edições | 20 | 1.115 ms | 1.441 ms |

Os [registros](../../apps/android/build/etapa6/endurance.txt) e o [resumo](../../apps/android/build/etapa6/metricas.txt) usam a posição de ordem arredondada para cima no P95. Com cinco amostras, o P95 da nota é o máximo observado. A mediana do PSS nas dez primeiras trocas foi 116,5 MiB e nas dez últimas foi 121,7 MiB. O pico foi 125,7 MiB. A série oscilou durante o percurso. Esses dados não bastam para excluir vazamentos nem para avaliar a meta de 200 ms sem animação.

## Galaxy S26 no BrowserStack

Em 21/12/2026 o App Live identificou um aparelho físico Samsung Galaxy S26 (SM-S942B), Android 16, em retrato. O [relatório do BrowserStack](https://app-performance-testing.browserstack.com/report/a5c8cad7-0179-437d-9a03-e8fa237d1bcb?region=default) identifica Bíblia Traduzida 0.5.2, pacote `com.bibliatraduzida`, APK de 30,03 MB. O pacote e o tamanho correspondem à variante de debug local. O arquivo enviado não teve seu hash verificado. A escala de fonte do aparelho não foi aferida.

O painel registrou 4 min 58 s de perfil, com pausas entre os comandos remotos. A série de memória cobre 283 s e o vídeo tem 4 min 07 s. O primeiro quadro já mostra a dica de Gênesis 1 de 1950. O relatório aprovou as sete verificações automáticas e deixou em branco a inicialização e o carregamento de página. Os dois registros de `MainActivity` foram de 302 e 611 ms. Eles não medem o tempo de abertura a frio até o texto.

| Métrica do relatório | Resultado da sessão |
| --- | ---: |
| Quadros lentos | 8,02% |
| Quadros congelados | 0% |
| Casos de aplicativo sem resposta (ANR) | 0 |
| CPU média e máxima | 0,82% e 6,04% |
| Memória PSS média e máxima | 164,34 MB e 212,31 MB |
| Memória PSS no percentil 90 | 197,0 MB |
| Consumo de bateria estimado | 0,125% |

A memória gráfica chegou a 116,7 MB e teve a maior participação no pico, 55% segundo o relatório. O painel indicou 207 MB de memória do app com o seletor aberto e cerca de 145 MB na leitura seguinte. As pausas entre ações influenciam as médias. Os dados de quadros lentos abrangem o percurso inteiro e não isolam o efeito de adicionar traduções.

### O que apareceu no aparelho

- **Gênesis 1.** Após dispensar a dica, abrimos a nota (1), rolamos até “naturalistas.” e fechamos a nota. O texto voltou à mesma posição. Veja a [nota aberta](../../apps/android/build/etapa6/galaxy-s26/quadro-20.png) e o [final da nota](../../apps/android/build/etapa6/galaxy-s26/quadro-04.png).
- **Salmo 118.** Pelo seletor de livros, abrimos a grade de Salmos e o capítulo 118. Rolamos em ambos os sentidos na edição de 1950, marcamos [todas as edições](../../apps/android/build/etapa6/galaxy-s26/quadro-14.png) e voltamos à leitura. O contador +3 apareceu inteiro. As traduções ficaram empilhadas e a [barra reapareceu](../../apps/android/build/etapa6/galaxy-s26/quadro-19.png) ao inverter a rolagem. A tentativa de virada lateral ficou em Salmos 118. O toque durou 8,06 s no aparelho, o que impede avaliar a virada com um gesto normal.

### Tempos de resposta no Android

Do arquivo local `diagnostic_logs.zip`, cruzamos a liberação do toque (`ViewPostIme pointer 1` em `logcat_main.txt`) com o primeiro `reportDrawFinished seqId=0` da janela aberta pelo gesto em `logcat_events.txt`. O evento `am_cpu` da linha 345 identifica o processo. A ordem dos gestos foi conferida com o vídeo. A [tabela de evidências](../../apps/android/build/etapa6/galaxy-s26/medicoes.json) contém as linhas e os horários dos eventos.

| Janela | Toque solto | Primeiro desenho informado | Intervalo |
| --- | --- | --- | ---: |
| Nota (1) | 15:59:13.063 | 15:59:13.146 | 83 ms |
| Escolher livro | 15:59:34.506 | 15:59:34.620 | 114 ms |
| Menu | 16:01:51.416 | 16:01:51.507 | 91 ms |
| Comparar edições | 16:02:06.443 | 16:02:06.564 | 121 ms |

Há uma amostra por janela. Os intervalos terminam antes de podermos confirmar o fim das animações. Os 121 ms se referem à abertura do seletor. A seleção das quatro edições ocorreu depois. A coleta não permite calcular o P95 das trocas de capítulo ou das comparações.

O processo do leitor registrou 224 coletas explícitas de memória. A maior pausa individual foi de 4,566 ms. Não há evidência suficiente para atribuir os quadros lentos a essas pausas. A única falha de execução em `logcat_crash.txt` pertence ao utilitário `aapt`, em outro processo. O relatório de rede não traz requisições individuais e o trecho de `batteryStats.txt` do app não discrimina tráfego. A autoria dos totais de rede exibidos no painel permanece indeterminada.

## Verificações físicas restantes

Repetir a instalação e atualização em um celular de entrada e um intermediário, além da rotação e janela dividida em tablet. Conferir a virada lateral com gesto direto, locução em português, exploração por toque e retorno de foco com TalkBack, inclusive nas fontes e nas ações de atualização. Conferir os ícones temáticos no launcher. Medir a versão otimizada e o PWA já baixado no mesmo hardware, sem concorrência com o build. Repetir a abertura a frio e aferir os tempos sem animação para comparar com as [metas](../plano-android.md#desempenho). A associação pública dos links e o download a partir do catálogo publicado exigem verificações próprias.
