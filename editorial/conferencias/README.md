# Evidência de conferência

Uma ficha por capítulo identifica o exemplar e os arquivos que alguém de fato cotejou. As fichas são versionadas em `editorial/conferencias/<1950 ou original>/<livro>/<n>.json`. As dúvidas e decisões humanas ficam nos [cartões do quadro](../README.md).

## Registrar um recorte

1. Abra o volume da própria edição e identifique o primeiro e o último versículo completos, inclusive os trechos que atravessam páginas. Confira as transições e compare **todas** as páginas do PDF do capítulo com a sequência do volume, conforme o [guia dos PDFs](../../material/README.md). Um capítulo pode começar e terminar na mesma página.
2. Siga a [ficha real de Gênesis 2](1950/genesis/2.json). Em `fontes`, indique cada volume na ordem de leitura, suas páginas físicas inclusivas e seu SHA-256 (disponível no `origens.tsv` local). Em `primeiro`, registre o número e as primeiras palavras do versículo inicial. Em `ultimo`, registre o número e as últimas palavras do versículo final, inclusive a pontuação legível. Estes trechos serão comparados ao começo e ao fim da transcrição quando o OCR for registrado. Em `observacao`, identifique páginas compartilhadas e, quando houver, o volume e as páginas de notas que precisam ser lidas à parte.
3. Consulte `python scripts/conferencia.py assinaturas 1950 genesis 2` e registre o `recorte_sha256` do PDF conferido. A ferramenta prefere o recorte local e, na sua ausência, usa o fac-símile de `edicoes/`. Se restar dúvida sobre os limites ou uma página interna, abra um cartão que bloqueie o recorte e deixe a etapa pendente.

## Registrar o OCR

Acrescente `ocr_sha256` à ficha **somente depois** das duas leituras previstas no [AGENTS.md](../../AGENTS.md), do cotejo integral de versículos e notas e da resolução das dúvidas que bloqueiam a etapa. O comando `assinaturas` apenas informa os valores atuais. A assinatura do JSON identifica seu conteúdo e preserva a ordem dos versículos mesmo quando o Git muda os finais de linha. Uma revisão de trecho atesta apenas aquele trecho.

## Consultar a evidência

```sh
python scripts/conferencia.py recorte 1950 genesis 2
python scripts/conferencia.py ocr 1950 genesis 2
```

O primeiro comando verifica as assinaturas, compara cada página do PDF com a faixa indicada do volume usando `pypdfium2` e consulta pendências de recorte. O segundo exige também o JSON conferido, sua estrutura válida e a ausência de bloqueios de OCR. É possível passar vários capítulos, como `2 3 4`. Use `original` para verificar a ficha da edição antiga junto com a base de 1950. O resultado atesta a correspondência com a leitura registrada. A decisão sobre o que a página diz exige olhar o impresso.

Uma alteração nos arquivos ou uma nova dúvida bloqueadora exige reavaliar a evidência afetada. Registre a decisão no mesmo cartão. Para uma correção de OCR, confira a alteração na imagem e o restante do capítulo previamente atestado antes de renovar sua assinatura.
