# Salmos da liturgia em Figueiredo 1950

A citação brasileira `Sl 15(16),5.8.9-10.11` termina no verso 11. No [arquivo de 1950](../../edicoes/figueiredo/salmos/15.json) a última linha numerada é 10. Ela contém tanto o fim da penúltima estrofe quanto toda a última estrofe da [liturgia de 14/11/2027](https://diocesedeuberlandia.org.br/liturgia/2027-11-14/). Os dois trechos são separados na chamada de nota (12) e na frase que começa depois dela. A divisão vale para essa referência e mantém o texto da edição intacto.

## Da referência à linha do JSON

O [conversor](../../scripts/liturgia/salmos.mjs) recebe o número hebraico, em geral entre parênteses na citação brasileira. As letras A e B junto ao número do salmo identificam uma seção. Elas têm outra função junto ao número de um versículo. Em `Sl 18B(19),8`, a entrada é `mapPsalm(19, 8)` e o destino é o Salmo 18, versículo 8.

A saída usa os valores de `n` devolvidos por [readingVerses](../../src/utils/render.js). `numeroImpresso` serve para exibição quando a numeração recomeça dentro do capítulo. A epígrafe com `n: 0` fica fora dos intervalos.

| Salmo hebraico | Arquivo de 1950 | Numeração no arquivo |
| --- | --- | --- |
| 1–9 | 1–9 | Mesmos capítulos |
| 10 | 9 | O 9 bis recomeça em 1 no impresso. Os versos 1–18 têm âncoras 22–39 |
| 11–113 | 10–112 | Subtrair um do capítulo |
| 114 | 113 | Âncoras 1–8 |
| 115 | 113 | A segunda seção recomeça em 1 no impresso. Os versos 1–18 têm âncoras 9–26 |
| 116 | 114 e 115 | Versos 1–9 no 114 e 10–19 no 115, com os números mantidos |
| 117–146 | 116–145 | Subtrair um do capítulo |
| 147 | 146 e 147 | Versos 1–11 no 146 e 12–20 no 147, com os números mantidos |
| 148–150 | 148–150 | Mesmos capítulos |

A tabela indica os capítulos. A posição das inscrições e as divisões internas variam. O [quadro do Pe. Felix Just](https://catholic-resources.org/Bible/OT-Psalms.htm) dá os limites de referência da NABRE, que conta os títulos numerados, e a correspondência entre as duas séries. A [explicação em português](https://www.abiblia.org/ver.php?id=8785) contextualiza as diferenças. A [concordância da biblicalia](https://www.bombaxo.com/psalms-versification/) ajuda a localizar mudanças de limites, mas sua coluna latina segue o Saltério *iuxta hebraicum*. A aplicação a Figueiredo exige conferir o arquivo local.

- `mapPsalm(chapter, verse)` devolve `{chapter, verse}` quando a unidade de origem aponta para uma linha de destino.
- `mapPsalmRange(chapter, from, to)` devolve `{start, end}` com limites inclusivos. Pode atravessar arquivos ou reunir duas unidades. O último verso do Salmo 2, por exemplo, ocupa 2,12–13 em 1950.
- `null` significa que o argumento é inválido ou que o limite individual ainda precisa de conferência. Os blocos de `groups` impedem separar automaticamente trechos cujas frases mudam de verso entre tradições. Por exemplo, 115,1–2 em conjunto corresponde às âncoras 113,9–10, enquanto 115,1 isolado exige revisão.
- O retorno é uma indicação estrutural. A presença do número no JSON não garante que a estrofe comece ou termine ali. Uma inscrição pode compartilhar a linha com a oração, e a divisão da liturgia pode divergir mesmo com o mesmo número total de versos.

## Escolha dos trechos

Os [ajustes por citação](../../shared/liturgia/ajustes-salmos.json) preservam as estrofes e os saltos da fonte. Os [cortes por versículo](../../shared/liturgia/cortes-salmos.json) usam limites literais inclusivos em `texto`. A parte `corpo` começa após o título. Em `24ac`, as partes `a` e `c` são independentes e a parte intermediária fica de fora. Cada registro contém a justificativa e os endereços das páginas consultadas. A Diocese de Uberlândia e a Paróquia Nossa Senhora do Perpétuo Socorro são fontes secundárias. O cotejo aqui registra os limites dessas estrofes, sem certificar a transcrição da CNBB ou alterar o acervo.

| Salmo de 1950 | Páginas impressas dos cortes | Decisão |
| --- | --- | --- |
| 15 | 46, 47, 49 | Remover a inscrição, terminar em 2a e separar o verso final conforme a estrofe |
| 23 | 72–73 | Identificar o início da oração e o fim de 4ab |
| 24 | 73–74 | Distinguir as súplicas de 4, 5 e 7 conforme a data |
| 26 | 78–79 | Incluir o início de 6 na estrofe de 5 em [05/02/2027](https://diocesedeuberlandia.org.br/liturgia/2027-02-05/) |
| 50 | 147, 150 | Dividir 6a e 6bc e terminar em 21ab |
| 103 | 276–277, 279–280 | Separar título, 1ab, 2a, 24ac, 29bc e 35c |
| 117 | 313–315 | Reconhecer 16ab como o verso inteiro nos casos conferidos e delimitar 26, 27a e 28 |

No Salmo 94, as estrofes brasileiras consultadas terminam o verso 7 na imagem do rebanho. Os ajustes guardam essa correspondência com os versos inteiros de Figueiredo.

### Outros casos da primeira parte do Saltério

Os [cortes adicionais](../../shared/liturgia/cortes-iniciais.json) e os [ajustes correspondentes](../../shared/liturgia/ajustes-iniciais.json) incluem os limites e as páginas impressas de cada caso. Quatro referências da coleta diocesana terminam no meio da indicação da leitura. O complemento fica limitado à data em que foi conferido na Paróquia Nossa Senhora do Perpétuo Socorro.

| Dia e fonte complementar | Referência coletada | Trecho correspondente em 1950 |
| --- | --- | --- |
| [19/08/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-08-19) | Sl 22(23),1-3a | Sl 22,1-3a.3b-4.5.6 |
| [31/10/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-10-31) | Sl 41(42),2.3.5bc | Sl 41,2.3.5bcd |
| [17/11/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-11-17) | Sl 14(15),1a | Sl 14,1a e 2-3ab.3cd-4ab.5 |
| [26/12/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-12-26) | Sl 30(31),3c | Sl 30,3cd-4.6 e 8ab.16 e 17 |

O [Salmo 17 de 31/10/2027](https://nsraperpetuosocorro.com.br/liturgia?date=2027-10-31) repete imagens de proteção entre 3a e 3bc. A divisão segue os membros distintos do verso em 1950 e conserva cada frase uma vez. A adaptação cantada pode repetir ou deslocar imagens. Por isso a divisão em estrofes é aproximada nesse caso.

No [Salmo 59 de 22/06/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-06-22), 12a equivale ao 12 inteiro, e 12b–13 ocupa 13–14 em 1950. No Salmo 21, o rótulo 26b indica apenas o cumprimento dos votos em [03/11/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-11-03) e abrange também o louvor na assembleia em [25/04/2027](https://nsraperpetuosocorro.com.br/liturgia?date=2027-04-25).

## Divergências entre a citação e a estrofe

- Em [02/06/2027](https://nsraperpetuosocorro.com.br/liturgia?date=2027-06-02) o Salmo 24 inclui no corpo da estrofe uma continuação de 5 que excede o limite habitual de 5ab. A primeira estrofe ainda alcança a primeira frase do verso 4 em Figueiredo. O impresso de 1950 tem “amigos” no verso 3, uma diferença de redação preservada no recorte.
- Nas páginas da diocese de [14/12/2026](https://diocesedeuberlandia.org.br/liturgia/2026-12-14/) e [13/12/2027](https://diocesedeuberlandia.org.br/liturgia/2027-12-13/) faltam segmentos de 4bc, 5ab e 7bc. Em 23 de dezembro dos dois anos falta o final de 5ab. A Paróquia Nossa Senhora do Perpétuo Socorro publica esses membros em [14/12/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-12-14), [23/12/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-12-23), [13/12/2027](https://nsraperpetuosocorro.com.br/liturgia?date=2027-12-13) e [23/12/2027](https://nsraperpetuosocorro.com.br/liturgia?date=2027-12-23). A seleção leva em conta a data e a referência completa.
- Em [19/04/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-04-19) o Salmo 15 inclui em 2a a segunda frase sobre os bens, ausente em [29/03/2027](https://diocesedeuberlandia.org.br/liturgia/2027-03-29/). Em [01/10/2026](https://nsraperpetuosocorro.com.br/liturgia?date=2026-10-01) o Salmo 26 inclui a invocação final de 9 em 9abc, enquanto [05/02/2027](https://nsraperpetuosocorro.com.br/liturgia?date=2027-02-05/) a omite. Esses cortes são específicos da citação.

Para ampliar a cobertura, consultar a estrofe do dia, conferir o trecho de 1950 e registrar as novas âncoras com sua fonte. O refrão, as adaptações do lecionário e outras edições precisam de tratamento próprio.

Os [testes](../../tests/liturgia-salmos.test.js) verificam os limites numéricos nos 150 arquivos, a existência e a unicidade de cada marcador e a ordem das estrofes. Execute `node --test tests/liturgia-salmos.test.js`.
