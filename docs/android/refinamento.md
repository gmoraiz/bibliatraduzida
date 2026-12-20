# Leitura, acessibilidade e retomada na versão 0.2.3

[Plano](../plano-android.md) · [Roteiro](paridade.md) · [Índices da versão anterior](indices.md) · [Galeria local](../../apps/android/build/etapa23/comparacao.html)

A primeira abertura continua em Gênesis 1 de 1950. A dica aponta para o seletor, o menu abriga o tema e as quatro edições funcionam desde a instalação. O único ponto salvo fica nas preferências do aplicativo. O trabalho preserva o leitor nativo, o comportamento do site e os arquivos de `edicoes/`.

## O que mudou no leitor

- **Ritmo da leitura.** Em Salmos 118, o texto recuava à direita quando o número passava de 99 a 100. A coluna agora é dimensionada uma vez por capítulo e usa algarismos tabulares alinhados pela linha de base. Epígrafe e estrofes acompanham a margem do texto. Mantivemos a Literata, as entrelinhas e a largura máxima de 712 dp para evitar linhas compridas em paisagem.
- **Barra e índices.** Com fonte grande, as opções de duas linhas ficavam junto aos divisores e o subtítulo da barra perdia o ano. O menu cresce com o conteúdo, a edição usa um nome curto durante a leitura e a descrição acessível conserva o nome completo. Testamentos e modos do índice têm rótulos compactos quando o espaço pede. A seleção muda texto e fundo juntos para manter o contraste. O tema fica no menu.
- **Notas.** O sinal guarda a posição, o tamanho e a ênfase da edição. O link trata o toque direto e o teclado. Nas proximidades, dentro da caixa de texto, um toque breve seleciona a chamada mais próxima até 24 dp por eixo a partir do centro. A região pode ser menor no limite da linha. Arrasto, toque longo e dois dedos não acionam essa extensão. Há uma ação de acessibilidade por sinal. O cabeçalho identifica o painel e o indicador lateral aponta o restante da nota. Ao usar teclado, o botão de fechar recebe foco quando a janela está pronta.
- **Navegação.** Page Up e Page Down rolam parte da janela. Home e End vão aos extremos. Esc fecha a nota. A lista oferece ações de avançar e voltar por capítulo, respeitando os limites da edição. O movimento da folha mantém a prévia, a luz e a sombra. Um recuo de pelo menos 56 dp seguido de pausa cancela a virada, ainda que a distância final passe de 30% da tela. Há reserva de 28 dp em cada borda.
- **Custo de desenho.** O leitor observa a condição de barra compartilhada por estado derivado. Itens de versículo têm tipo de conteúdo para reutilização. Texto simples dispensa montar um texto anotado. Ações de notas são reutilizadas, e a página de prévia dispensa seleção e links no corpo. As linhas medidas existem só enquanto os itens estão compostos. O interpretador de JSON e o limite de três capítulos em memória foram mantidos. Nenhuma dependência nova foi necessária.

## Como a posição é recuperada

[`ReadingScroll.kt`](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ReadingScroll.kt) usa a posição mais recente do modelo ao recriar a lista. [`ReadingPosition.kt`](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ReadingPosition.kt) mantém compatibilidade com a versão anterior.

1. Na mesma composição, aplicar item, deslocamento em pixels e altura recolhida da barra. Se o leitor estava no rodapé, manter o fim da lista mesmo ao mudar a altura disponível.
2. Havendo mudança de largura, densidade ou escala, localizar a ocorrência do versículo e medir outra vez a linha que contém o caractere de referência. Conservar a fração vertical já percorrida nessa linha. Ao redimensionar de novo, preservar o mesmo caractere enquanto ele estiver na linha de referência. Isso evita recuar uma linha em cada ida e volta. A mesma lógica atende ao corpo de sumários e biografias.
3. Uma assinatura local do texto ajuda a descartar a posição antiga dentro de um trecho alterado. Não é um identificador de revisão. Se a ocorrência desaparecer, usar o destino disponível segundo a navegação da edição. Ao trocar de tradução, usar número e ocorrência, pois o conteúdo das linhas muda. Se a referência for inválida, abrir Gênesis 1 de 1950.
4. Observar o repouso da lista e da barra. Salvar também na pausa da atividade e ignorar posições idênticas ou de outro capítulo. Índices e prévias não substituem a leitura. A interrupção abrupta no meio do movimento pode recuperar o último repouso. Não há garantia de preservar uma gravação ainda na fila do sistema.

## Comparação com a web

Na [referência publicada](https://bibliatraduzida.com/), conferimos as duas paletas e o carregamento da Literata no Chrome. O [registro da web](../../apps/android/build/etapa23/web/README.md) detalha os 293 itens de leitura de seis páginas, 84 chamadas, 11 fechamentos de nota, os 292 destinos das edições e 328 entradas de seis índices, com cinco introduções. As capturas de celular, tablet e janela larga permitem cotejar os estados observados com o Astro e os JSONs. A comparação é amostral.

| Roteiro | Comparação e decisão no Android |
| --- | --- |
| I01–I06, N01–N04 | A web tem apresentação inicial e histórico de livros. O app entra na passagem com uma dica no primeiro acesso. A escolha da edição de leitura fica na barra. O menu dá acesso aos índices, ao catálogo e ao tema. |
| L01–L03, R01–R04 | Conferir Gênesis 1, a margem e os dois sinais de 1 Samuel 13 da original, a nota de Marcos 16,6, Salmos 9 e 118 e Levítico 4. No app, a margem ocupa uma linha própria, a nota usa uma folha com rolagem independente e a coluna de versículos mantém a mesma largura em todo o Salmo 118. |
| I04–I06 | A prefação original mantém a grafia e as ênfases. O índice permite saltá-la, expandi-la e voltar. Na Vulgata os capítulos sem sumário continuam numerados. A ação de PDF do site fica fora deste APK. |
| N05–N06 | O gesto preserva o cabeçalho no topo, permite cancelar e atravessa a troca de livro. No Android as bordas ficam livres para o sistema. Ações sem gesto oferecem os mesmos destinos. |
| I02, L05 | A linha dentro do versículo e a barra pertencem à retomada nativa. Comparar Android antes e depois, pois a web guarda o capítulo. |
| Tamanho da fonte | O zoom simulado do navegador a 200% reduz a janela CSS e sobrepõe comandos no rodapé. A escala do Android altera a tipografia, com rótulos compactos nos controles. Os modos de ampliação diferem. |

Os pares opacos da [paleta compartilhada](../../shared/tema.json) foram avaliados pelo contraste de luminância. Texto sobre papel atingiu 16,28∶1 no tema claro e 14,41∶1 no escuro. O destaque sobre papel atingiu 7,13∶1 e 8,05∶1. A menor razão entre as cinco cores de texto testadas e papel, superfície ou fundo de destaque foi 4,79∶1. O [cálculo](../../apps/android/build/etapa23/contraste.txt) não cobre toda combinação de transparência, sobreposição ou estado animado.

## Medições

Pixel_API_37, WHPX, SwiftShader, 2.048 MB, 1.080 × 2.400 px, 420 dpi, fonte e animação a 1×, modo avião. APKs de depuração executados em sequência. A primeira coleta em outro arranjo gráfico foi descartada após falha do emulador. Repetimos a referência 0.2.2 antes de instalar a 0.2.3 para a medição. Os tempos e amostras de memória da 0.2.3 precedem os ajustes finais de arredondamento e de medição na janela dividida. O tamanho do APK corresponde ao arquivo final. Os percursos de tempo e memória usaram janela fixa.

| Operação | 0.2.2 | 0.2.3 |
| --- | ---: | ---: |
| Abertura a frio, mediana de 5 | 2.115 ms | 2.316 ms |
| Índice da edição, mediana de 3 | 2.185 ms | 1.187 ms |
| Índice do livro, mediana de 3 | 1.478 ms | 722 ms |
| Virada instrumentada, mediana de 10 | 634 ms | 368 ms |
| Abrir Salmo 118, uma execução | 628 ms | 533 ms |
| Abrir a prefação original, uma execução | 464 ms | 481 ms |
| Interpretar Salmo 118 em memória, mediana de 5 | 16,47 ms | 13,26 ms |
| Interpretar índice e prefação, mediana de 5 | 11,65 ms | 10,36 ms |
| Rolagem, p50 e p95 | 85 e 350 ms | 81 e 200 ms |
| Viradas por ADB, p50 e p95 por quadro | 85 e 150 ms | 81 e 150 ms |
| PSS inicial | 68.995 KiB | 69.118 KiB |
| Maior PSS amostrado | 79.221 KiB | 77.585 KiB |
| PSS quatro segundos após o percurso | 74.149 KiB | 74.113 KiB |
| APK de debug, bytes | 28.362.332 | 28.712.863 |

- [Amostras e medianas](../../apps/android/build/etapa23/metricas.txt). Para o início a frio usamos `am force-stop` e `am start -W`, com `TotalTime` de 1.841 a 2.882 ms antes e de 1.628 a 2.601 ms depois. A mediana piorou 201 ms. As faixas se sobrepõem e o primeiro quadro não mede o tempo até poder ler. As ações do [ensaio instrumentado](../../apps/android/app/src/androidTest/java/com/bibliatraduzida/ReaderExerciseTest.kt) incluem sincronização do Compose, consulta da árvore e animações com relógio de teste. O tempo de interpretação exclui o acesso ao arquivo. O interpretador é o mesmo e a diferença de tempo ilustra a variabilidade do ambiente.
- Em outra condição, no fim da [suíte no APK final](../../apps/android/build/etapa23/ensaio-final.txt), sem capturas e com o processo aquecido pelos testes anteriores, as medianas de edição, livro e virada foram 522, 436 e 251 ms. A abertura isolada logo após reiniciar o Android levou 7.584 ms e a abertura de Gênesis ao restaurar o emulador levou 6.909 ms até o primeiro quadro, ainda com carregamento visível. Essas medições fora do protocolo mostram a variação do emulador e reforçam a necessidade de medir o tempo até o texto em aparelho físico.
- Para rolagem, três gestos verticais após zerar `gfxinfo`. O sistema marcou 34 de 34 quadros atrasados antes e 32 de 35 depois. Durante as viradas foram 1.234 de 1.266 e 1.256 de 1.300. O emulador com renderização por software não demonstrou fluidez de 60 Hz. Falta medir uma versão de distribuição em hardware físico e contar recomposições com um rastreamento dedicado.
- Para PSS, coletar `dumpsys meminfo` a cada dez gestos, avançando de Gênesis 1 até Êxodo 1 e retornando. As duas versões atingiram todos os dez destinos intermediários. O consumo final ficou próximo entre versões. Esse ensaio curto não exclui vazamentos. O custo e o tamanho medidos não justificaram trocar o armazenamento ou o interpretador.

## Verificações e evidências

- [APK de debug](../../apps/android/app/build/outputs/apk/debug/app-debug.apk) com código 4, SDK mínimo 23 e alvo 37. Assinaturas v1 e v2 verificadas e manifesto sem permissão de internet. Conferimos todos os 5.629 JSONs editoriais, as três fontes e a licença byte a byte. O APK contém os 292 índices de sumários e o catálogo de navegação. Não há PDF no pacote.
- [28 testes locais](../../apps/android/app/build/reports/tests/testDebugUnitTest/index.html) passaram, inclusive leitura dos 5.336 capítulos, introduções, equivalência dos índices, preferências inválidas e cenários de interface. O [Lint](../../apps/android/app/build/reports/lint-results-debug.html) registrou zero erros e cinco avisos de novas versões de dependências ou do Gradle. Não atualizamos ferramentas. Também passaram [21 testes do Node](../../apps/android/build/etapa23/node.txt) e [11 do Python](../../apps/android/build/etapa23/python.txt).
- No [Pixel_API_37](../../apps/android/build/etapa23/pixel-validacao.txt) passaram os 29 testes instrumentados na compilação final, com modo avião, os 28 cenários de interface e o percurso extra habilitado por `-e exercise true`. A primeira bateria encontrou uma perda de 1 px ao reconverter a fração da linha e um teste que confundia a seção “Salmo 10” do Salmo 9 com o rótulo do capítulo seguinte. Conservamos a fração anterior quando o leitor não rolou e exigimos que o título da seção esteja dentro do Salmo 9. A bateria final inclui as duas verificações.
- A [galeria](../../apps/android/build/etapa23/comparacao.html) reúne 64 pares entre versões, 48 pares web e Android, 16 ensaios de retomada, acessibilidade e orientação e 4 pares da web. As imagens amplas de 800 e 1.280 dp usam Robolectric. Os estados nativos de rotação e tela dividida foram capturados no Pixel. As evidências incluem capturas das versões intermediárias da etapa. Não havia imagens anteriores do fim da nota de Marcos nem dos dois painéis de Samuel para comparar entre APKs. Esses três cenários entram na comparação com a web.
- Gravamos no emulador a [virada](../../apps/android/build/etapa23/virada.mp4), a [nota ampliada](../../apps/android/build/etapa23/notas.mp4) e a [navegação pelos índices](../../apps/android/build/etapa23/indices.mp4). Extraia o [ZIP](../../apps/android/build/etapa23/evidencias-0.2.3.zip) e abra `comparacao.html` para consultar os arquivos fora do repositório. Galeria, vídeos, relatórios e APK ficam em pastas de compilação locais, sujeitas a limpeza. Consulte os [comandos de reprodução](../../apps/android/README.md).

## Validação no emulador

Os ensaios de retomada usaram o app de debug em modo avião. Em alguns casos gravamos uma posição no formato da 0.2.2 para começar na passagem de interesse, aguardamos a composição e conferimos o que o próprio app salvou. Outros casos partiram de navegação e gestos. Os dez pares resultaram em pixels idênticos na área comparada. O [registro de pixels](../../apps/android/build/etapa23/pixels.txt) compara os 1.080 pixels da largura entre as linhas 141 e 2.299, excluindo relógio e navegação do sistema.

| Cenário | Resultado observado |
| --- | --- |
| Primeira abertura | Instalação offline, Gênesis 1 de 1950 com dica. Dispensar e recriar a atividade não a exibe de novo. |
| Encerramento normal | O teste de Deuteronômio 3 encerra a atividade e cria outra. Com Voltar no fim de Gênesis 2, o rodapé continuou visível ao reabrir. |
| Processo e recentes | Com `am force-stop` a leitura voltou a Ester 8,9, inclusive saindo com o índice aberto. O Salmo 118 conservou a barra recolhida com o processo encerrado e após remover a tarefa na visão de recentes. |
| Painel aberto | Processo encerrado com a nota de Gênesis 1,1 aberta a 200%. O app reabriu no texto subjacente, sem o painel. |
| Fonte | Em Ester 8,9 o caractere 203 foi de 485 px a 1.302 px com a escala de 200% e voltou a 485 px a 100%. O teste de quebra de linha também exige igualdade de pixels ao ir e voltar entre larguras. |
| Telefone e tablet | O celular permaneceu em retrato sob solicitação de paisagem. Simulamos tablet com `wm size 1600x2200` e densidade 320. O teste usa a área útil da página, porque as barras do sistema podem mudar de lado. |
| Janela dividida | Com Configurações ao lado, a versão intermediária recuava no texto a cada giro. A leitura agora usa as restrições de medida da página e refaz os resultados de layout quando a geometria muda. [Três giros seguidos](../../apps/android/build/etapa23/dividir2.txt) alternaram entre 1.030 e 1.600 px úteis e entre 248 e 257 px de rolagem, mantendo o caractere 203 e a fração vertical de 0,548. |
| Numeração | O segundo 4 impresso de Gênesis 13 da original, que corresponde ao versículo lógico 5, reabriu com deslocamento de 95 px. O caso de duas ocorrências do mesmo número lógico e a mudança de revisão foram simulados em testes locais. |
| Toque e teclado | Toque 2 dp além do sobrescrito em 1 Samuel 1 de 1950, duas ações e dois rodapés de 1 Samuel 13,1 da original, Tab, Enter, Esc e foco de volta à chamada de Gênesis 1,1. Ações de capítulo disponíveis sem gesto. |
| Gestos | Viradas rápidas, lentas, recuo, distância insuficiente, toque longo, dois dedos, borda, diagonal, capítulo inicial e final, travessia entre livros e nota aberta. Com escala de animação em zero, o gesto de Gênesis 1 para 2 mudou a passagem. |
| Troca de edição | O segundo 4 impresso em Gênesis 13 da original deu lugar ao versículo 5 da edição de 1950. Reabrir após a troca conservou a edição e o destino lógico. |
| Reinício | O Android foi reiniciado por `adb reboot` em modo avião. O identificador de inicialização mudou. Salmo 118,107 voltou com os mesmos 44 px. |
| TalkBack | No Pixel, o contorno de foco foi para a alça do painel e voltou ao texto de Gênesis 1,1 após fechar pelo botão e por Voltar. As capturas foram feitas com o serviço ativo e comandos por ADB. |

## Limites e próxima sessão

Durante a primeira coleta o emulador sofreu uma falha gráfica e foi reiniciado com renderização por software. O Android também exibiu um aviso temporário de falta de resposta da interface do sistema depois do reinício. Confirmamos a janela do leitor antes de registrar o foco. Faltam a locução em português e os gestos de exploração do TalkBack em aparelho físico, a ordem de todos os controles e o foco após cada tipo de seletor. A injeção de comandos por ADB não substitui essa avaliação. O teste de tablet é uma simulação. As amostras de desempenho não permitem garantir a fluidez no aparelho do leitor.

Para a etapa 3, começar pela fidelidade do texto e dos destinos editoriais. Priorizar títulos com chamada, lacunas de numeração, seções e notas de correção, usando os exemplos de Jeremias 52, Deuteronômio 21, Salmos 9 e Romanos 6. Completar a verificação de acessibilidade e tempo até a primeira leitura em hardware real. Histórico, comparação, compartilhamento, PDFs e atualizações independentes permanecem fora desta entrega.
