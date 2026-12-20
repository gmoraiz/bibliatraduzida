# Compartilhar passagens no Android 0.3.1

[Plano](../plano-android.md) · [Inventário](recursos.md) · [Paridade](paridade.md) · [Galeria local](../../apps/android/build/etapa31/comparacao.html)

## Escolher a passagem

| Ação no leitor | Resultado |
| --- | --- |
| Tocar em um número vermelho | Abre o painel com o versículo inteiro, sem marcar o texto da página. Por exemplo, tocar no 4 e depois em **+** duas vezes inclui os versículos 4, 5 e 6. **−** encurta o intervalo pelo fim. |
| Manter o dedo em uma palavra | As alças ajustam o início e o fim da seleção. Arrastar até a borda rola o capítulo, inclusive quando a primeira palavra sai da tela. |
| Abrir o menu do cabeçalho e tocar em **Compartilhar capítulo** | Abre a prévia em PDF. Também é possível escolher Texto, Imagem ou Link. |

O menu flutuante das alças oferece **Copiar**, **Compartilhar** e **Copiar com referência**. A cópia simples entrega as palavras selecionadas. Na cópia com referência e no compartilhamento em texto, cada versículo começa em nova linha com o número que a edição imprime. Uma seleção parcial não incorpora as palavras vizinhas. Permanecem as quebras internas, os sinais das chamadas explícitas, as numerações repetidas e os grupos impressos. A epígrafe não ganha um zero e os números de notas gerados pelo leitor ficam fora da citação.

O [modelo da passagem](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/SharePassage.kt) mantém a ordem dos itens do capítulo. Os dois limites usam índices de item e posições UTF-16 no texto. A [seleção no leitor](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/PassageSelection.kt) usa a geometria do texto visível, os desenhos das alças do Android e a barra de ações flutuante do sistema. A movimentação entre versículos é controlada pelo app para que o descarte de linhas pela lista não apague o início da passagem. A seleção é temporária e não cria histórico ou marcações pessoais.

## Escolher o formato

- **Texto** contém os versículos, a referência, o nome da edição e, se desejado, o link. A opção **Incluir link** afeta a mensagem e o botão **Copiar** do painel.
- **Link** usa o endereço do capítulo ou o número lógico do primeiro versículo. Por exemplo, uma seleção de [Gênesis 2,4–6](https://bibliatraduzida.com/figueiredo/genesis/2/?v=4) abre no 4. O endereço público não codifica palavras nem o fim do intervalo. A [associação do domínio](passagens.md#associação-pública-do-domínio) depende do certificado de produção.
- **Imagem** gera PNGs em Literata no tema atual. Cada imagem tem 1.080 pixels de largura e no máximo 4.096 de altura. O trecho ganha altura antes de ser dividido. Em uma série é possível navegar pelas prévias e desmarcar **Todas as páginas** para enviar apenas a visível. O limite é de cinco imagens. Se houver mais texto, a prévia avisa e a última imagem indica a continuação.
- **PDF** aparece apenas para capítulos inteiros. Um único documento A4 usa fundo branco e texto vetorial em Literata, independentemente do tema do leitor. O capítulo inclui a epígrafe, as estrofes, as seções e todos os versículos presentes nos JSONs. O arquivo é uma composição para leitura com as chamadas impressas. Os textos dos rodapés, as introduções, as notas de margem e as fotos continuam disponíveis no aplicativo. O arquivo não reproduz as páginas digitalizadas da edição.

O [painel](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ShareSheet.kt) usa o mesmo [gerador](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ShareArtwork.kt) para prévia e arquivo. A prévia mantém uma página em resolução reduzida. A geração de PNGs libera cada bitmap antes de produzir o próximo. A versão PDF desenha diretamente no documento com `PdfDocument`. A [entrega](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/ShareImages.kt) ocorre pelo seletor do Android. O `FileProvider` concede leitura temporária para os arquivos escolhidos na subpasta de cache `shared-passages`. A geração dispensa internet e permissão de armazenamento. A próxima geração remove pastas com mais de 24 horas. Cancelar durante a geração descarta a pasta incompleta.

## Comparação com a web e a versão anterior

Na web e na 0.3.0 o toque no número já abre a ação de compartilhar um versículo. No Android 0.3.1 o painel permite ampliar o intervalo, conferir a citação e escolher o formato antes de abrir o seletor. Esse passo adicional preserva a leitura sem botões permanentes novos. Os links continuam compatíveis com o site. A galeria usa capturas da web feitas na [etapa 3](passagens.md), capturas do Pixel antes e depois e exemplos de composição dos dois temas. O site e os JSONs de origem permanecem inalterados.

## Resultado no Pixel API 37

A atualização de debug usa código 6. O [APK instalado](../../apps/android/build/etapa31/biblia-traduzida-0.3.1-debug.apk) mede 29.088.356 bytes e seu SHA-256 é `323e5d03bdc955a6fafa4a5fa879d9a66d78c77e5686eee3113cf2acc4356f46`. A assinatura foi verificada e os 5.629 JSONs coincidem com o repositório. Os artefatos locais desta sessão ficam em `apps/android/build/etapa31/` e podem desaparecer ao limpar a compilação.

| Verificação | Resultado |
| --- | --- |
| [Compilação](../../apps/android/build/etapa31/entrega.log) e [testes locais](../../apps/android/build/etapa31/verificacao.txt) | 50 testes aprovados. O lint terminou sem erros e com cinco avisos de versões disponíveis. |
| [Suíte no Pixel](../../apps/android/build/etapa31/pixel.txt) | 46 de 47 passaram na execução conjunta. A asserção da 0.3.0 esperava que o primeiro toque abrisse o seletor imediatamente. O teste atualizado exige zero aberturas até confirmar o envio e exatamente uma em seguida. |
| [Repetição de links e compartilhamento](../../apps/android/build/etapa31/reteste.txt) | Todos os testes de links passaram. A espera pela prévia inicial do PDF excedeu 15 segundos, como em um ensaio anterior. O [caso isolado](../../apps/android/build/etapa31/apenas-pdf.txt) e o [novo lote de dez testes](../../apps/android/build/etapa31/segundo-lote.txt) passaram. Todos os 47 casos tiveram aprovação em pelo menos uma execução. A intermitência do teste de prévia ainda merece acompanhamento. O percurso opcional de desempenho da etapa 2.3 não faz parte desses 47 casos. |
| Leitura e entrega | Testados o tema claro e o escuro, a fonte do Android em 200%, a seleção parcial nos dois sentidos pelas alças, a rolagem em uma borda e o compartilhamento em modo avião. Abrimos o seletor de texto, PNG individual, cinco PNGs e PDF. Nenhum destinatário foi escolhido. |
| [Exemplo gerado no Pixel](../../apps/android/build/etapa31/output/pdf/Salmo-118.pdf) | Salmo 118 de 1950 em um PDF de 15 páginas A4 e 81.739 bytes. Conferimos a paginação pelo modelo de texto, a abertura das páginas no Android e a renderização com Poppler. As três fontes Literata estão no arquivo. A quinta imagem termina no versículo 108 e indica a continuação no 109. |
| [Galeria](../../apps/android/build/etapa31/comparacao.html) e [vídeo](../../apps/android/build/etapa31/video.mp4) | 33 imagens e gravação de 18 segundos. A sequência mostra o menu de Salmos 118, a navegação no PDF e a troca para as cinco imagens. |

O ensaio foi feito no emulador. Ficaram de fora a leitura falada com TalkBack, aparelhos físicos e o comportamento dos aplicativos de destino depois do envio.

### Ajuste do destaque após compartilhar

No Pixel API 37, reproduzimos a marca persistente em Gênesis 1,1. O painel já informa qual passagem será enviada, por isso o Android dispensa a marca ao abri-lo. Um link direto ainda destaca o destino até um toque no texto ou a abertura do painel. A web mantém a marca associada a `?v=`. Veja a [comparação antes e depois](../../apps/android/build/etapa31/destaque.html).

Os dois novos testes passaram no tema claro e no escuro com fonte a 130%. Conferimos a posição após fechar o painel e o descarte do destaque de um link. Também passaram dez testes de links, seleção e virada de página, os 50 testes locais e os três testes do tema compartilhado. Nesta correção usamos o telefone em retrato.
