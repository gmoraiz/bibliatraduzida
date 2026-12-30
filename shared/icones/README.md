# Ícones da Bíblia Traduzida

![Comparação do retrato, recortes e miniaturas](previa.png)

O rosto do Pe. Antônio Pereira de Figueiredo é o elemento principal. O fundo usa o amarelo de pergaminho `#E4CD83`. A amostra de papel acima do cabelo no retrato do site tem tom oliva `#C3C083`. O [estudo de cor](cores.png) mostra como um amarelo mais quente separa a batina do fundo e mantém a referência ao papel. O vermelho continua nos controles do [leitor](../tema.json).

Cabelo, orelhas e queixo ficam dentro do círculo seguro. As bordas podem cortar a batina. O fundo permanece amarelo nos dois temas do leitor. Quando a pessoa ativa ícones temáticos, o Android escolhe as cores da silhueta.

## Arquivos de uso direto

| Uso | Arquivo | Aplicação |
| --- | --- | --- |
| Retrato | [Matriz transparente](figueiredo.png) | PNG de 1.254 × 1.254 px. Conservar a proporção e a direção do olhar. |
| Miniatura | [Vetor de uma cor](miniatura.svg) | A linha do cabelo, a gola e o livro aberto distinguem o símbolo. Reservado à notificação e ao ícone temático do Android. |
| Google Play | [PNG de 512 px](google-play.png) | Enviar o quadrado inteiro, sem arredondar ou adicionar sombra. [Especificação do Google Play](https://developer.android.com/distribute/google-play/resources/icon-design-specifications). |
| iPhone e iPad | [AppIcon.appiconset](ios/AppIcon.appiconset/Contents.json) | Copiar a pasta para `Assets.xcassets` no projeto futuro. No [catálogo do Xcode](https://developer.apple.com/documentation/xcode/configuring-your-app-icon) usar *Single Size*. Padrão opaco, escuro com fundo transparente e tonalizado em cinza, todos com 1.024 px. O Xcode gera as reduções. |
| Android | [Manifesto](../../apps/android/app/src/main/AndroidManifest.xml) e [recursos](../../apps/android/app/src/main/res/) | Ícones normal e redondo nas cinco densidades de mdpi a xxxhdpi. O sistema usa o ícone do aplicativo na [abertura a partir do Android 12](https://developer.android.com/develop/ui/views/launch/splash-screen). |
| Notificação Android | [ic_notification.xml](../../apps/android/app/src/main/res/drawable/ic_notification.xml) | Vetor de 24 dp branco com vazados transparentes. Ao implementar notificações, usar `.setSmallIcon(R.drawable.ic_notification)`. Esta entrega não envia avisos nem pede permissão. |

A [camada adaptativa](../../apps/android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml) usa 108 dp, janela de 72 dp e círculo protegido de 66 dp. A imagem e o fundo são separados. Em lançadores compatíveis, a camada monocromática usa o mesmo vetor de notificação com margem própria. Apenas os PNGs legados têm contorno incorporado. Consulte o [guia de ícones adaptativos](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive).

## Origem e manutenção

A [ficha do Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Padre_Ant%C3%B3nio_Pereira_de_Figueiredo.png) identifica o retrato como obra anônima do século XVIII em domínio público e cita Cândido dos Santos (2005). O [retrato oval do site](../../public/pe.figueiredo.png), de 292 × 417 px, serviu como referência para a edição por IA. A imagem ampliada reconstitui detalhes da gravura e prolonga os ombros. Para consulta histórica, use o original. O [livro do Android anterior](historico/ic_bible.xml) está preservado aqui. O site e o PWA usam [public/icons](../../public/icons/). A aba do navegador usa o mesmo retrato de 192 px do PWA, com fundo amarelo. Os PNGs de 180, 192 e 512 px seguem o recorte do Google Play. A versão `maskable-512.png` tem margem adicional para as máscaras do sistema.

Para refazer os recursos a partir do PNG e do SVG, na raiz do monorepo com as dependências do npm instaladas, execute

```sh
node scripts/gerar-icones.mjs
node --test tests/icones.test.js tests/tema.test.js
```

O [gerador](../../scripts/gerar-icones.mjs) grava o PNG do Google Play, os três PNGs do catálogo iOS, os recursos do Android e os ícones da web em `public/icons/` e `icons/`. A prévia apresenta simulações estáticas. Confira a instalação pelo [cenário O05](../../docs/android/paridade.md) antes de atualizar as evidências.

## Conferência da instalação

As [capturas lado a lado](android.png) mostram recortes do emulador Pixel 8 com API 37, 1.080 × 2.400 px e 420 dpi. A gaveta e a tela de informações do aplicativo mostram o livro na versão 0.2.3 e o retrato na 0.3.0. Na abertura a frio em tema claro, o Android exibiu a camada do retrato diretamente sobre o papel do leitor. O [sistema decide se exibe o fundo do ícone conforme o contraste](https://developer.android.com/develop/ui/views/launch/splash-screen). Para a web, a referência é o [PNG de 192 px](../../public/icons/icon-192.png) do manifesto local.

A comparação cobre apenas o ícone. A captura histórica da web mostra o enquadramento anterior à adoção do retrato do Android. As demais máscaras, as cores temáticas e as aparências do iOS na prévia são simulações. Faltam a conferência em aparelhos físicos e a importação no Xcode.

Os [testes dos arquivos](../../tests/icones.test.js) medem o rosto nas cinco densidades e verificam os formatos do Google Play e do catálogo iOS. O maior raio medido até a altura do queixo foi de 30,41 dp, dentro dos 33 dp protegidos. No Android, o [teste com Robolectric](../../apps/android/app/src/test/java/com/bibliatraduzida/LauncherIconTest.kt) renderiza as duas camadas temáticas e verifica os vazados da miniatura. Para repeti-lo no PowerShell, em `apps/android`, execute

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.bibliatraduzida.LauncherIconTest
```

<details>
<summary>Instrução usada no gerador de imagens integrado</summary>

Use case: identity-preserve. Asset: the transparent foreground master for a historical Bible reader app icon.

Edit the supplied small oval portrait of Padre António Pereira de Figueiredo. Faithfully restore the EXACT original historical print as a larger, clean cutout. This is a conservation task. The same individual must be instantly identifiable. Carefully keep every facial proportion, thin hairline and dark hair shape, the height and width of the forehead, the original head tilt, the precise position and direction of the eyes and eyelids, dark eyebrows, nose and distinctive shadow down the right side of the face, closed lips, chin, ear, age, neutral expression and his black high-necked cassock. Preserve the three-quarter orientation and original asymmetry. Keep the same lighting. Retain the realistic 18th century engraved, gently stippled tonal texture and subtle hatching. Restore fine definition while respecting the source. Warm ivory highlights on the face, warm neutral charcoal-black ink in the shadows and robe. Deep readable contrast at small sizes. No green or yellow cast.

Remove ALL the oval paper and the background outside his silhouette, so the figure alone is fully opaque with real transparent surroundings. Keep the full crown of hair with just a small clear margin above. Keep both shoulders, extending the black fabric naturally where the original oval cut it off. The front of the black robe runs all the way off the straight bottom edge. Use a square canvas, head (from crown to chin) about 62 percent of image height, centered horizontally. No frame, no oval, no words or symbols, no halo, no white outline, no glow, no shadow outside the bust, no objects. No additions to his clothing. No beautification, no reimagining, no cartoon, no graphic mascot, no vector simplification, no photorealistic modernization, no change of expression.

</details>
