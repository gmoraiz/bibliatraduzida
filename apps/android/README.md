# Bíblia Traduzida para Android

Abra esta pasta como projeto no Android Studio dentro do checkout completo. O projeto usa o Gradle Wrapper, Kotlin integrado ao Android Gradle Plugin e Compose com Material 3. O [plano](../../docs/plano-android.md) separa o leitor atual das próximas etapas.

## Compilar e testar

O Gradle usa Node.js para gerar o calendário da liturgia com os módulos do site. A geração funciona sem instalar pacotes do npm. Use `node` no PATH ou passe `"-PnodeExecutable=C:\caminho\node.exe"` ao Gradle.

Use JDK 21, Android SDK Platform 37.0 e Build Tools 36.0.0. O Gradle localiza o SDK por `ANDROID_HOME` ou pelo `local.properties` do Android Studio. A primeira compilação e a primeira execução dos testes resolvem dependências na rede. O aplicativo instalado lê as quatro edições em modo avião.

No PowerShell, a partir de `apps/android/`, execute os blocos necessários.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebugAndroidTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

O terceiro comando requer um dispositivo Android ou emulador iniciado. Em Linux ou macOS, use `sh gradlew` no lugar de `.\gradlew.bat`. O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Os relatórios locais ficam em `app/build/reports/tests/testDebugUnitTest/`.

Os testes locais de interface usam Robolectric e geram imagens em `app/build/screenshots/`. Para refazer as capturas mesmo sem alterações, execute `.\gradlew.bat :app:testDebugUnitTest --rerun`. As dependências de teste não entram no aplicativo.

### Estatísticas opcionais de uso

Debug, benchmark e release local funcionam sem Firebase. Para o pacote de produção, baixe o `google-services.json` do aplicativo Android `com.bibliatraduzida` no Firebase e guarde-o em `app/src/release/`, fora do Git. Siga o [roteiro da loja](play/README.md#pacote-para-envio) ou, para um APK de produção ainda sem assinatura, execute `.\gradlew.bat -PestatisticasProducao=true :app:assembleRelease`. Passe o parâmetro somente ao empacotar a distribuição. Sem o arquivo, esse comando de produção falha e explica o que falta.

Na primeira abertura, só quem confirma ser adulto e aceita a participação ativa o Google Analytics. Fechar o aviso mantém a coleta desligada. Para mudar a escolha, abra **Menu → Estatísticas de uso**. Parar de participar desliga a coleta, descarta os dados locais do Analytics e reinicia o identificador da instância. A escolha fica fora do backup. A recusa preserva a leitura, o histórico local, o lembrete e as atualizações.

Os testes `ConsentimentoTest`, `ReaderUsageTest` e `ReaderRenderTest.statistics*` usam destinos simulados. As capturas em `app/build/screenshots/*estatisticas.png` mostram o aviso e o menu em diferentes larguras. Não instale o pacote de produção para esses testes.

### Liturgia diária

Toque no aviso **Liturgia de hoje** ao abrir o aplicativo ou na primeira opção do menu, **Liturgia diária**. Toque na data para escolher um dia no calendário e confirmar com **OK**. Use as setas ou deslize para a esquerda para avançar um dia e para a direita para voltar. Use **Outras celebrações** e o nome da missa quando houver alternativas. A liturgia usa Pe. Figueiredo (1950) e funciona em modo avião.

O aviso dura oito segundos por padrão. Uma borda discreta indica o tempo até ele sumir. Ele volta a cada nova entrada no leitor, mesmo se você já consultou a liturgia. Toque no X para dispensá-lo até amanhã. Ao consultar a liturgia, sua leitura continua salva até você abrir um capítulo. Veja o [funcionamento e a comparação com a web](../../docs/android/liturgia.md).

### Teste interno da etapa 6

Consulte o [registro do teste interno](../../docs/android/teste-interno.md) e a [galeria local](build/etapa6/conferencia.html). As capturas, os APKs e os relatórios em `build/` são temporários.

Para conferir a instalação, use um emulador descartável sem o app, no tema claro, com modo avião ativado e Wi-Fi desligado. O [script](scripts/testar_instalacao.py) usa Python 3 e ADB. Ele recusa um emulador que já tem o leitor, deixa o APK instalado e não apaga dados. Execute cada linha em um emulador vazio, trocando os identificadores e o caminho da versão anterior conforme necessário. Os dois APKs de debug precisam ter a mesma assinatura.

```powershell
$apk = "app/build/outputs/apk/debug/app-debug.apk"
python scripts/testar_instalacao.py emulator-5554 $apk --saida build/etapa6/limpa
python scripts/testar_instalacao.py emulator-5556 $apk --anterior build/etapa51/biblia-traduzida-0.5.1-debug.apk --saida build/etapa6/atualizacao
```

Com o APK de debug instalado, use o emulador de teste em modo avião para incluir a consulta sem rede. O percurso longo registra 100 trocas por ações de acessibilidade, cinco aberturas da nota (1) e 20 comparações de Salmos 118. Faça as capturas em outra execução para não misturar a gravação com a medição.

```powershell
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -e exercise true -e evidence true com.bibliatraduzida.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5554 shell am instrument -w -e class com.bibliatraduzida.ReaderExerciseTest#hundredTurnsAndFourEditions -e exercise true -e endurance true com.bibliatraduzida.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5554 logcat -d -s ReaderExercise:I
```

Para medir o tempo até o texto de Gênesis 1 e os quadros da rolagem de Salmos 118 com quatro edições, use o [Macrobenchmark](macrobenchmark/src/main/java/com/bibliatraduzida/macrobenchmark/ReadingBenchmark.kt). O alvo tem otimização de release, assinatura local de debug e pacote próprio `com.bibliatraduzida.benchmark`. O perfil por shell só é ativado nessa variante. Execute sem outras tarefas pesadas e com apenas o aparelho de teste conectado, desbloqueado e com API 29 ou posterior.

```powershell
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest
```

Em emulador, acrescente `"-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR"` apenas para exercitar o roteiro. Guarde o JSON e os rastreamentos em `macrobenchmark/build/outputs/connected_android_test_additional_output/`. As metas do plano exigem medições em hardware físico.

### Textos e atualizações na versão 0.5.2

[APK local de teste](build/etapa52/biblia-traduzida-0.5.2-debug.apk) · [Capturas web e Android](build/etapa52/conferencia.html)

Abra **Menu → Textos e atualizações → Verificar atualizações**. A verificação consulta o catálogo e informa quais livros mudaram e o tamanho da transferência. Para iniciar o download, escolha **Atualizar textos**. Você pode fechar o painel e continuar lendo. Depois da instalação, escolha **Reabrir passagem** para manter o ponto da leitura. **Remover atualizações** volta aos textos do APK após confirmação.

Compile dentro do repositório Git. O APK e o site identificam a publicação pelo horário do commit. A consulta online depende da publicação de `/textos.json` e dos pacotes no Pages. Veja os [testes e limites da etapa 5.2](../../docs/android/acervo.md#etapa-52-no-android-052).

### Fontes na versão 0.5.1

Abra **Menu → Fontes do capítulo**. Nas edições portuguesas, escolha **PDF de 1950** ou **PDF original**. Use as setas para trocar de página, a pinça ou o toque duplo para ampliar e o ícone de largura para ajustar. O documento fica no cache do app. O Android pode liberar esse espaço. Para o inglês e o latim, a opção do Wikisource depende do link de cada capítulo. Veja o [registro da etapa 5.1](../../docs/android/fontes.md), o [APK de teste](build/etapa51/biblia-traduzida-0.5.1-debug.apk) e a [galeria local](build/etapa51/comparacao.html).

### Comparar edições

Abra o menu no alto à direita e toque em **Comparar edições**. Também é possível chegar pelo nome da edição. Selecione uma ou mais traduções. O contador **+1**, **+2** ou **+3** na barra retrátil reabre a seleção. Para voltar à edição principal, toque em **Encerrar comparação**.

Toque no texto para destacar a mesma passagem em todas as edições. Use o número para compartilhar o texto daquela edição com o link do conjunto. Toque nas chamadas para abrir as notas. Em telas estreitas, **Sumários e fontes** fica no início do capítulo. Veja o [registro da etapa 4](../../docs/android/comparacao.md), o [APK de teste](build/etapa4/biblia-traduzida-0.4.0-debug.apk) e a [galeria local](build/etapa4/comparacao.html).

### Compartilhar passagens

Toque no número de um versículo. Use os botões de mais e menos para ajustar o fim do intervalo. Para citar palavras específicas, mantenha o dedo no texto, arraste as alças e escolha **Compartilhar**. No menu do cabeçalho, **Compartilhar capítulo** oferece PDF, texto, imagem ou link. Consulte o [registro da etapa 3.1](../../docs/android/compartilhamento.md) e a [galeria local](build/etapa31/comparacao.html).

### Conferir a etapa 3

Consulte [links, citações e notas](../../docs/android/passagens.md), o [APK de debug testado no Pixel](build/etapa3/biblia-traduzida-0.3.0-debug.apk), a [galeria local](build/etapa3/comparacao.html) e o [pacote de evidências](build/etapa3/evidencias-0.3.0.zip). Esses artefatos da sessão podem ser removidos pela limpeza de `build/`.

Para a abertura automática de links, consulte a [configuração do domínio e o teste sem indicar o pacote](../../docs/android/passagens.md#associação-pública-do-domínio). Os comandos abaixo com `-p` exercitam apenas o filtro do pacote, mesmo sem associação pública.

```powershell
adb shell am start -W -a android.intent.action.VIEW -d "https://bibliatraduzida.com/figueiredo/salmos/9/?v=22" -p com.bibliatraduzida
adb shell am start -W -a android.intent.action.VIEW -d "https://bibliatraduzida.com/figueiredo-original/romanos/6/?v=14" -p com.bibliatraduzida
adb shell pm get-app-links com.bibliatraduzida
```

Toque no número para abrir o compartilhamento. No segundo exemplo, toque em (f) e no [o] de “h[o]mem” para consultar o detalhe. A fotografia requer uma solicitação explícita. Voltar retorna primeiro à nota.

### Conferir a etapa 2.3

A [galeria local](build/etapa23/comparacao.html) e os relatórios em `build/` são artefatos da sessão. Guarde uma cópia do [pacote de evidências](build/etapa23/evidencias-0.2.3.zip) antes de limpar essa pasta. O [registro das medições](../../docs/android/refinamento.md) descreve o ambiente e as limitações.

Para repetir o ensaio de leitura com os dois APKs de debug instalados pelo Gradle, execute no emulador de teste

```powershell
adb shell am instrument -w -e class com.bibliatraduzida.ReaderExerciseTest -e exercise true -e evidence true com.bibliatraduzida.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s ReaderExercise:I
```

O argumento `exercise` habilita o percurso cronometrado, que fica fora da execução padrão. O argumento `evidence` guarda as capturas no cache privado do app de debug. A duração das ações inclui a sincronização do teste com o Compose.

## Leitura e índices

- A versão 0.5.2 começa em [Gênesis 1 de 1950](../../edicoes/figueiredo/genesis/1.json). A dica da primeira abertura mostra como escolher outro livro e comparar edições. Nas aberturas seguintes, a leitura volta à última passagem e às edições escolhidas. Para acessar os 73 livros, toque no nome do livro no início do capítulo ou abra a grade da barra e toque em **Outros livros**, após o último capítulo. O nome da edição à esquerda troca a tradução da mesma passagem.
- Use o menu do cabeçalho para mudar o tema, abrir os índices ou consultar as quatro edições. No índice da edição, escolha o testamento e o livro. No índice do livro estão a introdução, os sumários e os números disponíveis. O botão de livro nessa barra retorna à leitura. No leitor, o título do capítulo e a grade na barra abrem a seleção rápida com atalhos para o índice e a introdução. Arraste para a esquerda para avançar e para a direita para voltar. O rodapé mostra os destinos e permite retornar ao topo.
- `MainActivity` mantém celulares em retrato e deixa a orientação dos tablets a cargo do sistema a partir de 600 dp na menor dimensão. `Library` mantém o caminho de volta desta atividade e o estado de cada tela. Uma virada de página não acrescenta uma tela ao caminho.
- O Gradle percorre o [catálogo](../../edicoes/index.json), valida e sincroniza os JSONs referenciados e gera `navegacao.json` e um arquivo compacto de sumários por livro. O [acervo](../../docs/android/acervo.md) continua na raiz do repositório. Os testes percorrem todos os capítulos e introduções.
- `ReaderViewModel` lê os arquivos em `Dispatchers.IO` e expõe o estado por `StateFlow`. Mantém o capítulo nas edições escolhidas e até dois vizinhos da principal. O tema acompanha o sistema até a primeira escolha manual. `SharedPreferences` guarda o tema, a indicação de que a dica já apareceu e uma única `ReadingPosition`. As preferências ficam no aparelho.
- `ReadingScroll.kt` guarda os pixels da leitura e identifica o trecho em que começa a linha visível. Em outra largura, densidade ou escala de fonte, procura esse trecho no novo layout. A versão anterior continua legível. As posições dos índices e prévias não substituem a leitura.
- No leitor, use Page Up e Page Down para rolar, Home e End para ir aos extremos. Tab e Enter acessam os links das notas. Esc fecha a nota.
- `Navigation.kt` resolve passagens e âncoras. `PickerSheet` apresenta as quatro edições, a lista de livros por testamento e a grade. `PageTurn` controla o arrasto e só confirma a passagem ao concluir a virada.
- `Chapter.kt` interpreta chamadas, ênfases, seções, estrofes e números impressos. `ReaderScreen` usa `LazyColumn` e `TopAppBar` retrátil. `ReadingText` cria links e ações de acessibilidade. `NoteSheet` mantém a rolagem independente da leitura.
- As TTF estáticas da [Literata 3.103](https://github.com/googlefonts/literata/tree/0c2761b727a1b3a7cffd313c37f0f5163dfc7a63/fonts/ttf) ficam em `app/src/main/res/font/` com pesos 400, 600 e itálico 400. Ao trocá-las, execute [gerar_fontes.py](../../scripts/gerar_fontes.py) para refazer os recortes do site. Consulte a [licença OFL](app/src/main/assets/licenses/Literata-OFL.txt). O teste de cores lê [shared/tema.json](../../shared/tema.json).

Consulte o [refinamento da leitura](../../docs/android/refinamento.md), a [validação dos índices e da retomada](../../docs/android/indices.md), a [navegação no leitor](../../docs/android/navegacao.md) e o [roteiro de comparação](../../docs/android/paridade.md).
