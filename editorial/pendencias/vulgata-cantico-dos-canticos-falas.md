# Exibir os nomes dos interlocutores da Vulgata em Cântico dos Cânticos

- Estado: concluido
- Prioridade: normal
- Edição: vulgata
- Livro: cantico-dos-canticos
- Capítulos: 1-8

## Resolução

O [leitor](../../src/utils/render.js) preserva os sinais angulares das 42 indicações de voz como texto na leitura, na comparação e na conversão para texto simples. Os 116 versículos mantêm a grafia da [revisão 146814](https://la.wikisource.org/w/index.php?oldid=146814). O [teste de regressão](../../tests/render-cantico.test.js) confere as cinco formas e o itálico editorial.

Texto conferido no Chrome local na leitura e na comparação entre a Douay-Rheims e a Vulgata.

## Registro anterior à correção

Em 12 de dezembro de 2026, os [oito capítulos](../../edicoes/vulgata/cantico-dos-canticos/) coincidiram integralmente com a extração de [Canticum Canticorum, revisão 146814](https://la.wikisource.org/w/index.php?oldid=146814). Foram conferidos os 116 versículos, os sumários, a ausência de rodapés, os links e as oito âncoras Caput_1 a Caput_8.

O leitor trata os nomes delimitados por sinais angulares como HTML. Em Ct 1,1, o Chrome local exibiu «Osculetur» sem o nome «Sponsa» que consta do JSON. Há 42 indicações desse tipo no livro, incluindo Sponsus, Chorus, Chorus Fratrum e Chorus Adolescentularum. Preservar os nomes como texto visível e testar a leitura e a comparação sem afetar as marcações editoriais. A revisão não alterou o texto latino nem o leitor.
