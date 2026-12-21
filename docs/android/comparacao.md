# Comparar edições no Android 0.4.0

[Plano](../plano-android.md) · [Inventário](recursos.md) · [Cenários de paridade](paridade.md) · [Galeria local](../../apps/android/build/etapa4/comparacao.html) · [APK de teste](../../apps/android/build/etapa4/biblia-traduzida-0.4.0-debug.apk)

## Como ler em paralelo

1. Abra **Comparar edições** no menu do leitor ou toque no nome da edição e escolha a mesma ação. A dica da primeira abertura indica o caminho pelo menu.
2. A edição atual fica como principal. Marque uma ou mais das outras ou use **Todas as edições**. A leitura muda a cada toque. O botão **Ler em 2 edições**, por exemplo, fecha o painel.
3. Toque no texto para destacar a passagem em todas as traduções. Toque de novo para desfazer. O número abre a prévia de compartilhamento da edição tocada. Uma chamada abre a nota daquela edição.
4. Para editar a seleção, revele a barra invertendo a rolagem e toque no contador de edições adicionais. Desmarque as que quiser retirar ou use **Encerrar comparação**. No início do capítulo, a ação de fechar junto ao nome de uma edição secundária também a remove.
5. Para trocar a principal, toque no seu nome na barra. Se a nova principal já estava entre as adicionais, sai dessa lista. As demais continuam selecionadas ao trocar de capítulo ou livro. A prévia durante o gesto de virada mostra a principal.

O índice de cada edição oferece o mesmo par inicial do site em Gênesis 1. As portuguesas remetem uma à outra, a Vulgata remete à edição de 1950 e a Douay-Rheims à Vulgata.

## Decisões da etapa 4

- **Acesso e espaço de leitura (N07, C01).** No site, a faixa inferior mede 45 px na janela de 390 × 844 px. Com zoom simulado de 130%, o contador avança sobre a ação de PDF. O menu nativo já reúne as ações do capítulo. Colocar a comparação primeiro mantém o gesto horizontal para virar páginas e dispensa uma faixa fixa. O atalho com contador só aparece durante a comparação.
- **Disposição (C03–C04).** O leitor divide a largura útil da janela pela quantidade de edições. Cada coluna exige o equivalente a 15 vezes o tamanho de 18 sp mais 32 dp. Com a fonte padrão, são 302 dp. Abaixo desse limite, as edições ficam empilhadas por versículo. Em 800 dp, duas ficam lado a lado e quatro ficam empilhadas. Em 1.280 dp, cabem as quatro. Cada passagem repete o nome da edição para identificar o texto mesmo ao entrar por um link no meio do capítulo.
- **Sumários e notas (R01–R04).** Em pilha, o sumário da principal vem no cabeçalho. **Sumários e fontes** revela os das outras. Em colunas, todos aparecem juntos. A folha da nota identifica a edição. Na versão 0.4.0 os dois destinos abriam fora do app. Na [etapa 5.1](fontes.md), o PDF passou a abrir no leitor. O Wikisource continua no navegador.
- **Passagem e lacunas (C02–C04).** A união usa número lógico e ocorrência. Lacunas ficam vazias nas colunas ou são omitidas na pilha. O título de uma nova seção ocupa a altura necessária antes da linha de textos. As biografias vêm no fim. A abertura dos capítulos é paralela, com cancelamento da carga anterior, reaproveitamento das edições comuns e opção de repetir em caso de falha. A posição salva inclui as edições adicionais, o versículo e o deslocamento. Na comparação, mudar a largura ou a escala retoma o versículo. A retomada por palavra continua própria da leitura individual.
- **Compartilhamento (L04–L05).** O link usa o caminho da principal, os identificadores adicionais na ordem do catálogo e o primeiro versículo lógico. A citação usa o texto, o número impresso e o título do livro na edição escolhida. A web usa o título do livro da principal. No app, o título acompanha a língua do trecho. As alças ficam restritas ao texto de uma edição. O painel mostra a prévia antes de qualquer envio.

## Verificações

Referência web local de `b16783e3`, árvore de `edicoes/` em `4fc24441359f5f7b4b27ca336c73228cfbee36c2`. Chrome 159 com Literata local e compartilhamento simulado. A [execução na web](../../apps/android/build/etapa4/web/verificacao.json) cobriu 390 × 844, 800 × 1.024 e 1.280 × 800 px. No Android, o emulador API 37 tem 1.080 × 2.400 px a 420 dpi e fonte padrão. As janelas em dp, a alteração de largura, a rotação de tablet e a fonte de 160% foram simuladas com Robolectric API 35.

| Cenário | Resultado e evidência |
| --- | --- |
| Gênesis 1, início, menu, rolagem e (1) | Na 0.3.1 o link com todas abria só a principal. A 0.4.0 traz as quatro, com o seletor no menu. [Antes e depois](../../apps/android/build/etapa4/comparacao.html#p1) e [nota](../../apps/android/build/etapa4/comparacao.html#p5). |
| Gênesis 1,13 | Vulgata, seleção parcial, todas, toque no texto, retirada de duas e retorno à principal. A troca da principal mantém as outras escolhas. Virar a página pelo gesto após entrar pelo índice conserva o par. [Destaque e retorno](../../apps/android/build/etapa4/comparacao.html#p7). |
| Salmos 9,22 | `?compare=all&v=22` abre o 1 da segunda seção nas duas portuguesas. Na Vulgata e na Douay-Rheims, lê-se 22. [Prévia e endereço](../../apps/android/build/etapa4/comparacao.html#p8). |
| 1 Samuel 13,1 | Toques sobre (a) e (b) da original abrem destinos distintos. A segunda nota sobrevive à recriação da atividade. Seleção por toque longo em “Saul” restrita à original. [Notas](../../apps/android/build/etapa4/comparacao.html#p9) e [seleção manual de “filho”](../../apps/android/build/etapa4/comparacao.html#p20). |
| Gênesis 1 e Salmos 118 | De 800 para 1.280 dp mantém Gênesis 1,13. A redução de 1.280 para 510 dp conserva Salmos 118,100. O teste de conteúdo verifica 706 células, epígrafe e 176 versículos. [Janelas](../../apps/android/build/etapa4/comparacao.html#p16). |
| Deuteronômio 21, Jeremias 52 e Levítico 4 | Ausência do 20 na original, 21 alinhado e chamadas próprias de título e de sumário. Ao retirar a única edição com o 20, o 21 permanece visível sem destaque. [Lacuna](../../apps/android/build/etapa4/comparacao.html#p15), [retorno](../../apps/android/build/etapa4/comparacao.html#p21) e [notas](../../apps/android/build/etapa4/comparacao.html#p17). |

O APK de debug tem código 7 e 28.932.845 bytes. A [verificação do pacote](../../apps/android/build/etapa4/verificar.txt) comparou os 5.629 JSONs com a fonte, as três fontes Literata com os recursos do projeto e verificou os 5.336 capítulos. O `apksigner` confirmou a assinatura de teste. A [galeria](../../apps/android/build/etapa4/comparacao.html), o [pacote de evidências](../../apps/android/build/etapa4/evidencias-0.4.0.zip) e o APK são artefatos locais e podem desaparecer ao limpar a compilação.

O executor da [suíte geral no emulador](../../apps/android/build/etapa4/regressao.txt) informou 56 testes sem falha antes do ajuste de retorno em lacunas e biografias. O exercício de desempenho exige ativação separada. Depois do ajuste passaram os 62 testes locais, os três testes do tema web e [oito testes em modo avião](../../apps/android/build/etapa4/offline.txt), sete de comparação e um de primeira abertura. O lint terminou com cinco avisos de atualização de dependências e nenhum erro. Durante a troca, o fundo atrás do seletor pode ficar vazio por um instante enquanto as edições são carregadas.

Para repetir, use os [comandos do projeto](../../apps/android/README.md). Os casos de modelo estão em `ComparisonTest` e `ReaderComparisonTest`. `ReaderRenderTest` cobre as janelas e gera capturas. `ComparisonUiTest` exercita o toque, a seleção, as notas, a navegação e o compartilhamento no Android.

**Pendente.** Conferir TalkBack, tablet físico com rotação e janela dividida, fluidez e consumo em aparelhos de entrada. O teste de links usa o pacote local. A associação pública do domínio e o desempenho em produção continuam em aberto.
