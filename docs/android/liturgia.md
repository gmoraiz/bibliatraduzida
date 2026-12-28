# Liturgia diária no Android

[Inventário I07](recursos.md) · [Roteiro de comparação](paridade.md) · [Galeria local](../../apps/android/build/liturgia/conferencia.html) · [APK de teste](../../apps/android/app/build/outputs/apk/debug/app-debug.apk)

## Acesso e retomada

O aplicativo abre na passagem salva. Assim que o capítulo fica disponível, **Liturgia de hoje** mostra o nome da celebração da data local. Toque no aviso para abrir as leituras ou no X para dispensá-lo pelo restante do dia. Se a pessoa apenas aguardar, o aviso sai em oito segundos, respeitando o tempo maior definido na acessibilidade do Android. Uma borda suave de 2 dp percorre o cartão no sentido horário durante esse prazo, a partir do centro superior. O aviso volta em cada nova abertura do leitor, inclusive ao voltar dos Recentes, mesmo que a pessoa já tenha consultado a liturgia. Só o X o dispensa até o dia seguinte. Links diretos e recriações da atividade não reiniciam o aviso.

O cartão fica no canto inferior direito da área segura. No telefone, ocupa quase a largura toda. A posição deixa o cabeçalho e a dica da primeira abertura livres, sem deslocar o versículo salvo. O aviso se sobrepõe temporariamente às últimas linhas visíveis. **Menu → Liturgia diária** permanece disponível no leitor, no índice do livro e no índice da edição.

O leitor usa a edição Pe. Figueiredo (1950) nesta consulta. Toque na data para abrir o calendário do Material 3. Escolha a data na grade ou digite pelo ícone de lápis e confirme em **OK**. **Hoje** abre a data local diretamente. Se o dia mudar com a liturgia de hoje aberta, um atalho oferece as novas leituras. O texto em curso permanece na tela.

Use as setas ou deslize no texto para a esquerda para avançar um dia e para a direita para retroceder. A virada usa o mesmo gesto do capítulo. Um recuo deliberado cancela a prévia. **Voltar** do Android percorre o histórico de datas e celebrações da consulta e retorna à tela anterior. **Menu → Voltar à leitura** retorna diretamente à passagem. Toque na referência ou na seta ao lado dela para abrir o capítulo na Bíblia. Essa ação muda a passagem salva e destaca o primeiro versículo do trecho quando disponível. Voltar desse capítulo recupera a liturgia.

## Calendário e textos offline

O [gerador do Android](../../apps/android/scripts/liturgia.mjs) usa o mesmo [calendário nacional](../../scripts/liturgia/calendario.mjs) e o mesmo [Lecionário](../../scripts/liturgia/lecionario.mjs) da web. O Gradle agrupa os anos de 1970 a 9999 pela data da Páscoa, duração do ano e ciclos dominical e ferial. Os anos com transferências extraordinárias têm modelos próprios. A abertura só consulta o título no calendário. As referências são carregadas ao abrir a tela.

Os versículos e as notas vêm da revisão do acervo ativa no leitor. Antes de recortar um versículo, o aplicativo verifica a assinatura do texto integral e os limites em UTF-16. Se uma atualização alterar esse texto, o trecho afetado mostra um aviso. Uma referência pendente conserva o contexto e o acesso ao capítulo indicados no índice. A consulta às fontes externas exige rede. Alterações no calendário e nos limites dos recortes chegam com um novo APK.

## Comparação com a web

Base local do site em `7a7ce17e`, árvore de `edicoes/` em `4fc24441`. Usei a Literata empacotada no Android também no navegador de teste. A [galeria](../../apps/android/build/liturgia/conferencia.html) fica na pasta temporária de build.

| Cenário | Evidência e resultado |
| --- | --- |
| Abertura e menu | Pixel API 37 em modo avião, Gênesis 1 de 1950. [Abertura antes e depois](../../apps/android/build/liturgia/par-0.png) e [menu antes e depois](../../apps/android/build/liturgia/par-1.png). O site oferece a liturgia na página inicial. No Android, o aviso e o menu evitam acrescentar uma etapa antes da leitura. |
| 27/12/2026 | [Sagrada Família, ano B](../../apps/android/build/liturgia/par-5.png). Quatro blocos, salto em Eclo 3 e término no trecho de 17a. [Salmo 127](../../apps/android/build/liturgia/par-6.png) com três estrofes. Abrir a nota (2), fechar, ir à primeira leitura e abrir Eclesiástico 3,3. A consulta preserva Gênesis 1 da Vulgata até abrir o capítulo. |
| Datas e celebrações | [Calendário e Salmo no Pixel](../../apps/android/build/liturgia/par-3.png). No teste Compose, ir a 29/02/2028 e tocar em Hoje. Em 28/06/2026, mudar da missa do dia para a vigília e avançar para o dia 29. Em 13/06/2026, escolher Santo Antônio em tema escuro com fonte a 150% e a 200%. |
| Leituras longas e janelas amplas | Abrir a última das 17 leituras da Vigília Pascal em 04/04/2026 e as quatro opções de Natal em 25/12/2026. Em largura reduzida ou com texto ampliado, os atalhos podem abrir em lista para acomodar os nomes. |
| Links | O filtro reconhece `/liturgia/`, inclusive com `data`, `celebracao` e `#leitura-2`. O compartilhamento envia a data e a celebração. Como na web, a missa escolhida não integra o endereço. O ensaio no Pixel indicou o pacote de destino. A [verificação pública do domínio](passagens.md#associação-pública-do-domínio) é independente desse ensaio. |

As capturas comparativas usam 390 × 844, 800 × 1.024 e 1.280 × 800, em px na web e dp no Robolectric. Para verificar o redimensionamento, abra o Evangelho de Santo Antônio em 13/06/2026, gire o tablet e reduza a janela para 510 × 800 dp. Confira a aba ativa e Lc 10,1-9 em [paisagem](../../apps/android/app/build/screenshots/liturgia-paisagem.png) e na [janela estreita](../../apps/android/app/build/screenshots/liturgia-dividida.png).

### Ajustes do leitor e da navegação por dia

Na [comparação do aviso de liturgia](../../apps/android/build/liturgia/borda.html), Gênesis 1 em 390 dp mostra a borda nos dois temas e em três momentos da contagem. O traço usa a cor de destaque do tema com 38% de opacidade. No Robolectric, a terceira entrada do dia voltou a exibir o aviso após duas saídas por tempo. O X impediu a reabertura no mesmo dia. A web mantém o atalho na página inicial porque o leitor web não é a tela de entrada padrão.

Na [comparação dos títulos](../../apps/android/build/liturgia/titulos.html), o Android usa Literata seminegrito de 28 sp nos títulos de capítulo e celebração e de 18 sp nas referências e subtítulos da liturgia. Em 390 dp com fonte a 200%, **Imaculado Coração da Bem-aventurada Virgem Maria** passou de quatro para três linhas. Em Gênesis 1, o nome do livro, a edição e o texto dos versículos mantêm os tamanhos anteriores. A web preserva a tipografia própria.

A [galeria de comparação](../../apps/android/build/liturgia/ajustes.html) reúne o site local, o APK anterior e a versão ajustada, com o mesmo acervo. A web conserva a barra, o calendário próprio e os links em coluna. No Android, a barra sem seta nem divisor usa a hierarquia do leitor. A data adota a caixa alta do livro quando cabe em uma linha. A celebração usa a Literata de **Capítulo 1**. O menu destaca a liturgia na primeira posição.

- Na [comparação dos atalhos de capítulo](../../apps/android/build/liturgia/setas.html), a referência de 27/12/2026 abre Eclesiástico 3,3. Em 28/12/2026 a seta acompanha cada subtítulo da primeira leitura. **1 João 1** abre no versículo 5 e **1 João 2** no versículo 1. A seta indica navegação no próprio aplicativo. Em 03/03/2050, o aviso de correspondência em revisão conserva o acesso a Ester 14 pelo nome do capítulo.
- No Pixel API 37, arrastar à esquerda no texto de 28/12/2026 abre o dia 29. Arrastar à direita retorna ao dia 28. No teste de interface, um arrasto curto em 27/12 e um recuo em 01/01/1970 mantêm a data.
- Em 28/02/2028, selecionar 29, confirmar, reabrir e cancelar mantém o dia 29. **Hoje** recupera a data local. A seleção usa a data civil em UTC para evitar que o fuso altere o dia escolhido.

O teste de 510 dp simula a área disponível. Faltam a conferência com TalkBack e o uso real em tela dividida em aparelho físico.
