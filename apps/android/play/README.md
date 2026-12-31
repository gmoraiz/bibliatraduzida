# Bíblia Traduzida no Google Play

[Painel](https://play.google.com/console/u/0/developers/8785332289902229544/app/4973993375576372637/app-dashboard) · [Site](https://bibliatraduzida.com/) · [Política de privacidade](https://bibliatraduzida.com/privacidade/)

O identificador é `com.bibliatraduzida`. A primeira versão para a loja é a 1.0.0, código 10. Os códigos anteriores foram usados nas compilações de desenvolvimento. O app é gratuito, em português do Brasil, na categoria Livros e referências. Contato de suporte [gmoraizsilva@gmail.com](mailto:gmoraizsilva@gmail.com).

## Versão 1.0.2 · código 12

Inclui [estatísticas desativáveis](../../../docs/estatisticas.md) e mantém os novos caminhos dos PDFs. Veja as [notas da versão](pt-BR/changelogs/12.txt).

## Versão 1.0.1 · código 11

Os fac-símiles usam a rota `/pdfs/`. Antes de distribuir, confira a [publicação dos PDFs](../../../docs/hospedagem-pdfs.md) e as [notas da atualização](pt-BR/changelogs/11.txt).

## Página da loja

[Nome](pt-BR/title.txt) · [Descrição curta](pt-BR/short_description.txt) · [Descrição completa](pt-BR/full_description.txt) · [Notas da versão](pt-BR/changelogs/10.txt) · [Capturas e textos alternativos](pt-BR/capturas.md)

| Arte | Texto alternativo |
| --- | --- |
| [Ícone](pt-BR/images/icon.png) | Retrato do padre Antônio Pereira de Figueiredo sobre fundo de pergaminho. |
| [Gráfico de recursos](pt-BR/images/featureGraphic.png) | Retrato do padre Antônio Pereira de Figueiredo ao lado do título Bíblia Traduzida, sobre fundo de pergaminho. |

O ícone é uma cópia do [arquivo oficial do projeto](../../../shared/icones/google-play.png). Para gerar o gráfico de recursos com o retrato e a Literata, use Node 24 e execute `node apps/android/scripts/arte-play.mjs` na raiz após instalar as dependências do site. Mantenha o retrato como única marca. As telas de leitura são capturas do aplicativo.

## Pacote para envio

Na pasta `apps/android/`, use o [ambiente de compilação](../README.md#compilar-e-testar). Se o site estiver compilado, aponte `ANDROID_TEXT_PACKAGES` para o caminho absoluto de `dist/` para habilitar o teste de equivalência dos livros. O Gradle grava a data do commit atual como revisão inicial dos textos.

Somente para a distribuição de produção com [estatísticas desativáveis](../../../docs/estatisticas.md), instale o JSON do app `com.bibliatraduzida` em `app/src/release/google-services.json` fora do Git. Antes de distribuir, publique a política atualizada, confira a ficha de Segurança dos dados e as declarações de público no Play Console, incluindo a [coleta do SDK do Firebase](https://firebase.google.com/docs/android/play-data-disclosure) e as [políticas para famílias](https://support.google.com/googleplay/android-developer/answer/9893335?hl=pt-BR). Para testes internos, omita `-PestatisticasProducao=true`.

```powershell
.\gradlew.bat -PgooglePlay=true -PestatisticasProducao=true :app:bundleRelease :app:testDebugUnitTest :app:lintRelease
.\scripts\assinar-play.ps1
```

O parâmetro `-PgooglePlay=true` seleciona Android 7.0 (API 24), mínimo exigido pela Proteção Automática ativada no Console. A compilação comum do APK continua aceitando Android 6.0 (API 23).

O [script](../scripts/assinar-play.ps1) assina o pacote em `build/google-play/bibliatraduzida.aab`, verifica a assinatura e exporta o certificado público de upload. A pasta de build pode ser limpa pelo Gradle. O keystore `upload.p12` e a senha protegida pelo Windows em `upload.dpapi` ficam em `%LOCALAPPDATA%\BibliaTraduzida\Play`, fora do repositório. O parâmetro `-CriarChave` serve somente para a primeira configuração e recusa substituir arquivos existentes.

O arquivo DPAPI depende do perfil do Windows que o criou. Para migração, preserve a chave e uma cópia protegida e recuperável da senha em armazenamento privado. Em caso de perda, use a [redefinição da chave de upload](https://support.google.com/googleplay/android-developer/answer/9842756?hl=pt-BR). Para a [associação do domínio](../../../docs/android/passagens.md#associação-pública-do-domínio), use a impressão SHA-256 do certificado de assinatura de distribuição do Play.

## Configuração da primeira versão

O Console recebeu a versão 10 (1.0.0) na [faixa de produção](https://play.google.com/console/u/0/developers/8785332289902229544/app/4973993375576372637/tracks/production?tab=releases) como rascunho. A estimativa de download inicial é de 17 MB. A classificação brasileira é Livre. O público declarado no Console abrange os grupos de 9 anos em diante. A ficha tem sete capturas por formato, com a ordem indicada na [galeria](pt-BR/capturas.md).

O [arquivo de associação de links](https://bibliatraduzida.com/.well-known/assetlinks.json) usa o certificado de distribuição indicado pelo Play no JSON de Digital Asset Links. A variável de Actions `ANDROID_APP_CERT_SHA256` contém a impressão pública. O serviço do Google confirmou o vínculo com `com.bibliatraduzida`. Para testar a abertura das passagens em aparelho, use a versão instalada pelo Play e o [roteiro de verificação](../../../docs/android/passagens.md#associação-pública-do-domínio).

## Conferência da versão 1.0.0

O AAB de envio tem SHA-256 `6d4d6cfb2d3480957bdf595be558bb7a8579bb7b01503648b63ed66e4e88b048`. O catálogo de referência é o do commit `54ee0676`, revisão `1798508183`, com árvore de edições `4fc24441359f5f7b4b27ca336c73228cfbee36c2`. O [relatório local](../build/google-play/inspecao-aab.json) registra a inspeção de 5.629 JSONs, 5.336 capítulos, fontes, diagramas, metadados, calendário e alinhamento de 16 KB. O teste de alinhamento é estático.

Os 113 testes passaram. O lint terminou com 13 avisos e nenhum erro. A prévia da loja indica um aviso de símbolos nativos. As quatro variantes de `libandroidx.graphics.path.so` do AAB são idênticas às de `androidx.graphics:graphics-path:1.0.1`, que distribui os binários sem tabela de símbolos de depuração. O mapa ReTrace do código otimizado foi recebido pelo Play.

Em [I09 e N01](../../../docs/android/paridade.md), o menu de Gênesis 1 ganhou o link de privacidade depois dos controles de tema. O [relatório local](../build/google-play/paridade.html) mostra o [menu anterior](../build/google-play/menu-antes.png) e o [menu atualizado](../build/google-play/menu-depois.png) lado a lado. No Android, os testes exercitam o endereço no celular, o aviso sem rede no tablet escuro e o acesso com fonte a 200% em paisagem. A [página de privacidade](https://bibliatraduzida.com/privacidade/) é exclusiva da web para que o app e a loja apontem para o mesmo texto. A [conferência web local](../build/privacidade/conferencia.json) inclui os dois temas com texto normal e ampliado em quatro larguras. A leitura por TalkBack em aparelho físico ainda requer verificação.
