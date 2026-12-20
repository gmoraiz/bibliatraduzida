# Gênesis 1 no leitor Android

Registro da versão 0.1.0. A [etapa 2.1](navegacao.md) amplia a leitura às quatro edições e registra os testes posteriores no emulador.

[Projeto e comandos](../../apps/android/README.md) · [Cenários de paridade](paridade.md) · [Recursos](recursos.md)

## Escopo da etapa 1

O Android abre diretamente [Gênesis 1 de Pe. Figueiredo (1950)](../../edicoes/figueiredo/genesis/1.json). Antes desta etapa não havia projeto Android nem tela anterior para comparar. A referência local foi o checkout `f92d6fef`, com o último commit de `edicoes/` em `f091af42`. A revisão implantada no [site publicado](https://bibliatraduzida.com/figueiredo/genesis/1/) não foi identificada pelo servidor. Comparei os 31 textos visíveis, inclusive os sinais das nove chamadas, com o arquivo local.

| Cenário | Web publicada | Decisão no Android |
| --- | --- | --- |
| L01, L02 | Literata em 18 px no celular e 19 px em janela ampla. Gênesis em rubrica, capítulo centralizado, sumário em itálico e algarismos na margem. | 18/30 sp e 19/31 sp, com coluna central limitada e escala de texto do sistema. Filetes e losango marcam o título e o fim da leitura. |
| N01 | Rolar 1.250 px e voltar 180 px mantém o cabeçalho fora da tela. | A barra se recolhe ao avançar e reaparece na inversão. Mostra edição e referência no meio do texto para orientar sem voltar ao topo. |
| R01, R02, R04 | A nota (1) abre embaixo no celular e junto à chamada na janela ampla. Ao fechar, a chamada recebe foco novamente. | A chamada permanece na linha de base e há uma ação acessível no texto. A folha modal usa um título fixo, fechamento de 48 dp, rolagem independente, indicador e esmaecimento. Mantivemos a folha em todas as larguras nesta etapa para testar uma única forma de retorno. |
| O01 | O PWA precisa de preparação antes da primeira visita offline. | A leitura usa o asset instalado. Não há seletor de edição, download, comparação, navegação entre livros nem visualizador de PDF nesta versão. |

## Evidência na web

Chrome em perfil temporário, com rede, escala padrão, sem histórico inicial. Conferi 390 × 844, 800 × 1.024 e 1.280 × 800 px, em claro e escuro, com a nota (1) fechada e aberta. Após rolar a nota até o fim e fechá-la, o foco voltou à chamada nas seis combinações. O primeiro versículo permaneceu a 298,97 px do topo no celular e a 312,28 px nas duas janelas maiores. As capturas locais ficam em `apps/android/build/evidencias/web-*.png`.

## Evidência no Android

Compilei os APKs de debug do leitor e dos testes instrumentados com JDK 21, Gradle 9.4.1, AGP 9.2.0 e SDK 37.0. A versão 0.1.0 admite Android a partir da API 23. O APK de debug desta execução tem 11.956.565 bytes. Esse valor inclui o código de depuração e não estima o download de produção.

- `apksigner verify` confirmou a assinatura de debug e `aapt dump badging` confirmou a atividade inicial e a ausência da permissão de internet. Conferi no ZIP que o único arquivo de `assets/edicoes/` é idêntico ao capítulo de 13.418 bytes. As três fontes e o aviso OFL coincidem com os arquivos locais. Não há PDFs.
- Passaram quatro testes de texto, um das duas paletas e seis da interface. Os três testes de `node --test tests/tema.test.js` também passaram. O Lint não registrou erros e indicou cinco versões mais recentes de dependências e do Gradle. Mantive as versões testadas.
- Usei Robolectric com gráficos nativos, API 35 e densidade mdpi. Conferi o capítulo claro e escuro em 390 × 844, o claro em 800 × 1.024 e o escuro em 1.280 × 800. Na abertura da nota (1), os dois parágrafos aparecem separados. Rolei até o fim, fechei pelo botão, confirmei a coordenada inicial do versículo e reabri no início da nota. As ações de acessibilidade das nove chamadas levaram aos rótulos e conteúdos esperados.
- No meio do capítulo, avancei com um gesto de 600 ms e inverti o sentido por 30% da altura da lista. A barra voltou com “Gênesis 1” e “Pe. Figueiredo (1950)” sem levar ao topo. Recriei a atividade com escala de fonte 1,6 e confirmei a preferência escura, a numeração e a abertura da nota. Um espaço inquebrável aplicado na apresentação evitou que o sinal (4) ficasse sozinho em uma linha.

As capturas do teste local ficam em `apps/android/app/build/screenshots/`. O comparativo desta sessão está em `apps/android/build/evidencias/comparacao.html`. Esses artefatos locais são ignorados pelo Git. O teste de renderização produz as imagens do aplicativo. A coleta da web e a montagem do comparativo são verificações separadas.

## Próximas verificações

O AVD `Pixel_API_37` existe, mas o emulador informou ausência de aceleração de CPU. A tentativa de execução por software encerrou antes de conectar ao ADB. Nenhum componente de sistema foi instalado ou reconfigurado. Os três testes instrumentados foram compilados e aguardam execução. Repetir num AVD funcional ou aparelho físico a instalação limpa em modo avião, a inversão curta do gesto, a rolagem e o fechamento por Voltar, toque fora e arrasto, a retomada de foco com TalkBack e a recriação da tela durante a leitura. Incluir barras do sistema, rotação, janela dividida e medições de tempo e memória.

Antes de ampliar o APK, gerar e validar os índices do acervo e testar a navegação entre capítulos, preservando edição, posição e preferências. Manter como pendências próprias os formatos editoriais ausentes em Gênesis 1 e os fluxos de comparação, mídia e atualização.
