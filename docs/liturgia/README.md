# Da liturgia do dia a Figueiredo 1950

[Consulta por data e projeção para 2050](calendario.md) · [Dez datas com ressalvas](pendencias-1950.md) · [Numeração dos Salmos](salmos.md) · [Plano da página web](../plano-liturgia-diaria.md) · [Dados e regras](../../shared/liturgia/)

A [consulta por data](calendario.md) calcula a celebração e seleciona as leituras em uma tabela por ciclo. Esta página detalha a correspondência das **730 datas de referência de 2026 e 2027** com os [capítulos da edição de 1950](../../edicoes/figueiredo/). Cada missa conserva sua própria sequência de leituras e salmos. O texto continua no acervo. A [página de leitura](../../src/pages/liturgia.astro) oferece uma projeção para uso pessoal, sem alterar os capítulos.

## O que já se pode consultar

| Estado | 2026 | 2027 | Total | Significado para a revisão |
| --- | ---: | ---: | ---: | --- |
| `numerico` | 1.073 | 1.052 | 2.125 | O livro, os capítulos e os números existem. Pode haver cortes individuais documentados. A correspondência completa do conteúdo ainda precisa de cotejo. |
| `conferido` | 132 | 147 | 279 | Há um ajuste específico para a citação brasileira, com justificativa e fontes. A conferência diz respeito aos limites da passagem. |
| `ampliado` | 1 | 2 | 3 | A seleção inclui texto adicional de 1950 para preservar o sentido. Exige aviso e decisão editorial. |
| `parcial` | 0 | 2 | 2 | Há uma seleção disponível e uma lacuna identificada em Sl 80,6b. |
| `pendente` | 1 | 4 | 5 | A leitura inteira fica bloqueada. A referência, os pontos já identificados e o motivo permanecem disponíveis. |
| **Blocos** | **1.207** | **1.207** | **2.414** | Uma ocorrência de uma leitura ou de um salmo em um formulário. |

Há cortes literais em 567 blocos, incluindo a retirada de títulos. O controle de revisão acompanha 360 versículos distintos no conjunto dos ciclos. Nenhuma parte solicitada nos dois calendários caiu na regra automática de exibir o versículo inteiro por falta de limite. As [dez ressalvas explícitas](pendencias-1950.md) são decisões documentadas. Uma seleção sem aviso ainda pode conter uma diferença de sentido ou de divisão de estrofe, especialmente no estado `numerico`.

## Como reproduzir

Na raiz do projeto, com Node.js 24, execute os comandos abaixo. Os dados de entrada já estão em [fontes](../../shared/liturgia/fontes/). A geração e os testes funcionam sem rede.

```sh
node scripts/liturgia/cruzar.mjs
node --test tests/liturgia*.test.js
```

O [gerador](../../scripts/liturgia/cruzar.mjs) cria arquivos de trabalho em `material/liturgia-1950/`. Essa pasta é ignorada pelo Git. O CSV usa UTF-8 e ponto e vírgula como separador.

| Arquivo | Uso |
| --- | --- |
| `indice.csv` | Filtrar as 2.414 ocorrências por data, celebração, tipo, referência, livro e estado. A coluna dos limites contém os endereços em 1950. |
| `2026.json` e `2027.json` | Consultar os dias, formulários, grupos, versículos, limites, assinaturas e fontes. |
| `pendencias-2026.json` e `pendencias-2027.json` | Conferir as seleções com avisos, inclusive lacunas internas e correspondências parciais. |

Para inspecionar uma data com o módulo de preparação, sem carregar o texto de outras edições, use este exemplo em Node.js a partir da raiz.

```js
import { obterLiturgia } from './scripts/liturgia/liturgia.mjs';
import { recortar } from './scripts/liturgia/cruzar.mjs';

const domingo = obterLiturgia('2026-12-27');
const primeira = domingo.formularios.dia[0];
const ultimo = primeira.versiculos.at(-1);
console.log(primeira.referencia, primeira.estado);
console.log(recortar(primeira.livro, ultimo));
```

Em produção, o navegador poderá consultar o índice gerado por data local e buscar somente os capítulos necessários. O módulo Node usado na preparação acessa o sistema de arquivos e fica fora do código do navegador.

## Exemplo de 27/12/2026

A [Diocese de Uberlândia](https://diocesedeuberlandia.org.br/liturgia/2026-12-27/) publica a primeira leitura com a numeração brasileira e a grega. A [CNBB](https://www.cnbb.org.br/sagrada-familia-de-jesus-maria-e-jose/) também registra as duas séries. O [impresso de 1950, volume VI, pp. 198–200](../../edicoes/figueiredo/eclesiastico/3.pdf#page=2) permite localizar a quebra de 17a.

1. A referência `Eclo 3,3-7.14-17a` aponta para [Eclesiástico 3](../../edicoes/figueiredo/eclesiastico/3.json). O índice contém os números 3, 4, 5, 6, 7, 14, 15, 16 e 17, nessa ordem.
2. Há um salto antes do 14. O corte de 17a é `[0,55)` no campo `texto`. O trecho termina em “e no esteio desta justiça te será edificada a tua casa,”. A continuação e a chamada (5) ficam de fora. A edição conserva a vírgula.
3. O [Sl 127](../../edicoes/figueiredo/salmos/127.json) começa na bem-aventurança, depois do título e da chamada (1). Os grupos são 1–2, 3 e 4–5. A referência do refrão fica separada.
4. A segunda leitura é Cl 3,12–21 e o evangelho é Lc 2,22–40. Os dois têm estado `numerico`.

## Como os limites são decididos

- **Calendário e formulário.** A entrada é a data civil local em `AAAA-MM-DD`. A chave do formulário combina celebração e ciclo. O grupo `dia` identifica o conjunto principal da fonte. Outros conjuntos incluem `vigilia`, `noite`, `aurora`, `procissao` e `crisma`. A Vigília Pascal ocupa o grupo principal do sábado com 17 blocos. O tipo publicado pode se repetir, por isso a ordem dentro do formulário identifica cada bloco.
- **Referência.** O [interpretador](../../scripts/liturgia/referencias.mjs) preserva os intervalos na ordem impressa, inclusive saltos, mudanças de capítulo e leituras de livros com capítulo único. `referencia` guarda o cabeçalho da fonte, mesmo truncado. `destino` descreve um ajuste, quando houver. Os endereços para consulta vêm de `versiculos`. A divisão em `grupo` segue a citação ou o ajuste documentado. Um ponto nem sempre separa duas estrofes cantadas.
- **Salmos.** A [tabela de correspondências](salmos.md) trata renumeração, salmos unidos ou divididos, inscrições e versículos que atravessam uma linha. Os endereços são as chaves `n` de [readingVerses](../../src/utils/render.js). Em Sl 113B, por exemplo, o 7 da segunda parte tem chave 15. Epígrafes de número zero ficam fora. Um cântico no lugar do salmo pode vir de Samuel, Isaías ou outro livro.
- **Cortes.** Nos arquivos `cortes*.json`, `de` e `ate` são trechos literais inclusivos da edição. Cada um deve aparecer só uma vez na linha. As letras indicam unidades de sentido da leitura litúrgica. Não há regra geral de metade do versículo ou primeira vírgula. Em [Mc 12,28b](https://diocesedeuberlandia.org.br/liturgia/2027-03-05/) a aproximação e a pergunta são dois recortes do [mesmo versículo, volume X, p. 254](../../edicoes/figueiredo/marcos/12.pdf#page=4). Em Sl 103,24ac as partes a e c ficam separadas. `corpo` designa o texto a conservar quando há uma inscrição ou rubrica junto à oração.
- **Exceções.** Nos arquivos `ajustes-*.json`, `referenciaBR` identifica o conjunto da leitura, e `chaves` restringe a aplicação ao formulário e ao ciclo quando necessário. Tanto o compilador quanto a auditoria usam a chave do Lecionário. As datas nas fontes identificam os exemplos cotejados. O gerador interpreta `destino` diretamente na numeração de 1950, sem reaplicar a conversão dos salmos. Apenas quatro ajustes têm `trechos` explícitos para preservar o agrupamento ou o corte em Dt 8 e nos Salmos 95, 115 e 148. O corte local prevalece sobre o reutilizável. O [Sl 145 de fevereiro](https://diocesedeuberlandia.org.br/liturgia/2026-02-01/) começa em posição diferente do [de novembro](https://diocesedeuberlandia.org.br/liturgia/2026-11-12/), apesar dos mesmos números. Em [At 7,51–8,1a](../../shared/liturgia/ajustes-liturgia.json), a última frase está em 7,59 de 1950. Nunca avançar automaticamente para o número mais próximo.
- **Texto e notas.** Cada recorte usa `texto.slice(inicio, fim)`, em unidades UTF-16, com o fim exclusivo e a marcação original incluída. A assinatura é o SHA-256 do campo `texto` em UTF-8. Verificá-la antes de usar posições armazenadas. Preservar apenas chamadas dentro do trecho e suas notas. Uma nota legada de fim de versículo exige que o fim tenha sido incluído. `saltoAntes` marca uma descontinuidade entre números ou dois fragmentos separados da mesma linha. Um indicador visual de omissão deve ficar fora do texto de 1950.
- **Falhas.** Um corte ambíguo, uma revisão divergente ou um número sem destino bloqueia o bloco. Se uma nova referência pedir uma parte ainda sem corte, o gerador propõe o verso inteiro uma única vez, marca `ampliado` e preenche `partesPendentes`. O teste de cobertura acusa essa situação. Para `pendente`, exibir a referência e o motivo em lugar de texto presumido. Para `parcial` ou `ampliado`, explicitar a diferença junto ao trecho. As demais leituras do dia são independentes.

## Origem e alcance

As séries [br-2026](../../shared/liturgia/fontes/br-2026.json) e [br-2027](../../shared/liturgia/fontes/br-2027.json) registram data, título, formulários e referências das páginas diárias da [Diocese de Uberlândia](https://diocesedeuberlandia.org.br/liturgia/2026-12-27/). A coleta conferiu a data de cada página e preservou a ordem dos cabeçalhos. A diocese atribui os textos à CNBB. Trata-se de uma fonte diocesana, sem garantia de representar todas as opções de cada missa. O acervo de trabalho não reproduz os textos litúrgicos modernos. A página da [Paróquia Nossa Senhora do Perpétuo Socorro](https://nsraperpetuosocorro.com.br/liturgia?date=2026-04-25) e outras fontes identificadas nos registros ajudam a verificar estrofes e cabeçalhos incompletos.

O índice conserva também as 2.356 referências do Ambo para [2026](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2026.json) e [2027](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2027.json), com a [licença da fonte](../../shared/liturgia/fontes/LICENCA-ambo.txt). A lista `ambo` serve à comparação do dia inteiro. Em [28/06/2026](https://diocesedeuberlandia.org.br/liturgia/2026-06-28/) e [05/07/2026](https://diocesedeuberlandia.org.br/liturgia/2026-07-05/) os calendários atribuem celebrações diferentes às datas. O conjunto brasileiro prevalece. Veja também a [triagem inicial](triagem-1950.md).

Os instantâneos dos dois anos servem à comparação. A [consulta por data](calendario.md) projeta outros anos pela regra litúrgica e pelos formulários já cadastrados. Para cada nova orientação da Igreja, conferir transferências, formulários e mudanças locais. A fila não cobre todas as adaptações da proclamação, refrões cantados, alternativas de forma breve ou longa, nem substitui o cotejo de cada passagem com o Lecionário. Para uma alteração no acervo, conferir a fonte e o novo limite antes de atualizar apenas a entrada correspondente em [revisoes-1950.json](../../shared/liturgia/revisoes-1950.json). O gerador não renova automaticamente as assinaturas.
