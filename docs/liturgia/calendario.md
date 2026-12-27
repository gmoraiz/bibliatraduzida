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

A data consultada está em `data`. A data que identifica o exemplo usado para montar o formulário fica em `dataModelo`. Aplicar os cortes desse modelo permite reutilizar uma seleção nos anos seguintes, mesmo quando uma citação abreviada idêntica em outra festa exige limites diferentes. `fonteModelo` aponta para a evidência consultada, que pode ser de outro ano. Os campos `fontesComplementares` e `fonteSegunda` identificam as demais fontes quando houver.

## Como a consulta funciona

1. O [calendário](../../scripts/liturgia/calendario.mjs) valida a data, calcula a [Páscoa gregoriana](https://aa.usno.navy.mil/faq/easter), o Advento, os tempos e as semanas. A aritmética usa dias inteiros. O ano litúrgico muda no primeiro domingo do Advento. O ciclo dominical é A, B ou C. As leituras feriais do Tempo Comum seguem I ou II. Depois de Pentecostes, a contagem das semanas parte do Advento seguinte e recua para terminar na 34ª. Ver a [Introdução ao Lecionário, nn. 66–71 e 103–105](https://diocesejacarezinho.org/wp-content/uploads/2015/04/INTRODUCAO-AO-LECIONARIO.pdf).
2. A rotina aplica a [precedência](https://www.dj.org.br/wp-content/uploads/2020/10/Tabela-dos-dias-liturgicos.pdf), o [calendário próprio do Brasil](https://www.cnbb.org.br/missal-romano-calendario-proprio-dos-santos-brasil/) e as transferências. A data desocupada volta a seguir o tempo litúrgico. Muitas memórias conservam as leituras do dia da semana. `chaveTemporal` e `cicloTemporal` preservam a escolha anterior à aplicação do próprio dos santos.
3. O [seletor](../../scripts/liturgia/lecionario.mjs) forma a chave da [tabela por celebração e ciclo](../../scripts/liturgia/compilar.mjs). Em alguns dias úteis a passagem muda conforme a leitura do domingo anterior. Há variantes no Advento, na Quaresma, na Páscoa e na 18ª semana comum. O seletor também considera a Transfiguração em 6 de agosto.
4. Nos domingos, a Apresentação, a Transfiguração, a Exaltação da Santa Cruz e a [Dedicação de Latrão](https://www.cnbb.org.br/dedicacao-da-basilica-de-latrao/) ganham a segunda leitura. Para o [Batismo na segunda-feira](https://paroquiavilarandorinho.pt/wp-content/uploads/2023/01/Solenidade-da-Epifania-do-Senhor-Ano-A-08.01.2023-Lecionario.pdf#page=4) e a Sagrada Família na sexta-feira, o projeto mantém a primeira leitura, o salmo e o Evangelho. Ver a [Instrução Geral do Missal Romano, n. 357](https://www.vatican.va/roman_curia/congregations/ccdds/documents/rc_con_ccdds_doc_20030317_ordinamento-messale_en.html).
5. O [cruzamento](../../scripts/liturgia/cruzar.mjs) preserva a citação da fonte em `referencia`. Os endereços corretos para o acervo são `livro` e `versiculos`. Cada item indica `capitulo`, `versiculo` e `grupo`, com limites e assinatura para os recortes e `saltoAntes` nas descontinuidades. Por exemplo, [Jo 6,51–58](../../shared/liturgia/ajustes-joao6.json) termina em [6,59 na Figueiredo, vol. XI, pp. 57–59](../../edicoes/figueiredo/joao/6.pdf).

`formularios.dia` é a sequência principal. No Sábado Santo ela corresponde à Vigília Pascal, com 17 blocos. O Natal oferece `vigilia`, `noite`, `aurora` e `dia`. Uma tela deve percorrer os blocos pela ordem, sem pressupor que sempre haverá quatro ou que haverá missa diurna.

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

A tabela tem **758 combinações** e quatro segundas leituras dominicais adicionais. Os [exemplos brasileiros de 2026 e 2027](README.md#origem-e-alcance) forneceram 597 combinações. Para as demais foram reunidos [85 dias de semana](../../shared/liturgia/fontes/ferias-comuns.json), [68 domingos e festas](../../shared/liturgia/fontes/domingos.json) e [oito complementos](../../shared/liturgia/fontes/complementos.json). Cada entrada tem sua fonte. O Ambo não participa da escolha das referências.

Sete domingos do Tempo Comum usam provisoriamente o [Secretariado Nacional de Liturgia de Portugal](https://www.liturgia.pt/liturgiadiaria/dia.php?data=2020-06-28), com [material brasileiro de apoio](https://www.bibliapovo.com.br/textos/clitur.pdf#page=28). São os domingos 9, 13, 20 e 31 do ano A e 7, 8 e 20 do ano B. `conferenciaBrasilPendente` identifica a necessidade de cotejar o formulário completo com o Lecionário brasileiro, inclusive os salmos. O aviso é independente do estado de cada trecho em 1950.

Os [testes do calendário](../../tests/liturgia-calendario.test.js) e os [testes das leituras](../../tests/liturgia-ciclos.test.js) percorrem as 146.097 datas entre 2000 e 2399. Todas encontram uma entrada e todas as chaves são usadas. Para as 730 datas de 2026 e 2027, os 2.414 blocos coincidem com o cruzamento das fontes anuais, inclusive limites e avisos. Há uma diferença de título em 13/06/2026. A amostra nomeia Santo Antônio, mas as leituras correspondem ao [Imaculado Coração de Maria](https://liturgia.cancaonova.com/pb/liturgia/imaculado-coracao-da-bem-aventurada-virgem-maria-memoria-sabado-3/?sAno=2026&sDia=13&sMes=06). Adotamos o título da celebração móvel e preservamos a amostra original.

A cobertura testa a seleção dos formulários. A conferência oficial de todas as datas e a equivalência integral dos textos continuam em aberto. O intervalo técnico aceito, de 1583 a 9999, aplica as mesmas regras atuais a todos os anos. O algoritmo não reconstrói os antigos missais. Uma coincidência excepcional pode exigir uma [orientação da CNBB](https://www.cnbb.org.br/comissao-liturgia-indicacoes-sobre-calendario-liturgico-2022/). Por exemplo, em 2038, Corpus Christi ocupa 24/06. A consulta projeta o Nascimento de São João Batista para 25/06 e registra `previsaoTransferencia`. Também ficam fora do escopo as particularidades diocesanas e a enumeração completa de formas breves, longas ou facultativas.

## Pendências em Figueiredo 1950

Dos 2.540 blocos da tabela base, 2.231 têm correspondência numérica e 295 têm algum ajuste conferido. Nenhuma parte solicitada recorre automaticamente ao versículo inteiro por falta de corte. Os [estados de revisão](README.md#o-que-já-se-pode-consultar) diferenciam as seguintes situações.

| Estado | Blocos | Passagens |
| --- | ---: | --- |
| `pendente` | 5 | Est 4, Tb 3, Tb 6–8, Tb 11 e Sf 3. Conservar a referência e o motivo com a seleção vazia. |
| `parcial` | 3 | Sl 80 em dois formulários e 1Cor 15. Mostrar a lacuna junto ao texto disponível. |
| `ampliado` | 6 | Dt 8, Gn 2, Nm 11 em duas variantes, Sl 77 e Tb 1. Indicar o texto adicional proposto. |

O ano de **2050** gera 365 dias e 1.206 blocos. Em 03/03, faltam correspondências seguras para partes da oração de Ester em Est 14. O salmo e o Evangelho continuam disponíveis. Em 09/06, a primeira leitura de Corpus Christi inclui a negação de Dt 8,12 para preservar o sentido de 14b. Essa ampliação aguarda decisão editorial. Os domingos de 26/06, 14/08 e 30/10 pedem confirmação da fonte brasileira.
