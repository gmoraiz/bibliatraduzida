# Bíblia Traduzida para Android

Abra esta pasta como projeto no Android Studio dentro do checkout completo. O projeto usa o Gradle Wrapper, Kotlin integrado ao Android Gradle Plugin e Compose com Material 3. O [plano](../../docs/plano-android.md) separa o leitor atual das próximas etapas.

## Compilar e testar

Use JDK 21, Android SDK Platform 37.0 e Build Tools 36.0.0. O Gradle localiza o SDK por `ANDROID_HOME` ou pelo `local.properties` do Android Studio. A primeira compilação e a primeira execução dos testes resolvem dependências na rede. O aplicativo instalado lê as quatro edições em modo avião.

No PowerShell, a partir de `apps/android/`, execute os blocos necessários.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebugAndroidTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

O terceiro comando requer um dispositivo Android ou emulador iniciado. Em Linux ou macOS, use `sh gradlew` no lugar de `.\gradlew.bat`. O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Os relatórios locais ficam em `app/build/reports/tests/testDebugUnitTest/`.

Os testes locais de interface usam Robolectric e geram imagens em `app/build/screenshots/`. Para refazer as capturas mesmo sem alterações, execute `.\gradlew.bat :app:testDebugUnitTest --rerun`. As dependências de teste não entram no aplicativo.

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

- A versão 0.5.1 começa em [Gênesis 1 de 1950](../../edicoes/figueiredo/genesis/1.json). A dica da primeira abertura mostra como escolher outro livro e comparar edições. Nas aberturas seguintes, a leitura volta à última passagem e às edições escolhidas. Para acessar os 73 livros, toque no nome do livro no início do capítulo ou abra a grade da barra e toque em **Livros**. O nome da edição à esquerda troca a tradução da mesma passagem.
- Use o menu do cabeçalho para mudar o tema, abrir os índices ou consultar as quatro edições. No índice da edição, escolha o testamento e o livro. No índice do livro estão a introdução, os sumários e os números disponíveis. O botão de livro nessa barra retorna à leitura. No leitor, o título do capítulo e a grade na barra abrem a seleção rápida com atalhos para o índice e a introdução. Arraste para a esquerda para avançar e para a direita para voltar. O rodapé mostra os destinos e permite retornar ao topo.
- `MainActivity` mantém celulares em retrato e deixa a orientação dos tablets a cargo do sistema a partir de 600 dp na menor dimensão. `Library` mantém o caminho de volta desta atividade e o estado de cada tela. Uma virada de página não acrescenta uma tela ao caminho.
- O Gradle percorre o [catálogo](../../edicoes/index.json), valida e sincroniza os JSONs referenciados e gera `navegacao.json` e um arquivo compacto de sumários por livro. O [acervo](../../docs/android/acervo.md) continua na raiz do repositório. Os testes percorrem todos os capítulos e introduções.
- `ReaderViewModel` lê os arquivos em `Dispatchers.IO` e expõe o estado por `StateFlow`. Mantém o capítulo nas edições escolhidas e até dois vizinhos da principal. O tema acompanha o sistema até a primeira escolha manual. `SharedPreferences` guarda o tema, a indicação de que a dica já apareceu e uma única `ReadingPosition`. As preferências ficam no aparelho.
- `ReadingScroll.kt` guarda os pixels da leitura e identifica o trecho em que começa a linha visível. Em outra largura, densidade ou escala de fonte, procura esse trecho no novo layout. A versão anterior continua legível. As posições dos índices e prévias não substituem a leitura.
- No leitor, use Page Up e Page Down para rolar, Home e End para ir aos extremos. Tab e Enter acessam os links das notas. Esc fecha a nota.
- `Navigation.kt` resolve passagens e âncoras. `PickerSheet` apresenta as quatro edições, a lista de livros por testamento e a grade. `PageTurn` controla o arrasto e só confirma a passagem ao concluir a virada.
- `Chapter.kt` interpreta chamadas, ênfases, seções, estrofes e números impressos. `ReaderScreen` usa `LazyColumn` e `TopAppBar` retrátil. `ReadingText` cria links e ações de acessibilidade. `NoteSheet` mantém a rolagem independente da leitura.
- As TTF estáticas da [Literata 3.103](https://github.com/googlefonts/literata/tree/0c2761b727a1b3a7cffd313c37f0f5163dfc7a63/fonts/ttf) ficam em `app/src/main/res/font/` com pesos 400, 600 e itálico 400. Consulte a [licença OFL](app/src/main/assets/licenses/Literata-OFL.txt). O teste de cores lê [shared/tema.json](../../shared/tema.json).

Consulte o [refinamento da leitura](../../docs/android/refinamento.md), a [validação dos índices e da retomada](../../docs/android/indices.md), a [navegação no leitor](../../docs/android/navegacao.md) e o [roteiro de comparação](../../docs/android/paridade.md).
