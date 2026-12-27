# Liturgia diária na web com Figueiredo 1950

Proposta de 27/12/2026 · [Consulta por data implementada](liturgia/calendario.md) · [Triagem inicial do Ambo](liturgia/triagem-1950.md) · [Cruzamento das referências brasileiras com Figueiredo 1950](liturgia/README.md)

**Uma única página `/liturgia/` abre as leituras de hoje em Pe. Figueiredo (1950).** O calendário indica o que ler. O texto, a grafia e as notas vêm dos [JSONs da edição](../edicoes/figueiredo/). A edição do último capítulo aberto não muda a liturgia. A comparação com outras edições fica como possibilidade futura, por iniciativa do leitor.

O escopo proposto é a Liturgia da Palavra do rito romano atual, segundo o calendário nacional do Brasil, para leitura pessoal. Ficam fora desta etapa a Liturgia das Horas, os textos das demais partes da missa, as particularidades de cada paróquia e o Android. A indicação **“Leituras bíblicas em Pe. Figueiredo (1950)”** deve ficar visível. O Lecionário pode adaptar o início de uma passagem e as ligações entre trechos, conforme a [Introdução ao Lecionário, nn. 119–125](https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf#page=30).

**Implementação web.** O [calendário](../scripts/liturgia/calendario.mjs) calcula a celebração. O [seletor](../scripts/liturgia/lecionario.mjs) consulta um índice reutilizável com os endereços em 1950. A [página](../src/pages/liturgia.astro) abre a data local e busca só os capítulos da seleção. As setas avançam ou voltam um dia. Tocar na data abre o calendário e a escolha pode ser compartilhada em `/liturgia/?data=2028-02-29`. A consulta funciona sem arquivo anual, página por dia ou API externa. Os passos de entrega abaixo registram o plano original.

## Exemplo de 27/12/2026

Para domingo, **27 de dezembro de 2026**, a [Arquidiocese de São Paulo](https://arquisp.org.br/wp-content/uploads/2026/11/Ano-51B-07-SAGRADA-FAMILIA-JESUS-MARIA-E-JOSE.pdf#page=2) e a [Diocese de Uberlândia](https://diocesedeuberlandia.org.br/liturgia/2026-12-27/) indicam a Sagrada Família, ano B. Este é um conjunto de leituras para o dia.

| Ordem | Referência | Ação em Figueiredo 1950 |
| --- | --- | --- |
| Primeira leitura | Eclo 3,3–7.14–17a | Buscar [Eclesiástico 3](../edicoes/figueiredo/eclesiastico/3.json) uma vez. Omitir 8–13 e terminar 17a em “te será edificada a tua casa,”. |
| Salmo responsorial | Sl 127(128),1–2.3.4–5 (R. cf. 1) | Abrir [Salmo 127](../edicoes/figueiredo/salmos/127.json). Preservar três estrofes e indicar a referência do refrão à parte. O primeiro versículo contém também o título “Cântico gradual” e uma nota. |
| Segunda leitura | Cl 3,12–21 | Ler o intervalo inclusivo em [Colossenses 3](../edicoes/figueiredo/colossenses/3.json). |
| Evangelho | Lc 2,22–40 | Ler a forma longa em [Lucas 2](../edicoes/figueiredo/lucas/2.json). |

O [arquivo público do Ambo para esse dia](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2026/2026-12-27.json) traz `Sir 3:2-6, 12-14` e `Ps 128`. A [CNBB registra as duas numerações de Eclesiástico](https://www.cnbb.org.br/sagrada-familia-de-jesus-maria-e-jose/). Usar os números da fonte diretamente incluiria outros versículos em 1950. A [Canção Nova](https://liturgia.cancaonova.com/pb/liturgia/sagrada-familia-de-jesus-maria-e-jose-festa-domingo-2/?sAno=2026&sDia=27&sMes=12) também apresenta alternativas, entre elas Gn 15,1–6 e 21,1–3. A seleção de uma opção deve preservar seu salmo correspondente.

## Como passar da data às referências

São necessárias duas informações. **O calendário** determina as celebrações possíveis e qual tem precedência. **O Lecionário** contém as passagens de cada celebração, tempo, semana, dia e ciclo. A letra do ano serve para consultar essa tabela. Sozinha, ela não determina livros nem versículos.

1. **Determinar o ano dominical.** O [primeiro domingo do Advento](https://www.cnbb.org.br/advento-2/) cai entre 27/11 e 03/12, no domingo mais próximo de 30/11. Para a missa do dia, tome `Y = ano civil` e some 1 a partir desse domingo. O resto de `Y % 3` dá `1 → A`, `2 → B`, `0 → C`. Em 29/11/2026 começa B, pois 2027 deixa resto 2. Predominam Mateus, Marcos e Lucas, respectivamente. João aparece nos três ciclos. Ver [Ordenamento das Leituras, nota 102](https://liturgia.pt/leccionarios/Lec_preliminares.pdf#page=17) e [explicação dos ciclos](https://www.usccb.org/faq/questions-about-lectionary).
2. **Localizar o dia no tempo litúrgico.** Calcular a [Páscoa gregoriana](https://aa.usno.navy.mil/faq/easter). Em dias civis, Cinzas fica em `P − 46`, Ramos em `P − 7`, Ascensão no domingo brasileiro em `P + 42`, Pentecostes em `P + 49` e Corpus Christi em `P + 60`. Conferir com o [anúncio brasileiro de 2026](https://arquisp.org.br/wp-content/uploads/2025/10/Ano-50A-09-SOLENIDADE-DA-EPIFANIA-DO-SENHOR.pdf#page=4). Encaixar Advento, Natal, Epifania e Batismo do Senhor. O Tempo Comum é interrompido pela Quaresma e pela Páscoa. Em anos com 33 semanas, pula-se uma na retomada após Pentecostes para terminar na 34ª. Ver [nn. 103–105](https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf#page=25).
3. **Resolver coincidências e transferências.** Cruzar o ciclo do tempo com as datas dos santos, o [calendário próprio do Brasil](https://www.cnbb.org.br/missal-romano-calendario-proprio-dos-santos-brasil/), a [tabela de precedência](https://www.dj.org.br/wp-content/uploads/2020/10/Tabela-dos-dias-liturgicos.pdf) e as [orientações anuais da CNBB](https://www.cnbb.org.br/comissao-liturgia-indicacoes-sobre-calendario-liturgico-2022/). Verificar também a data que ficou livre após uma transferência. Uma memória costuma manter as leituras do dia de semana, salvo leituras próprias obrigatórias. Distinguir as opções facultativas.
4. **Consultar o Lecionário.** Domingos e solenidades normalmente têm primeira leitura, salmo, segunda leitura e Evangelho. Nos dias de semana do Tempo Comum, a primeira leitura segue I nos anos ímpares e II nos pares, com o salmo correspondente. O Evangelho ferial se repete anualmente. Advento, Natal, Quaresma e Tempo Pascal têm séries feriais anuais. Há festas e solenidades com leituras fixas. Ver [nn. 65–71 e 78–83](https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf#page=16) e [Instrução Geral do Missal Romano, nn. 61 e 357–361](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20030317_ordinamento-messale_en.html).
5. **Selecionar a celebração e a ordem das leituras.** Uma data pode ter várias missas. Guardar a sequência de blocos, as formas longa e breve e os conjuntos alternativos. No Natal há vigília, noite, aurora e dia. Na Sexta-feira Santa há a celebração da Paixão. O Sábado Santo não tem missa diurna. A Vigília Pascal tem sequência própria, com até sete leituras do Antigo Testamento, respostas, epístola e Evangelho. A resposta pode ser um cântico de outro livro. Ver [nn. 95 e 99](https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf#page=22).

## Fontes avaliadas

A [tabela do projeto](liturgia/calendario.md#cobertura-e-fontes) usa exemplos brasileiros com quatro formulários provisórios de Portugal. A lista do Ambo serve para comparação. O cálculo é local e independe do Romcal. A tabela abaixo registra as opções avaliadas na fase inicial.

| Fonte | Uso considerado inicialmente | Limite verificado |
| --- | --- | --- |
| [Diretório da CNBB de 2026](https://www.edicoescnbb.com.br/diretorio-da-liturgia-da-igreja-no-brasil-2026), [2027](https://www.edicoescnbb.com.br/diretorio-da-liturgia-da-igreja-no-brasil-2027-versao-de-bolso) e [Igreja em Oração](https://liturgiadiaria.edicoescnbb.com.br/) | Validar calendário nacional, exceções e referências junto ao Lecionário brasileiro. | Não encontrei uma API oficial aberta documentada que entregue o ano inteiro só com referências. Os diretórios integrais ainda precisam ser cotejados. |
| [Ambo Liturgical Calendars](https://github.com/igorlaguiar/ambo-liturgical-calendars) · [2026](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2026.json) · [2027](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/af4a22a4014e9a46cadafc4c2ede4aa784f5a6f2/data/v1/ordinary/brazil/2027.json) | Ponto de partida. Importar `ordinary/brazil` com revisão fixa. O projeto declara [licença MIT para os dados](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/main/LICENSE). Preservar o aviso de licença. | Os 730 dias têm citações, em forma de texto. A [procedência](https://github.com/igorlaguiar/ambo-liturgical-calendars/blob/main/PROVENANCE.md) não garante revisão brasileira. Há diferenças de data e numeração. A lista de memórias não contém todas as opções de leituras. |
| [Romcal](https://github.com/romcal/romcal/blob/dev/docs/calendar-plugins.md) com o calendário brasileiro | Gerar celebrações e [ciclos](https://github.com/romcal/romcal/blob/dev/docs/data-output.md) para anos futuros. Fixar versão testada. | A versão 3 consultada está em beta. É preciso associar as leituras. O Ambo já usa Romcal, portanto o acordo entre ambos não constitui conferência independente. |
| [API Liturgia Diária v3](https://github.com/Dancrf/liturgia-diaria/blob/main/docs/v3/README.md) e [tabelas de Felix Just](https://catholic-resources.org/Lectionary/) | Apoio para investigar datas, ciclos e opções. | No exemplo da Missa do Crisma a API informa só o número do salmo. As tabelas abrangem outras edições do Lecionário. Nenhuma dessas fontes precisa ser consultada pelo navegador. |

**Divergência confirmada.** O Ambo atribui São Pedro e São Paulo a 05/07/2026. A CNBB confirma a solenidade em [28/06](https://www.cnbb.org.br/sao-pedro-e-sao-paulo-e-o-nosso-desafio-de-educadores-numa-realidade-em-mudanca/) e o [14º Domingo do Tempo Comum em 05/07](https://www.cnbb.org.br/14o-domingo-do-tempo-comum-3/). O calendário do projeto já atribui a cada data o conjunto brasileiro correspondente. Trocar os dois registros entre si deixaria o 13º domingo no lugar do 14º.
## Como localizar os trechos em 1950

Na [triagem estrutural](liturgia/triagem-1950.md) de 2.356 referências do Ambo, **259** pedem pelo menos um limite de versículo que não existe se mantivermos o número do capítulo em 1950. Dessas, 238 são de Salmos. Mais seis entradas exigem interpretação antes do teste. Mesmo onde o número existe, a passagem pode ser outra. Por exemplo, o [Evangelho de 31/01/2026](https://liturgia.cancaonova.com/pb/liturgia/sao-joao-bosco-presbitero-memoria-sabado/) é Mc 4,35–41 e o [capítulo de 1950](../edicoes/figueiredo/marcos/4.json) termina em 40. Cortar em 40 automaticamente esconderia a dúvida.

**Guardar a referência original e a correspondência com a edição em separado.** Exemplo de referência litúrgica normalizada. O [limite de 17a](liturgia/README.md#exemplo-de-27122026) já foi identificado em 1950.

```json
{
  "tipo": "leitura",
  "referencia": "Eclo 3,3-7.14-17a",
  "livro": "eclesiastico",
  "trechos": [
    { "de": [3, 3], "ate": [3, 7] },
    { "de": [3, 14], "ate": [3, 17, "a"] }
  ]
}
```

Cada limite identifica capítulo, versículo e parte opcional. Os extremos são inclusivos. O navegador recebe os trechos já resolvidos para `figueiredo`. O texto bíblico permanece em um único lugar.

- **Livros e intervalos.** Interpretar a notação de cada fonte durante a preparação dos dados. Converter abreviações em [IDs do catálogo](../src/data/catalog.js). `Eclo` e `Sir` designam Eclesiástico. Em 1950, [Habacuc](../edicoes/figueiredo/habacuc/index.json) e [Hebreus](../edicoes/figueiredo/hebreus/index.json) usam `Hb`. Preservar saltos como `1–5.10–15`, continuidade entre capítulos como `Jo 18,1–19,42`, livros de capítulo único e alternativas marcadas por “ou”. Encaminhar ambiguidades para conferência.
- **Salmos.** Separar número litúrgico, equivalente entre parênteses, estrofes e referência do refrão. A indicação `R. cf. 1` remete ao versículo e pode ser uma adaptação. Mostrar a indicação sem inventar uma frase. Em [Salmos 9](../edicoes/figueiredo/salmos/9.json), o 1 da segunda seção tem âncora lógica 22. O [115](../edicoes/figueiredo/salmos/115.json) começa em 10 e o [147](../edicoes/figueiredo/salmos/147.json) em 12, após as epígrafes. Conferir cada grupo de correspondências. Subtrair um de todos os números falha nesses casos.
- **Partes de versículo.** Em 403 dos 730 dias há ao menos uma indicação com letra na base. O JSON de Eclo 3,17 contém `n` e `texto`, sem divisão `a/b`. Registrar os cortes confirmados em arquivo auxiliar ligado à revisão do versículo. Preservar a marcação das notas. Nunca dividir por tamanho, pontuação ou posição em outra tradução. Se apenas o corte estiver pendente, propor o versículo inteiro com aviso explícito, por exemplo “A leitura indica 17a. Exibimos o versículo 17 completo.” Se a correspondência for incerta, mostrar a referência e oferecer o capítulo quando identificado. Não apresentar trechos parciais como conferidos.
- **Notas e edição.** Usar [`readingVerses`, `numberedNotes`, `renderVerseHtml` e `bindFootnotes`](../src/utils/render.js) com o capítulo completo antes de selecionar. Distinguir números lógicos e impressos. Evitar incluir epígrafes, biografias ou sumários como versículos. Dar a cada bloco seus próprios identificadores de versículo e nota, inclusive quando o mesmo número se repetir em outra leitura. Preservar correções, margens e chamadas no trecho exibido. Revalidar os cortes quando os JSONs mudarem, inclusive em cópias offline anteriores.

## Plano de entrega

Separar duas operações para que o calendário seja testável sem carregar o texto bíblico.

| Operação proposta | Resultado |
| --- | --- |
| `consultarData("2026-12-27", indice)` | Calcula a celebração e o ciclo, já B nessa data. Retorna os formulários disponíveis, as referências, os endereços dos versículos e os avisos. |
| `lerEm1950(formulario)` | Aplica as correspondências dos trechos, agrupa pedidos por capítulo e monta os blocos na ordem de leitura. Cada bloco indica se o recorte está exato, ampliado ou pendente. |

Um formulário reúne as leituras de uma missa ou celebração específica. Uma alternativa pode substituir uma leitura, um par de leitura e salmo ou o conjunto inteiro. A interface deve apresentar apenas as combinações previstas. A data sozinha não informa a escolha feita em uma paróquia.

1. **Preparar os dados antes da tela.** O [cruzamento](liturgia/README.md) e a [tabela cíclica](liturgia/calendario.md) já estão disponíveis. Gerar o índice de posições com `node scripts/liturgia/liturgia.mjs --indice` ao preparar o site. Manter os vínculos de 1950 em arquivo próprio, fora de `edicoes/`.
2. **Revisar o ano de lançamento.** Conferir as ressalvas do ano, as mudanças anunciadas pela CNBB e as opções disponíveis antes da publicação. Os testes cobrem a escolha das leituras, a ordem e os cortes. Ainda é preciso verificar a equivalência dos textos e a apresentação das notas. Para o Sábado Santo, identificar explicitamente a Vigília. Em caso de lacuna, mostrar a referência e o motivo e oferecer a [consulta da CNBB](https://liturgiadiaria.edicoescnbb.com.br/).
3. **Abrir hoje na web.** Incluir o botão **Liturgia de hoje** na [página inicial](../src/pages/index.astro) e uma única rota `src/pages/liturgia.astro` no [Astro estático](../astro.config.mjs). Obter a data civil local do dispositivo, sem convertê-la para UTC. Mostrar data, celebração, edição, blocos e “Abrir capítulo” com `?v=` no primeiro versículo lógico. Buscar uma vez cada `/edicoes/figueiredo/{livro}/{capitulo}.json` necessário. Sem seletor de edição, sem baixar outras traduções e sem alterar a retomada da Bíblia. Se a aba atravessar a meia-noite, oferecer a nova leitura sem interromper a atual. Em dias com várias missas, identificar a escolhida e oferecer as demais verificadas. Nunca trocar automaticamente o sábado pelo domingo por causa do horário.
4. **Disponibilizar sem rede.** Incluir a rota, o índice e as correspondências no [build do PWA](../scripts/pwa.mjs). Reutilizar o [service worker](../public/service-worker.js) para os JSONs já baixados ou consultados. Distinguir falta de conexão, correspondência pendente e índice desatualizado. Conservar os blocos disponíveis e permitir tentar novamente. Verificar em `npm run preview` conforme o [guia offline](leitura-offline.md).
5. **Oferecer lembretes opcionais depois.** Começar desativado. Pedir permissão após o toque em “Receber lembrete”, permitir escolher horário local e desligar. Para avisar com o site fechado, acrescentar um serviço de envio agendado por [Web Push](https://developer.mozilla.org/en-US/docs/Web/API/Push_API) ao site publicado no [GitHub Pages](../.github/workflows/deploy.yml). Proteger a assinatura, guardar só o necessário para horário e fuso, deduplicar por dia e remover assinaturas canceladas ou expiradas. O toque abre `/liturgia/`. A entrega pode atrasar. No [iOS e iPadOS a partir de 16.4](https://webkit.org/blog/13878/web-push-for-web-apps-on-ios-and-ipados/), orientar a instalação na Tela de Início. A leitura funciona mesmo sem permissão.
6. **Reavaliar a comparação.** Se houver interesse, começar pelo botão **Comparar** do capítulo completo. Uma futura comparação dentro da liturgia exigirá conferir os trechos da outra edição antes de exibi-los. O Android poderá consumir os mesmos dados quando entrar no escopo.

## Cenários de aceitação

| Caso | Resultado esperado |
| --- | --- |
| 28 e 29/11/2026, 01/01/2027 | Transição de A para [B em 29/11](https://arquisp.org.br/wp-content/uploads/2026/11/Ano-51B-01-1o-DOMINGO-DO-ADVENTO.pdf#page=1). Janeiro mantém B. Testar também C e ano bissexto. |
| 12/01/2026 e 11/01/2027 | Segunda da 1ª semana comum, ciclos II e I. Muda a primeira leitura de 1Sm 1,1–8 para Hb 1,1–6. Mantém-se Mc 1,14–20. Sem segunda leitura vazia. |
| 02 a 05/04/2026 e 24 a 25/12 | Distinguir missas, Paixão, Vigília e celebração diurna. Permitir mais de quatro blocos, cânticos e leituras que atravessam capítulos. |
| 28/06, 05/07 e 12/10/2026 | São Pedro e São Paulo, 14º Domingo do Tempo Comum e [Nossa Senhora Aparecida](https://arquisp.org.br/wp-content/uploads/2026/07/Ano-50A-55-NOSSA-SENHORA-CONCEICAO-APARECIDA.pdf). |
| 27/12/2026 com outra edição no histórico | Sempre 1950. Quatro capítulos distintos no conjunto descrito. Nenhum versículo 8–13 de Eclo 3. Três estrofes do salmo. Nota correta no segundo bloco e retorno à mesma posição. |
| Próximo da meia-noite, sem rede ou com permissão negada | Mesmo dia no fuso local, calendário em cache, avisos precisos por bloco e acesso manual independente da notificação. |

O fluxo web I07 está no [inventário](android/recursos.md) e no [roteiro de comparação](android/paridade.md). A [página](../src/pages/liturgia.astro) usa o [índice cíclico](liturgia/calendario.md) e os [textos offline](leitura-offline.md). A revisão editorial anterior à publicação, os lembretes e a comparação seguem em aberto. A liturgia no Android ainda não foi implementada.
