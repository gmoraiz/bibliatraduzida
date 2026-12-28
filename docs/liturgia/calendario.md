# Da data às leituras de Figueiredo 1950

[Como recortar os versículos](README.md) · [Fontes do Lecionário](../../shared/liturgia/fontes/) · [Plano da página web](../plano-liturgia-diaria.md)

A consulta recebe uma data civil local (`AAAA-MM-DD`) e devolve a celebração, os formulários da missa, as referências e os endereços dos trechos em [Figueiredo 1950](../../edicoes/figueiredo/). Funciona sem rede e sem preparar um arquivo para o ano solicitado. É uma projeção das regras nacionais adotadas no projeto para leitura pessoal. Uma determinação posterior da Igreja, uma festa local ou outra opção válida do Lecionário pode mudar a escolha.

## Consultar uma data

Na raiz do projeto, com Node.js 24, execute `node scripts/liturgia/liturgia.mjs 2050-02-27`. Para usar a mesma consulta em um módulo Node, importe [obterLiturgia](../../scripts/liturgia/liturgia.mjs).

```js
import { obterLiturgia } from './scripts/liturgia/liturgia.mjs';

const liturgia = obterLiturgia('2050-02-27');
console.log(liturgia.titulo, liturgia.chaveLecionario);
for (const bloco of liturgia.formularios.dia) {
  console.log(bloco.tipo, bloco.referencia, bloco.estado, bloco.avisos);
  console.log(bloco.livro, bloco.versiculos);
}
```

A Páscoa calculada para 2050 cai em 10 de abril. O dia 27 de fevereiro é o 1º Domingo da Quaresma, ano A. A chave `quaresma.1.0.A` recupera o mesmo conjunto do [1º Domingo da Quaresma de 2026](https://arquisp.org.br/wp-content/uploads/2025/12/Ano-50A-17-1o-DOMINGO-DE-QUARESMA.pdf).

| Bloco | Referência | Seleção |
| --- | --- | --- |
| Primeira leitura | Gn 2,7–9 e 3,1–7 | Três versículos do capítulo 2 e sete do capítulo 3 |
| Salmo | Sl 50(51),3–4.5–6a.12–13.14.17 | Interromper o v. 6 no limite de `a` e retomar no 12. O refrão tem referência própria. |
| Segunda leitura | Rm 5,12–19 | Oito versículos |
| Evangelho | Mt 4,1–11 | Onze versículos |

A consulta usa a edição atual das regras nacionais para qualquer data civil de **01/01/1970 a 31/12/9999**. O limite inicial segue a entrada em vigor do calendário reformado por [Paulo VI em Mysterii paschalis](https://www.vatican.va/content/paul-vi/pt/motu_proprio/documents/hf_p-vi_motu-proprio_19690214_mysterii-paschalis.html). O limite final corresponde ao formato de quatro algarismos. Uma projeção para o passado pode mostrar uma memória instituída mais tarde. Para reconstruir o que uma comunidade celebrou na época é preciso consultar o diretório então vigente.

`data` identifica a consulta. `dataModelo` e `fonteModelo` registram o exemplo que serviu de evidência para o formulário. Os campos `fontesComplementares` e `fonteSegunda` identificam as demais fontes quando houver. A chave da celebração com seu ciclo determina os recortes, inclusive quando o mesmo salmo usa estrofes diferentes em duas missas.

## Como a consulta funciona

1. O [calendário](../../scripts/liturgia/calendario.mjs) valida a data, calcula a [Páscoa gregoriana](https://aa.usno.navy.mil/faq/easter), o Advento, os tempos e as semanas. A aritmética usa dias inteiros. O ano litúrgico muda no primeiro domingo do Advento. O ciclo dominical é A, B ou C. As leituras feriais do Tempo Comum seguem I ou II. Depois de Pentecostes, a contagem das semanas parte do Advento seguinte e recua para terminar na 34ª. Ver a [Introdução ao Lecionário, nn. 66–71 e 103–105](https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf).
2. A rotina aplica a [precedência](https://www.dj.org.br/wp-content/uploads/2020/10/Tabela-dos-dias-liturgicos.pdf), o [calendário próprio do Brasil](https://www.cnbb.org.br/missal-romano-calendario-proprio-dos-santos-brasil/) e as transferências. A data desocupada volta a seguir o tempo litúrgico. Muitas memórias conservam as leituras do dia da semana. `chaveTemporal` e `cicloTemporal` preservam a escolha anterior à aplicação do próprio dos santos.
3. O [seletor](../../scripts/liturgia/lecionario.mjs) forma a chave da [tabela por celebração e ciclo](../../scripts/liturgia/compilar.mjs). Em alguns dias úteis a passagem muda conforme a leitura do domingo anterior. Há variantes no Advento, na Quaresma, na Páscoa e na 18ª semana comum. O seletor também considera a Transfiguração em 6 de agosto.
4. Nos domingos, a Apresentação, a Transfiguração, a Exaltação da Santa Cruz e a [Dedicação de Latrão](https://www.cnbb.org.br/dedicacao-da-basilica-de-latrao/) ganham a segunda leitura. Para o [Batismo na segunda-feira](https://paroquiavilarandorinho.pt/wp-content/uploads/2023/01/Solenidade-da-Epifania-do-Senhor-Ano-A-08.01.2023-Lecionario.pdf#page=4) e a Sagrada Família na sexta-feira, o projeto mantém a primeira leitura, o salmo e o Evangelho. Ver a [Instrução Geral do Missal Romano, n. 357](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20030317_ordinamento-messale_en.html).
5. O [cruzamento](../../scripts/liturgia/cruzar.mjs) preserva a citação da fonte em `referencia`. Os endereços corretos para o acervo são `livro` e `versiculos`. Cada item indica `capitulo`, `versiculo` e `grupo`, com limites e assinatura para os recortes e `saltoAntes` nas descontinuidades. Por exemplo, [Jo 6,51–58](../../shared/liturgia/ajustes-joao6.json) termina em [6,59 na Figueiredo, vol. XI, pp. 57–59](../../edicoes/figueiredo/joao/6.pdf).

`formularios.dia` é a sequência principal. No Sábado Santo ela corresponde à Vigília Pascal, com 17 blocos. O Natal oferece `vigilia`, `noite`, `aurora` e `dia`. O seletor da missa é independente das alternativas de celebração. Em 28/06/2026, na solenidade de São Pedro e São Paulo, toque em **Missa do dia** para escolher **Missa da vigília**. Os dois seletores abrem um painel na parte inferior do celular ou no centro de telas maiores, com uma marca na opção atual.

## Celebrações e alternativas

O [santoral](../../shared/liturgia/santoral.mjs) reúne 135 datas do calendário atual, com o título e o grau ou a indicação de confirmação pendente. O cadastro mantém o dia e o mês de origem mesmo quando a solenidade é transferida. O [Próprio do Brasil divulgado pela CNBB](https://www.cnbb.org.br/missal-romano-calendario-proprio-dos-santos-brasil/) e as [atualizações do Calendário Romano Geral](https://www.cultodivino.va/it/formazione/pubblicazioni/libri-liturgici/aliae/calendarium-romanum.html) complementam as amostras brasileiras. O catálogo cobre as celebrações principais do serviço e uma seleção de memórias facultativas. A redação de todos os títulos ainda não foi cotejada diretamente com a edição impressa do Missal.

- O 2º domingo da Páscoa recebe também o nome de [Domingo da Divina Misericórdia](https://www.vatican.va/content/john-paul-ii/pt/homilies/2000/documents/hf_jp-ii_hom_20000430_faustina.html). Em 29/07 são celebrados os [Santos Marta, Maria e Lázaro](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20210126_decreto-santi_po.html).
- Na segunda-feira após Pentecostes, [Maria, Mãe da Igreja](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20180324_notificazione-mater-ecclesiae_po.html) tem leituras próprias e precede outra memória. A precedência de festas e solenidades é resolvida antes.
- Quando o Imaculado Coração de Maria coincide com outra memória obrigatória, [ambas passam a facultativas](https://press.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20000630_memoria-immaculati-cordis-mariae-virginis_lt.html). Oferecemos também a féria, a celebração do dia de semana. A primeira opção conserva o formulário mariano. Ao selecionar a memória, o leitor recebe o formulário próprio ou uma seleção de leituras apropriadas. As memórias obrigatórias sem leituras próprias que são a celebração principal continuam com as leituras da semana, conforme a [Instrução Geral do Missal Romano, nn. 355 e 358](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20030317_ordinamento-messale_en.html).
- As 24 memórias facultativas fixas incluem [Santa Teresa de Calcutá](https://www.cnbb.org.br/santa-teresa-de-calcuta-e-incluida-no-calendario-romano-e-tera-memoria-facultativa-em-5-de-setembro/) e [São João Henrique Newman](https://www.vatican.va/content/romancuria/pt/dicasteri/dicastero-culto-divino-e-disciplina-sacramenti/documenti/20251109-decreto-iscrizione-newman.html). Em outubro seguimos o calendário brasileiro para São Benedito (05/10) e Santa Faustina (06/10). As opções não substituem o domingo, dias privilegiados nem celebrações de grau superior. Também foram consultados os decretos sobre os [três doutores da Igreja](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20210125_decreto-dottori_po.html), [São Paulo VI](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20190125_decreto-celebrazione-paolovi_po.html), [São João XXIII e São João Paulo II](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20140529_decreto-calendario-generale-gxxiii-gpii_po.html) e [Nossa Senhora de Loreto](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20191007_decreto-celebrazione-verginediloreto_po.html).
- Para Inácio de Azevedo e companheiros em 17/07, conservamos as leituras da semana e indicamos a dúvida sobre o grau. A [CNBB anunciou a mudança](https://www.cnbb.org.br/bispos-do-brasil-reunidos-em-assembleia-recebem-nova-versao-do-instrumentum-laboris-das-novas-diretrizes-da-acao-evangelizadora/), mas a [Diocese de Amparo ressalva a confirmação da Santa Sé](https://diocesedeamparo.org.br/cnbb-aprova-mudancas-liturgicas-para-o-brasil/). A data proposta para São Carlo Acutis também aguarda confirmação.

Em `/liturgia/?data=2026-06-13`, a barra mostra **Liturgia diária · Ano A** e, logo abaixo, **Pe. Figueiredo (1950)**. A edição é fixa. O ícone de casa leva à página inicial. A data aparece como **Sábado, 13 de junho de 2026**. Toque em **Outras celebrações** para ver a celebração atual e as duas alternativas. O grau da celebração aparece em itálico abaixo do nome. A barra indica sempre o ano dominical (A, B ou C), inclusive nos dias de semana e ao alternar entre celebrações. O ciclo ferial (I ou II) é usado na seleção das leituras do Tempo Comum e fica oculto na página. O endereço `/liturgia/?data=2026-06-13&celebracao=santos.06-13` seleciona Santo Antônio. Ao mudar o dia, a página remove a seleção anterior. Um identificador incompatível com a data gera aviso e a página volta à opção principal.

```js
const data = '2026-06-13';
const principal = obterLiturgia(data);
for (const { id, titulo } of principal.opcoes ?? []) {
  const escolha = obterLiturgia(data, id);
  console.log(titulo, escolha.chaveLecionario, escolha.formularios.dia.at(-1).referencia);
}
```

### Consultar um santo quando prevalece outra celebração

**Outras celebrações** mantém o calendário nacional em primeiro lugar. As memórias e festas impedidas recebem a indicação **Para consulta** (`somenteConsulta`). A indicação distingue uma leitura pessoal de uma alternativa litúrgica efetiva. A rotina examina a data civil depois de resolver a precedência e as transferências, inclusive quando uma solenidade transferida ocupa o dia de outro santo. A data de origem de uma solenidade transferida continua livre. As memórias móveis de Maria, Mãe da Igreja e do Imaculado Coração também podem ser consultadas quando impedidas.

- Em 13/06/2027 o 11º Domingo do Tempo Comum conserva Mc 4,26-34. O link `/liturgia/?data=2027-06-13&celebracao=santos.06-13` abre a solenidade de Santo Antônio onde ele é padroeiro principal do lugar ou titular da igreja. O [subsídio da Arquidiocese de Olinda e Recife](https://www.arquidioceseolindarecife.org/wp-content/uploads/2021/06/Solenidade-de-Santo-Ant%C3%B4nio-2021.pdf#page=4) distingue o mesmo domingo B da solenidade local, com Is 61,1-3a, Sl 88, 1Cor 2,1-10a e Lc 10,1-9. A fonte documenta o formulário de 2021. A aplicação a 2027 é uma projeção.
- Em 13/06/2026 há três escolhas. O Imaculado Coração usa Lc 2,41-51, a [memória de Santo Antônio](https://paroquiadatrindade.com/liturgia/?h=20260613) usa Lc 10,1-9 sem segunda leitura e a féria usa Mt 5,33-37.
- Festas e memórias com formulário próprio reaproveitam a chave `santos.MM-DD`. Para outras memórias, o [catálogo de consultas](../../shared/liturgia/fontes/consultas.mjs) separa as chaves de leitura `consulta.MM-DD` e `local.MM-DD` do identificador estável do link. Os formulários adicionais entram no índice com `selecao` e `fonteModelo`, sem data de exemplo fictícia. O endereço da fonte fica disponível abaixo do título ao escolher uma consulta.
- As referências incluem a seção Santoral de paróquias brasileiras, o [decreto e as leituras de Santa Teresa de Calcutá](https://www.vatican.va/content/dam/wss/archive/aas/documents/2025/acta-marzo2025.pdf#page=37), o [Lecionário Santoral de Portugal](https://liturgia.pt/leccionarios/lec_Santoral.php) e as [sugestões do Lecionário dos EUA catalogadas por Felix Just](https://www.catholic-resources.org/Lectionary/2002USL-Sanctoral.htm). As fontes estrangeiras fornecem passagens para consulta pessoal. O grau e a data seguem o cadastro brasileiro. Nos [Comuns](https://liturgia.pt/leccionarios/Lec_preliminares.pdf), a escolha entre os textos possíveis é editorial. Em junho, as variantes pascais de São Carlos Lwanga e de Santo Antônio usam Ap 21 e At 13, respectivamente, em lugar do Antigo Testamento.

## Decisões pontuais

Uma transferência extraordinária nacional confirmada entra no [arquivo de exceções](../../shared/liturgia/excecoes.mjs) com a data de origem, a data de destino, o motivo e a fonte. Só aquele ano recebe o ajuste. A consulta expõe a decisão em `excecao`. Por exemplo, a [CNBB determinou a antecipação de São João Batista para 23/06/2022](https://www.cnbb.org.br/comissao-liturgia-indicacoes-sobre-calendario-liturgico-2022/). A [Arquidiocese de Vitória](https://www.aves.org.br/coincidencias-alteram-datas-de-solenidades/) explica a inversão nos locais onde São João Batista é padroeiro. O registro `inversaoLocal` permite escolher, nas duas datas, o formulário pertinente à comunidade. O padrão continua sendo a celebração nacional.

Em coincidências sem decisão cadastrada, como o Sagrado Coração em 2033 ou Corpus Christi em 2038, projetamos São João Batista para o primeiro dia livre seguinte, 25/06, segundo a [norma geral 60](https://www.cultodivino.va/content/dam/cultodivino/pdf/nota-ptrcetto/2025-01-23-Nota-Precetto-PT.pdf#page=1). O aviso `previsaoTransferencia` distingue essa previsão de uma determinação confirmada. O calendário nacional não escolhe automaticamente padroeiros municipais, diocesanos ou de ordens religiosas.

## Preparar para a web e para revisão

```sh
node scripts/liturgia/liturgia.mjs --indice
node scripts/liturgia/liturgia.mjs 2050
node --test tests/liturgia*.test.js
```

- O Node monta a tabela uma vez em memória a partir das [cinco amostras locais](../../scripts/liturgia/compilar.mjs). Se dois exemplos da mesma chave tiverem referências diferentes, a compilação interrompe a geração para revisão. Para inspecionar a tabela em separado, `node scripts/liturgia/compilar.mjs` exporta `material/liturgia-1950/lecionario.json`. A consulta funciona sem essa exportação.
- `--indice` cria `material/liturgia-1950/indice-ciclico.json` para auditoria. O [build do Astro](../../src/pages/liturgia/indice.json.js) chama a mesma função e publica `/liturgia/indice.json` com endereços, limites, assinaturas e avisos. A [página](../../src/scripts/liturgia.js) consulta a data civil local e busca uma vez cada capítulo da seleção. O [leitor de trechos](../../src/utils/liturgia.js) verifica a assinatura antes de recortar. Os JSONs bíblicos continuam sendo a única fonte do texto.
- O argumento `2050` exporta `calculado-2050.json` e `calculado-2050.csv` para a mesma pasta. `ressalvas-2050.json` separa as decisões sobre trechos em `blocos`, as fontes provisórias em `conferirNoBrasil` e eventuais datas projetadas com ressalva em `transferencias`. A exportação anual é opcional. A pasta de trabalho é ignorada pelo Git.
- `cruzar.mjs` e sua função `ano` continuam servindo à auditoria das amostras de 2026 e 2027, com a lista do Ambo para comparação. Para projetar qualquer ano, usar `gerarAno` de `liturgia.mjs`.

## Cobertura e fontes

A tabela tem **848 combinações**, das quais 758 vêm das amostras por data e 90 são seleções adicionais (87 memórias, duas variantes pascais e uma solenidade local). Há também e quatro segundas leituras dominicais adicionais. Os [exemplos brasileiros de 2026 e 2027](README.md#origem-e-alcance) forneceram 597 combinações. Para as outras 161 combinações datadas foram reunidos [85 dias de semana](../../shared/liturgia/fontes/ferias-comuns.json), [68 domingos e festas](../../shared/liturgia/fontes/domingos.json) e [oito complementos](../../shared/liturgia/fontes/complementos.json). Cada entrada tem sua fonte. O Ambo não participa da escolha das referências.

Quatro domingos do Tempo Comum usam provisoriamente o [Secretariado Nacional de Liturgia de Portugal](https://www.liturgia.pt/liturgiadiaria/dia.php?data=2020-06-28), com [material brasileiro de apoio](https://www.bibliapovo.com.br/textos/clitur.pdf#page=28). São os domingos 9 e 13 do ano A e 8 e 20 do ano B. `conferenciaBrasilPendente` indica a necessidade de cotejar as referências com o Lecionário brasileiro, inclusive os salmos. O aviso é independente do estado de cada trecho em 1950.

O boletim da Paróquia-Catedral do Divino Espírito Santo de Barretos (SP) atribui o quadro mensal ao Diretório da Liturgia da CNBB. Confirmamos as quatro referências de cada um dos três domingos abaixo e os intervalos das estrofes nas cópias indexadas dos boletins. A consulta direta aos arquivos retornou 404 em 27/12/2026. Mantivemos as referências bibliográficas e as fontes secundárias para nova conferência. O cotejo se limita às indicações das passagens.

| Domingo | Boletim de Barretos, p. 2 | Salmo |
| --- | --- | --- |
| 20º A | [nº 72, 14/08/2011](https://catedraldebarretos.org.br/Jornal/2011/08.pdf#page=2) | Sl 66(67),2-3.5.6 e 8, refrão 4 |
| 31º A | [nº 74, 30/10/2011](https://catedraldebarretos.org.br/Jornal/2011/10.pdf#page=2) | Sl 130(131),1.2.3, sem número de refrão |
| 7º B | [nº 78, 19/02/2012](https://catedraldebarretos.org.br/Jornal/2012/02.pdf#page=2) | Sl 40(41),2-3.4-5.13-14, refrão 5b |

Os [testes do calendário](../../tests/liturgia-calendario.test.js) e os [testes das leituras](../../tests/liturgia-ciclos.test.js) percorrem as 146.097 datas entre 2000 e 2399, incluindo as alternativas. Todas encontram uma entrada e todas as chaves são usadas. Os 2.414 blocos principais das 730 datas de referência de 2026 e 2027 preservam os trechos, limites e avisos. Os títulos atualizados abrangem a Divina Misericórdia, Marta e seus irmãos, Aparecida e os mártires de 19/11. A amostra de 13/06/2026 nomeia Santo Antônio com as leituras do Imaculado Coração de Maria. O seletor separa as celebrações.

Na varredura adicional do intervalo de 1970 a 9999, os 2.932.897 dias e as 339.148 alternativas registradas, incluindo 176.836 opções apenas para consulta, encontraram formulários. A cobertura verifica a existência de formulários. Continuam em aberto o cotejo integral com as edições brasileiras, a equivalência completa dos textos, as particularidades locais e a enumeração de todas as formas breves, longas e facultativas.

## Pendências em Figueiredo 1950

Dos 2.540 blocos da tabela base, 2.231 têm correspondência numérica e 295 têm algum ajuste conferido. Nenhuma parte solicitada recorre automaticamente ao versículo inteiro por falta de corte. Os [estados de revisão](README.md#o-que-já-se-pode-consultar) diferenciam as seguintes situações.

| Estado | Blocos | Passagens |
| --- | ---: | --- |
| `pendente` | 5 | Est 4, Tb 3, Tb 6–8, Tb 11 e Sf 3. Conservar a referência e o motivo com a seleção vazia. |
| `parcial` | 3 | Sl 80 em dois formulários e 1Cor 15. Mostrar a lacuna junto ao texto disponível. |
| `ampliado` | 6 | Dt 8, Gn 2, Nm 11 em duas variantes, Sl 77 e Tb 1. Indicar o texto adicional proposto. |

O ano de **2050** gera 365 dias e 1.206 blocos. Em 03/03, faltam correspondências seguras para partes da oração de Ester em Est 14. O salmo e o Evangelho continuam disponíveis. Em 09/06, a primeira leitura de Corpus Christi inclui a negação de Dt 8,12 para preservar o sentido de 14b. Essa ampliação aguarda decisão editorial. O domingo de 26/06 ainda pede confirmação da fonte brasileira.
