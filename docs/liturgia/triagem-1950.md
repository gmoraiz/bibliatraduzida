# Triagem das referências litúrgicas em Figueiredo 1950

[Plano da liturgia diária](../plano-liturgia-diaria.md) · Levantamento de 27/12/2026

Este levantamento mede a numeração direta do Ambo antes dos ajustes. O [cruzamento atual](README.md) usa os formulários brasileiros e conserva o Ambo para comparação. As [pendências da edição](pendencias-1950.md) já consideram os cortes e as mudanças de numeração.

**O que acontece se o leitor usar diretamente os números do Ambo?** Em 249 datas, ao menos um limite de versículo não seria encontrado. Esta lista indica por onde começar a conferir a correspondência com Figueiredo 1950. Ela não certifica o calendário, os textos ou os recortes e não aponta erros de transcrição.

| Medida | 2026 | 2027 | Total |
| --- | ---: | ---: | ---: |
| Dias em sequência, com referências | 365 | 365 | 730 |
| Entradas de leitura, incluindo salmos e cânticos | 1.178 | 1.178 | 2.356 |
| Entradas com limites numéricos interpretados | 1.174 | 1.176 | 2.350 |
| Entradas separadas por grafia ou notação | 4 | 2 | 6 |
| Entradas com ao menos um limite ausente no mesmo capítulo | 130 | 129 | 259 |
| Dessas, entradas em Salmos | 123 | 115 | 238 |
| Dias com ao menos um limite ausente | 125 | 124 | 249 |
| Dias com ao menos uma letra de subdivisão na citação | 203 | 200 | 403 |

## Como foram contados

1. Usar os arquivos anuais de [2026](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2026.json) e [2027](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2027.json) de `ordinary/brazil`, revisão `af4a22a4014e` do [Ambo](https://github.com/igorlaguiar/ambo-liturgical-calendars). Verificar a sequência de `days[].date`. Contar cada `readings[]` uma vez, mesmo quando `citation` traz mais de uma alternativa. Procurar dígito imediatamente seguido por letra para estimar os dias com subdivisões.
2. Ler os 73 livros e os 1.334 capítulos de `figueiredo` do [índice do acervo](../../edicoes/index.json), revisão local `52a5ccf2`. Listar os `n` positivos de [`readingVerses`](../../src/utils/render.js) de cada capítulo. O teste usa números lógicos, inclusive a segunda seção de Salmos 9.
3. Associar os nomes dos livros ao [catálogo](../../src/data/catalog.js). Separar alternativas, listas, intervalos e mudanças de capítulo na notação da fonte. Nos livros de capítulo único, usar o capítulo 1 se omitido. Aceitar sufixos de `a` a `h` e ignorá-los **apenas neste teste numérico**. Separar as seis entradas abaixo sem tentar corrigi-las.
4. Sem converter a versificação, procurar o número inicial e o final de cada trecho no capítulo de mesmo número. Contar a entrada uma vez se qualquer extremo falhar. O teste de letras é independente, portanto as duas contagens podem se sobrepor.

**Uma coincidência numérica ainda pode levar ao trecho errado.** Em 27/12/2026 todos os números da primeira leitura do Ambo existem em Eclesiástico 3, mas a [indicação brasileira](https://diocesedeuberlandia.org.br/liturgia/2026-12-27/) usa outra numeração. Há também diferenças de calendário que este teste não detecta. O [plano](../plano-liturgia-diaria.md) documenta o caso de São Pedro e São Paulo.

## Seis entradas separadas antes da verificação

| Data | Citação na fonte | Conferir |
| --- | --- | --- |
| 26/02/2026 | `Esther C:12, 14-16, 23-25` | Onde aparece a seção grega C em Ester na edição de 1950. |
| 26/04/2026 | `Ps 23: 1-3a, 3b4, 5, 6` | O separador em `3b4`. |
| 04/11/2026 | `Phiippians 2:12-18` | A grafia do livro em relação ao identificador de Filipenses. |
| 06/12/2026 | `Ps 85:9-10-11-12, 13-14` | A divisão das estrofes com hífens sucessivos. |
| 18/02/2027 | `Esther C:12, 14-16, 23-25` | A correspondência da mesma seção de Ester. |
| 22/09/2027 | `Tobit 13:2, 3-4a, 4befghn, 7-8` | O sufixo `4befghn` no cântico de Tobias. |

## 21 ocorrências fora de Salmos

Os links abrem o capítulo de mesmo número em 1950 ou o índice, se esse capítulo não existir. Conferir os limites com a fonte brasileira antes de registrar a correspondência.

| Referência na fonte | Consulta em 1950 | Limite ausente | Datas |
| --- | --- | --- | --- |
| `Isa 8:23-9:3` | [Isaías 8](../../edicoes/figueiredo/isaias/8.json) | v. 23 | 25/01/2026 |
| `Mark 4:35-41` | [Marcos 4](../../edicoes/figueiredo/marcos/4.json) | v. 41 | 31/01/2026, 30/01/2027, 20/06/2027 |
| `Acts 14:19-28` | [Atos 14](../../edicoes/figueiredo/atos-dos-apostolos/14.json) | v. 28 | 05/05/2026, 27/04/2027 |
| `2 Thess 2:1-3a, 14-17` | [2 Tessalonicenses 2](../../edicoes/figueiredo/2-tessalonicenses/2.json) | v. 17 | 25/08/2026 |
| `1 Thess 4:13-18` | [1 Tessalonicenses 4](../../edicoes/figueiredo/1-tessalonicenses/4.json) | v. 18 | 08/11/2026, 30/08/2027 |
| `Zechariah 2:14-17` | [Zacarias 2](../../edicoes/figueiredo/zacarias/2.json) | v. 14, 17 | 12/12/2026, 16/07/2027 |
| `Malachi 3:1-4, 23-24` | [Malaquias 3](../../edicoes/figueiredo/malaquias/3.json) | v. 23, 24 | 23/12/2026, 23/12/2027 |
| `Mark 9:41-50` | [Marcos 9](../../edicoes/figueiredo/marcos/9.json) | v. 50 | 20/05/2027 |
| `Gen 32:23-33` | [Gênesis 32](../../edicoes/figueiredo/genesis/32.json) | v. 33 | 06/07/2027 |
| `Gen 49:29-32; 50:15-26a` | [Gênesis 50](../../edicoes/figueiredo/genesis/50.json) | v. 26 | 10/07/2027 |
| `Exod 40:16-21, 34-38` | [Êxodo 40](../../edicoes/figueiredo/exodo/40.json) | v. 38 | 29/07/2027 |
| `Matt 17:22-27` | [Mateus 17](../../edicoes/figueiredo/mateus/17.json) | v. 27 | 09/08/2027 |
| `Zechariah 2:5-9, 14-15a` | [Zacarias 2](../../edicoes/figueiredo/zacarias/2.json) | v. 14, 15 | 25/09/2027 |
| `Malachi 3:13-20b` | [Malaquias 3](../../edicoes/figueiredo/malaquias/3.json) | v. 20 | 07/10/2027 |
| `Joel 4:12-21` | [Joel 4](../../edicoes/figueiredo/joel/index.json) | capítulo 4 | 09/10/2027 |

## 238 ocorrências em Salmos

As linhas agrupam os 47 números de salmo com pelo menos um limite ausente. A primeira coluna abre o arquivo que seria consultado **sem conversão**. O intervalo da segunda coluna descreve esse arquivo. As datas estão em dia/mês. Mesmo em salmos que não aparecem nesta tabela, é preciso confirmar a numeração.

| Nº na fonte | Números no arquivo de 1950 | 2026 | 2027 |
| ---: | --- | --- | --- |
| [10](../../edicoes/figueiredo/salmos/10.json) | 1–8 | 18/07 | — |
| [18](../../edicoes/figueiredo/salmos/18.json) | 1–15 | 06/02, 25/10 | 07/08, 31/10 |
| [19](../../edicoes/figueiredo/salmos/19.json) | 1–10 | 23/02, 04/04, 02/07, 30/11 | 16/01, 15/02, 28/02, 27/03, 29/05, 23/07, 26/09, 30/09, 30/11 |
| [22](../../edicoes/figueiredo/salmos/22.json) | 1–6 | 29/03, 03/11 | 21/03, 25/04 |
| [25](../../edicoes/figueiredo/salmos/25.json) | 1–12 | 23/12 | 28/11, 23/12 |
| [27](../../edicoes/figueiredo/salmos/27.json) | 1–9 | 25/01, 30/03, 17/04, 01/10, 04/11, 04/12 | 22/03, 09/04, 31/08, 04/11, 03/12 |
| [31](../../edicoes/figueiredo/salmos/31.json) | 1–11 | 04/03, 03/04, 21/04, 17/06, 26/12 | 01/02, 24/02, 26/03, 13/04 |
| [37](../../edicoes/figueiredo/salmos/37.json) | 1–23 | 11/02, 04/09, 10/11 | 29/01, 18/05, 09/07 |
| [40](../../edicoes/figueiredo/salmos/40.json) | 1–14 | — | 21/01, 19/10 |
| [44](../../edicoes/figueiredo/salmos/44.json) | 1–18 | 15/01 | — |
| [45](../../edicoes/figueiredo/salmos/45.json) | 1–12 | 16/08, 09/09, 12/10 | 15/08, 12/10 |
| [50](../../edicoes/figueiredo/salmos/50.json) | 1–21 | 19/01, 03/03, 29/06, 13/07, 20/07 | 23/02, 25/05 |
| [51](../../edicoes/figueiredo/salmos/51.json) | 1–11 | 31/01, 18/02, 20/02, 22/02, 25/02, 14/03, 16/06, 10/07, 15/08, 20/08 | 10/02, 12/02, 17/02, 06/03, 14/03, 03/08 |
| [52](../../edicoes/figueiredo/salmos/52.json) | 1–7 | — | 01/09 |
| [56](../../edicoes/figueiredo/salmos/56.json) | 1–12 | 22/01, 19/09 | — |
| [59](../../edicoes/figueiredo/salmos/59.json) | 1–14 | 29/07 | — |
| [60](../../edicoes/figueiredo/salmos/60.json) | 1–9 | 22/06 | — |
| [66](../../edicoes/figueiredo/salmos/66.json) | 1–8 | 23/04, 10/05 | 15/04, 11/08 |
| [69](../../edicoes/figueiredo/salmos/69.json) | 1–6 | 01/04, 21/06, 31/07, 01/08 | 24/03, 13/07, 02/10, 01/11 |
| [71](../../edicoes/figueiredo/salmos/71.json) | 1–20 | 06/06 | — |
| [74](../../edicoes/figueiredo/salmos/74.json) | 1–11 | 27/06 | — |
| [78](../../edicoes/figueiredo/salmos/78.json) | 1–13 | 13/08, 14/09 | 21/07, 01/08, 14/09 |
| [80](../../edicoes/figueiredo/salmos/80.json) | 1–17 | 04/10, 29/11 | 11/12, 19/12 |
| [81](../../edicoes/figueiredo/salmos/81.json) | 1–8 | 13/02, 13/03 | 05/03, 30/05, 30/07, 02/08 |
| [86](../../edicoes/figueiredo/salmos/86.json) | 1–7 | 19/07 | 06/10 |
| [89](../../edicoes/figueiredo/salmos/89.json) | 1–17 | 16/01, 20/01, 28/01, 19/03, 30/04, 20/06, 28/06, 20/12, 24/12 | 19/03, 22/04, 24/12 |
| [90](../../edicoes/figueiredo/salmos/90.json) | 1–16 | 24/09, 26/09 | 26/08, 10/10 |
| [92](../../edicoes/figueiredo/salmos/92.json) | 1–5 | — | 13/06 |
| [94](../../edicoes/figueiredo/salmos/94.json) | 1–11 | 17/02, 15/07 | 30/10 |
| [96](../../edicoes/figueiredo/salmos/96.json) | 1–12 | 29/05, 25/08, 24/11, 31/12 | 30/08, 07/12, 31/12 |
| [97](../../edicoes/figueiredo/salmos/97.json) | 1–9 | — | 27/08, 09/10, 27/12 |
| [99](../../edicoes/figueiredo/salmos/99.json) | 1–5 | — | 09/06, 28/07 |
| [102](../../edicoes/figueiredo/salmos/102.json) | 1–22 | 04/08 | 27/09 |
| [106](../../edicoes/figueiredo/salmos/106.json) | 1–43 | — | 16/08 |
| [107](../../edicoes/figueiredo/salmos/107.json) | 1–14 | — | 20/06 |
| [115](../../edicoes/figueiredo/salmos/115.json) | 10–19 | 04/05, 07/07 | 26/04, 01/07 |
| [116](../../edicoes/figueiredo/salmos/116.json) | 1–2 | 12/01, 02/04, 12/09 | 21/02, 25/03, 17/04, 27/05, 12/09 |
| [119](../../edicoes/figueiredo/salmos/119.json) | 1–7 | 07/02, 15/02, 16/02, 28/02, 20/04, 05/06, 26/07, 03/08, 11/08, 31/08, 22/09, 23/09, 03/10, 13/10, 13/11, 20/11 | 20/02, 12/04, 19/05, 21/05, 08/06, 22/10, 11/11, 15/11 |
| [122](../../edicoes/figueiredo/salmos/122.json) | 1–4 | 06/05, 24/10, 06/11 | 28/04, 29/11 |
| [124](../../edicoes/figueiredo/salmos/124.json) | 1–5 | 28/12 | 12/07, 20/10, 28/12 |
| [126](../../edicoes/figueiredo/salmos/126.json) | 1–5 | 25/07 | 20/09, 24/10, 26/10, 05/12 |
| [130](../../edicoes/figueiredo/salmos/130.json) | 1–3 | 27/02, 22/03 | 19/02, 06/06, 05/10, 14/10 |
| [132](../../edicoes/figueiredo/salmos/132.json) | 1–3 | 29/01, 09/02, 19/06 | — |
| [136](../../edicoes/figueiredo/salmos/136.json) | 1–9 | — | 17/07, 13/08 |
| [139](../../edicoes/figueiredo/salmos/139.json) | 1–14 | 24/06, 10/09, 06/10 | 24/06 |
| [145](../../edicoes/figueiredo/salmos/145.json) | 1–10 | 18/03, 05/05, 02/08, 24/08, 01/09, 05/09, 20/09, 10/12 | 10/03, 27/04, 25/07, 24/08, 07/09, 18/10, 06/11, 09/12 |
| [147](../../edicoes/figueiredo/salmos/147.json) | 12–20 | 05/12 | 07/02, 04/12 |

## Crédito dos dados

A triagem usa metadados do [Ambo Liturgical Calendars](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/LICENSE). Segue o aviso de licença dos dados de origem.

```text
MIT License

Copyright (c) 2026 Igor Aguiar

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
