# Etapa 5.1 · Fontes do capítulo

[Plano](../plano-android.md) · [Inventário](recursos.md) · [Cenários](paridade.md) · [Preparar e testar o app](../../apps/android/README.md)

## Consultar o impresso

Em **Menu → Fontes do capítulo**, escolha **PDF de 1950** ou **PDF original**. O primeiro item acompanha a edição portuguesa em leitura. Em inglês e latim, aparece o Wikisource quando o capítulo contém `link`. Na comparação, a folha reúne as fontes disponíveis das edições abertas. Os atalhos de cada edição continuam em **Sumários e fontes**. A leitura individual mantém a altura disponível.

Na largura útil de 768 dp ou mais, a leitura ocupa a metade esquerda e o PDF a direita. Abaixo disso o PDF ocupa uma janela própria. As setas percorrem as páginas. A pinça amplia em torno do ponto entre os dedos, o arraste percorre a página e o toque duplo alterna entre 200% e a largura inicial. Os botões variam a escala em 25 pontos percentuais, limitada a 70% e 400%. Toque no percentual ou no ícone de ajuste para restaurar a largura. Ao trocar de página, a próxima folha começa ajustada à largura.

As introduções curtas que já contêm a remissão conservam o link em linha. O índice oferece um atalho para os demais fac-símiles disponíveis, seguindo a regra do site para introduções compartilhadas. Uma correção com `#page=N` abre nessa página sobre o detalhe, inclusive em janela ampla. Voltar fecha primeiro o PDF, depois o detalhe e por fim a nota.

## Rede e armazenamento

Os PDFs usam HTTPS em `bibliatraduzida.com/pdfs/`, sem redirecionamento. O leitor converte caminhos de PDF nos livros já instalados e conserva `#page=N`. Fotos e JSONs continuam em `/edicoes/`. Veja a [ordem de publicação](../hospedagem-pdfs.md).

- O APK de leitura inclui os dois diagramas de Lucas 3,23 em 1950, com 52.720 bytes no total. A prévia adapta a tinta ao tema. O diagrama ampliado e o impresso preservam as cores da fonte. As descrições continuam disponíveis para acessibilidade e caso a imagem falhe.
- [SourcePdf](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/SourcePdf.kt) aceita os caminhos públicos dos PDFs em português, com limite de 32 MiB por arquivo. O download fica em arquivo temporário até validar tamanho, início, fim e abertura pelo `PdfRenderer`. Cancelar ou falhar descarta o arquivo parcial. Só a página em uso é renderizada, até 4.194.304 pixels e 4.096 pixels por dimensão.
- O cache privado mantém no máximo 32 PDFs ou 64 MiB, descartando primeiro os menos recentes. O Android também pode liberar esse espaço. É possível reabrir sem rede enquanto a cópia permanecer no aparelho. O PDF gerado para compartilhar uma passagem é um recurso [separado](compartilhamento.md).
- O Wikisource abre no navegador em qualquer largura. O app verifica a conexão antes de sair do leitor. Os PDFs diferenciam falta de rede e falha ao abrir o documento. **Tentar novamente** repete o pedido.
- Com falha na leitura do texto principal, o leitor oferece nova tentativa e índice do livro. Nas edições portuguesas também oferece os dois PDFs. A atualização de textos por livro é a etapa 5.2.

## Comparação visual e funcional

Referência web local no commit `b16783e30ec8ec57e938011f0dc7a4d24c089411`, árvore de edições `4fc24441359f5f7b4b27ca336c73228cfbee36c2`. Chrome em 390 × 844, 800 × 1.024 e 1.280 × 800 px. Android em emuladores API 37, com o menu da versão 0.4.0 como referência anterior. O teste compacto usa 390 × 844 dp. O tablet de 7 polegadas usa 600 × 1.024 em retrato e 1.024 × 600 em paisagem.

| Cenário | O que foi conferido e por que a apresentação varia |
| --- | --- |
| M01 · Gênesis 1 | O site oferece os impressos pela barra inferior. O novo item do menu preserva a área de leitura. Os dois leitores abrem seis páginas em 1950 e nove na original. Na comparação das quatro edições, abrir o PDF pelo menu e voltar conserva o destaque e a posição do versículo 13. |
| M01, I06, R03 · introdução e correção | O vínculo no fim da introdução de Gênesis de 1950 abre uma página. O trecho [o] na nota (f) de Romanos 6,14 da original abre a página 5 de 9. O retorno mantém o índice expandido ou a nota em contexto. |
| M02 · zoom e painel | Página 1, ampliar duas vezes, reduzir uma, ajustar, avançar, fazer pinça na página 2, ajustar, voltar à primeira e fechar. O site percorre as páginas por rolagem. No Android, as setas evitam confundir o arraste da folha com a troca de página. O painel mantém as setas e o zoom à vista. No Chrome a 800 px, o painel de 400 px ocultou esses controles. |
| M02 · Lucas 3,23 | Abrir a nota 5, rolar até cada diagrama, ampliar, reduzir e ajustar. O retorno preserva a rolagem da nota. Na comparação com a Vulgata, fechar a nota conserva o versículo selecionado. Ambos funcionam em modo avião. |
| M03 · Vulgata | Gênesis 1 tem o endereço com a âncora do capítulo. Tiago 1 não tem link latino e omite a ação quando lido sozinho. Na comparação, a Douay-Rheims continua disponível. O navegador externo deixa o app concentrado na leitura e dispensa um segundo navegador embutido. |
| M03 · rede e nova tentativa | No tablet, solicitar Gênesis 1 de 1950 sem conexão e sem cópia local mostra um aviso. Após restabelecer a rede e tocar em **Tentar novamente**, o app baixou o PDF público de 109.346 bytes. Fechar, ativar o modo avião, reabrir e avançar até a segunda página funcionou com o arquivo em cache. |
| M04 · Gênesis 1 sem texto | Simulação isolada no Astro e no estado do leitor Android. Os dois escondem comparação e troca por gesto. O site embute o primeiro PDF. O app aguarda a escolha para evitar consumo automático de dados e oferece uma saída para o índice. |

## Reproduzir a verificação

O APK de depuração 0.5.1, código 8, passou na verificação de assinatura. Os 5.629 JSONs e os dois PNGs correspondem byte a byte aos arquivos de origem. Nenhum PDF entra no pacote de leitura. As três variantes de Literata foram conferidas. O catálogo inclui 93 atalhos de introdução além dos links em linha.

Passaram 68 testes locais do Android, 12 testes instrumentados de documentos, fontes e diagramas em modo avião e os três testes de tema do site. Os casos de fontes também passaram em retrato no tablet e os dois casos de Gênesis com o painel passaram em paisagem. O lint apontou cinco avisos de versões disponíveis e nenhum erro.

Execute os comandos do [projeto Android](../../apps/android/README.md). Os testes de interface de fontes usam quatro PDFs do próprio repositório, copiados **somente para o APK de instrumentação**. A pasta do cache real é preservada e restaurada após cada caso. O teste de contingência injeta uma falha na tela, preservando o acervo. O download público é verificado separadamente.

As evidências locais ficam em [galeria lado a lado](../../apps/android/build/etapa51/comparacao.html), [resultados web](../../apps/android/build/etapa51/web/resultados.md) e [conferência do APK](../../apps/android/build/etapa51/conferido.txt). Os artefatos de build ficam fora do Git. As verificações de endereço do Wikisource cobrem a presença e o destino do vínculo. Faltam a navegação no domínio externo, TalkBack em aparelho físico e o uso em tela dividida com outro aplicativo. O painel próprio do leitor foi verificado separadamente.
