# Links, citações e notas no Android 0.3.0

> Este registro descreve a versão 0.3.0. A partir da [0.3.1](compartilhamento.md), o toque no número abre a prévia, o texto mantém as quebras de linha e os números impressos e o menu permite compartilhar o capítulo.

[Plano](../plano-android.md) · [Inventário](recursos.md) · [Roteiro](paridade.md) · [Galeria local](../../apps/android/build/etapa3/comparacao.html) · [Vídeo](../../apps/android/build/etapa3/interacoes.mp4)

A etapa 3 usa os JSONs de `edicoes/` como fonte pronta. O objetivo foi tornar cada passagem e cada nota acessível no aplicativo. Não houve transcrição, revisão de grafia nem cotejo com PDFs. Os testes de estrutura existentes continuam percorrendo os capítulos e os índices.

## L02–L05 · Versículos e caminhos públicos

Toque no número vermelho para abrir o [painel de compartilhamento](compartilhamento.md). Na versão 0.3.1, esse toque deixa a página sem marca. O destaque de localização ao abrir um link usa `verse-marked` do [tema](../../shared/tema.json) e ocupa o corpo do versículo e sua numeração, sem mover o texto. Toque no texto para dispensá-lo. O cabeçalho da seção e a anotação marginal ficam fora da faixa. É possível selecionar texto por toque longo como antes. A epígrafe de número zero não recebe botão. A prévia da virada também não recebe ações.

A [citação e a rota](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ReadingLink.kt) reproduzem as regras de [compartilhamento da web](../../src/scripts/client.js) para a edição individual. A citação usa o título da edição para o livro, o capítulo, a seção quando presente e o número impresso. O texto conserva as chamadas explícitas e converte quebras de linha em espaços. As chamadas numéricas que o leitor gera para as notas legadas ficam fora da citação. A folha do sistema recebe texto simples com o endereço público em parágrafo separado. O título da prévia identifica a edição. A seleção de um destinatário cabe ao leitor.

| Exemplo | Comportamento |
| --- | --- |
| [Salmos 9, posição 22](https://bibliatraduzida.com/figueiredo/salmos/9/?v=22) | A seção “Salmo 10” começa no 1 impresso. A citação usa “Livro dos Salmos 9 (Salmo 10), 1”. |
| [Gênesis 13, posição 5](https://bibliatraduzida.com/figueiredo-original/genesis/13/?v=5) | A edição original imprime o número 4 pela segunda vez. A passagem que começa por “Lot” recebe o destaque. |
| [Deuteronômio 21](https://bibliatraduzida.com/figueiredo-original/deuteronomio/21/?v=21) | A sequência passa de 19 para 21. O link com 20 leva ao início do capítulo sem marcar um vizinho. |
| Eclesiástico 29 da original | A posição 16 conserva o grupo impresso “16 17 18”. |
| Salmos 118 e 147 da original e Cântico 1 da Vulgata | Permanecem a epígrafe sem número, as estrofes com chamada e as vozes entre sinais angulares. |

O leitor só usa identificadores do catálogo instalado. O endereço raiz retoma a leitura. Os caminhos de edição e livro abrem os respectivos índices. Livro desconhecido em edição válida leva ao índice da edição. Capítulo desconhecido em livro válido leva ao índice do livro. O filtro do [manifesto](../../apps/android/app/src/main/AndroidManifest.xml) não captura `/edicoes/`. Aceitamos os parâmetros `?v=` da web e as âncoras `#v-` e `#v` de referências internas. Um número lógico repetido em dados futuros resolverá a primeira ocorrência, pois a URL pública traz apenas o número. No leitor, a ocorrência integra a identidade da linha.

A entrada por link fecha os painéis da visita anterior e posiciona a lista sem disparar o compartilhamento. Um novo link pode substituir o destino dentro do mesmo capítulo. A virada limpa o destaque. O [modelo do leitor](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ReaderViewModel.kt) separa a âncora inicial, o destaque corrente e a posição salva. O estado de instância do Android guarda o destino visível e a marcação para recriar a tarefa. A preferência permanente continua com uma só posição. A comparação simultânea fica para a etapa 4. Se a URL contiver `compare=all`, a versão atual abre a passagem na edição principal.

### Associação pública do domínio

O aplicativo declara `autoVerify` nas rotas HTTP e HTTPS de `bibliatraduzida.com`. Após o build do Astro, o [workflow do Pages](../../.github/workflows/deploy.yml) executa o [gerador de Digital Asset Links](../../scripts/assetlinks.mjs). Ele escreve `dist/.well-known/assetlinks.json` para o pacote `com.bibliatraduzida`. Sem a variável de assinatura, o fluxo emite um aviso e o site continua publicável. Uma impressão malformada interrompe o envio. Nenhum certificado de teste é incluído por padrão.

Para ativar a [associação do domínio](https://developer.android.com/training/app-links/configure-assetlinks) em produção, configurar no repositório que publica o site a variável de Actions `ANDROID_APP_CERT_SHA256` com a impressão pública SHA-256 do certificado de assinatura do app distribuído. No Google Play, usar **Certificado da chave de assinatura do app** no Play Console. A chave de upload e o hash do arquivo APK não servem para essa verificação. A variável aceita 32 bytes em hexadecimal, com ou sem dois-pontos. Em caso de rotação, separar os certificados autorizados por vírgula ou quebra de linha.

Após publicar, conferir que [assetlinks.json](https://bibliatraduzida.com/.well-known/assetlinks.json) responde diretamente com HTTPS, HTTP 200 e `Content-Type: application/json`. Em um aparelho sem preferência manual, instalar a versão distribuída e executar o roteiro de [verificação do Android](https://developer.android.com/training/app-links/verify-applinks).

```powershell
adb shell pm verify-app-links --re-verify com.bibliatraduzida
# Aguardar a consulta do Android e conferir se o domínio aparece como verified.
adb shell pm get-app-links --user cur com.bibliatraduzida
adb shell am start -W -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d "https://bibliatraduzida.com/figueiredo/salmos/9/?v=22"
```

No ensaio local, o site ainda respondia HTTP 404. No Pixel API 37, habilitamos a escolha manual de `bibliatraduzida.com` para o app de teste. O Android mostrou `USER_SELECTION` e continuou com o código de domínio 1024. Sem indicar pacote, abriu [Salmos 9 a frio](../../apps/android/build/applinks/frio.png) e [Romanos 6 com o leitor aberto](../../apps/android/build/applinks/quente.png). A confirmação automática para novas instalações depende da publicação e do estado `verified`.

Também testamos dois toques em [links HTTPS comuns em outro aplicativo](../../apps/android/build/applinks/externo.png). O primeiro abriu [Salmos 9, posição 22](../../apps/android/build/applinks/toque-salmo.png) com o processo fechado. Voltar retornou ao aplicativo de origem. O segundo abriu [Gênesis 2,4](../../apps/android/build/applinks/toque-genesis.png). Removemos o app auxiliar e mantivemos a escolha local no Pixel. O Chrome estava na tela de primeiro uso e não foi configurado.

Para repetir o ensaio com o APK de debug, use `adb shell pm set-app-links-user-selection --user cur --package com.bibliatraduzida true bibliatraduzida.com`. Substitua `true` por `false` para desfazer a escolha local antes de testar a verificação pública.

## R01–R04 · Notas e evidências

O [interpretador](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/Chapter.kt) associa cada trecho à chave da nota e ao índice da correção no JSON. Ele consome os colchetes por ocorrência, incluindo o texto à margem. A [folha](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/NoteSheet.kt) apresenta um detalhe por vez. Se ele foi aberto dentro de uma nota, a seta, Voltar ou Esc devolvem a rolagem anterior. Ao abrir direto do texto, o retorno leva à passagem. O controle de fechar encerra o painel todo.

| Amostra da original | Verificação de interface |
| --- | --- |
| Jeremias 52 e 1 Samuel 13,1 | Chamada no título, duas notas distintas na mesma frase e data marginal. |
| Romanos 6 | O primeiro trecho do sumário abre no leitor e no índice. Os três trechos de 6,1 levam a explicações identificadas individualmente, embora usem a mesma fotografia. O [o] de “h[o]mem” na nota (f) de 6,14 abre dentro do painel. |
| 1 Crônicas 27,24 | O [7] da margem abre o detalhe direto. O mesmo trecho também pode ser consultado dentro da nota [margem]. |
| Daniel 13,17 | Duas lacunas da nota (f) têm o mesmo texto visível. As ações acessíveis anunciam a ocorrência e cada trecho mostra sua própria explicação. |

O texto, a localização, a descrição da imagem e a fonte acompanham o APK. **Ver fotografia** solicita apenas o recorte correspondente, fora da tarefa de interface. O [carregador](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/CorrectionPhoto.kt) aceita PNGs de capítulos em HTTPS no domínio do projeto, sem redirecionamento. Limita a resposta a 2 MiB e cada eixo a 4.096 pixels, com decodificação reduzida até 2.048 pixels. Sem rede, o texto continua disponível e é possível tentar de novo. Os controles com seta externa abrem a fonte, a imagem integral ou o PDF na página indicada. Não há visualizador nativo de PDF nesta etapa.

## Evidências e limites

O [registro web](../../apps/android/build/etapa3/web/README.md) descreve as capturas do site publicado com rede. Nos 14 capítulos amostrados, os dados da página coincidiram com os JSONs locais e os 679 itens de leitura com a saída da função de renderização do Astro. A comparação foi funcional. O site apresenta a foto ao abrir a evidência e pode exibir quatro edições. O Android solicita a foto por toque para preservar o uso offline e o tamanho do pacote. A folha nativa também mantém o capítulo legível acima do detalhe. O sistema controla a aparência e o idioma do seletor de compartilhamento.

A [galeria](../../apps/android/build/etapa3/comparacao.html) compara a 0.2.3, a 0.3.0 e a web onde há telas equivalentes. O conjunto reúne ensaios durante o desenvolvimento. Na 0.2.3, posicionamos o leitor nas passagens sem usar links externos. Na 0.3.0, usamos também endereços e intenções. Nas telas que deviam permanecer iguais, os [11 pares de capturas](../../apps/android/build/etapa3/pixels.txt) coincidiram na área de 1.080 pixels de largura entre as linhas 141 e 2.299, descontadas as barras do sistema. Outro par coincidiu na retomada de Salmos 9, posição 22, depois de colocar a tarefa em segundo plano, encerrar o processo e voltar pelos Recentes.

Testes de tablet usam tamanho e densidade simulados no Pixel API 37. A escala de fonte de 200% é a do Android. A simulação de zoom na web também aumenta outros elementos. Os testes de semântica e teclado cobrem as ações de acessibilidade, com locução e exploração por toque em aparelho físico ainda pendentes. A galeria, os relatórios e o [pacote portátil](../../apps/android/build/etapa3/evidencias-0.3.0.zip) são artefatos locais sujeitos à limpeza das pastas de compilação.

## Resultados da compilação de teste

O [APK 0.3.0 de debug](../../apps/android/build/etapa3/biblia-traduzida-0.3.0-debug.apk) tem código 5 e 29.239.526 bytes, contra 28.712.863 na 0.2.3. A atualização sobre a versão anterior em modo avião conservou a leitura em Gênesis 2 de 1950. Como outra compilação de ícones atualizou a pasta padrão durante os ensaios, a cópia acima preserva o pacote instalado no Pixel. O SHA-256 conferido no aparelho e no arquivo é `08b91d18d4bb34ab03d17cd832ac39e722ed53d0b17cf110b2c6fbe0cc2c1444`.

| Verificação | Resultado |
| --- | --- |
| [Conteúdo do APK](../../apps/android/build/etapa3/verificacao-apk.txt) | 5.629 JSONs iguais byte a byte aos arquivos do repositório, 5.336 capítulos disponíveis, 292 índices de sumários gerados, três fontes e a licença Literata. Integridade e [assinatura](../../apps/android/build/etapa3/assinatura.txt) verificadas. |
| [Testes locais](../../apps/android/build/etapa3/testes/html/index.html) | 40 aprovados na repetição final, incluindo dois testes dos ícones atualizados em paralelo. |
| [Pixel API 37](../../apps/android/build/etapa3/pixel-final.txt) | 38 aprovados em 545,617 s, incluindo nove testes novos de links e detalhes editoriais e o percurso opcional com Salmos 118. |
| [Node](../../apps/android/build/etapa3/node.txt) e [Python](../../apps/android/build/etapa3/python.txt) | 24 e 11 testes aprovados, respectivamente. |
| [Lint](../../apps/android/build/etapa3/lint.txt) | Nenhum erro e cinco avisos de versões disponíveis para ferramentas e dependências. |

No [percurso instrumentado](../../apps/android/build/etapa3/ensaio.txt), a mediana de dez viradas por gesto foi de 251 ms, com sincronização do Compose. Em cinco interpretações de cada entrada já em memória, as medianas foram de 8,16 ms para Salmos 118 de 1950 e 8,11 ms para a introdução e os sumários de Gênesis da original. São observações da versão de depuração em emulador, com outras tarefas em execução no computador.

A galeria contém 40 cenas com 94 imagens distintas e um vídeo. Para consultar em outro computador, extraia o ZIP e abra `comparacao.html` mantendo as subpastas. O vídeo registra a volta do detalhe à nota em Romanos 6,14, o retorno ao texto e a virada para Romanos 7. A captura de compartilhamento mostra a prévia do sistema. Encerramos o seletor sem enviar a mensagem. Também conferimos o erro da fotografia em modo avião e a nova tentativa após religar a rede.
