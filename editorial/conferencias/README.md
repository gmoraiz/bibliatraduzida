# Evidência de conferência

Uma ficha por capítulo identifica o exemplar e os arquivos que alguém de fato cotejou. As fichas são versionadas em `editorial/conferencias/<1950 ou original>/<livro>/<n>.json`. As dúvidas e decisões humanas ficam nos [cartões do quadro](../README.md).

## Registrar um recorte

1. Abra o volume da própria edição e identifique o primeiro e o último versículo completos, inclusive os trechos que atravessam páginas. Confira as transições e compare **todas** as páginas do PDF do capítulo com a sequência do volume, conforme o [guia dos PDFs](../../material/README.md). Um capítulo pode começar e terminar na mesma página.
2. Siga a [ficha real de Gênesis 2](1950/genesis/2.json). Em `fontes`, indique cada volume na ordem de leitura, suas páginas físicas inclusivas e seu SHA-256 (disponível no `origens.tsv` local). Em `primeiro`, registre o número e as primeiras palavras do versículo inicial. Em `ultimo`, registre o número e as últimas palavras do versículo final, inclusive a pontuação legível. Estes trechos serão comparados ao começo e ao fim da transcrição quando o OCR for registrado. Em `observacao`, identifique páginas compartilhadas e, quando houver, o volume e as páginas de notas que precisam ser lidas à parte.
3. Consulte `python scripts/conferencia.py assinaturas 1950 genesis 2` e registre o `recorte_sha256` do PDF conferido. A ferramenta prefere o recorte local e, na sua ausência, usa o fac-símile de `edicoes/`. Se restar dúvida sobre os limites ou uma página interna, abra um cartão que bloqueie o recorte e deixe a etapa pendente.

## Registrar o OCR

Acrescente `ocr_sha256` à ficha **somente depois** das duas leituras previstas no [AGENTS.md](../../AGENTS.md), do cotejo integral de versículos e notas e da resolução das dúvidas que bloqueiam a etapa. O comando `assinaturas` apenas informa os valores atuais. A assinatura do JSON identifica seu conteúdo e preserva a ordem dos versículos mesmo quando o Git muda os finais de linha. Uma revisão de trecho atesta apenas aquele trecho.

Quando a chamada estiver no título do capítulo, use `tituloNota` para a chave em `notas` e `tituloNotaSinal` para o sinal impresso, com a ênfase do exemplar. Em [Jeremias 52 da original](../../edicoes/figueiredo-original/jeremias/52.json), a chamada `<em>(a)</em>` precede o sumário e o rodapé continua na página seguinte. Confira o vínculo na leitura e na comparação.

## Trechos danificados

Fotografe ou recorte a linha diretamente da página da edição afetada. Inclua as palavras imediatamente anteriores e posteriores, ainda que estejam na linha de cima ou de baixo. Guarde a imagem em PNG ou JPEG junto ao JSON do capítulo em `edicoes/`. Conserve os traços que sobreviveram ao dano.

Use a lista `correcoes` da nota, com uma entrada por ocorrência, na ordem de leitura. Cada ocorrência tem `imagem` (caminho público), `descricao` (texto alternativo), `local` (edição, volume, página e passagem) e `explicacao` breve. Quando a página estiver em um PDF publicado, inclua `pdf` com a página do **recorte**, contando a partir de 1, por exemplo `22.pdf#page=2` no fim do caminho.

Se houver base para propor palavras, registre `sugestao` sem colchetes e `fonte.titulo` com a referência precisa. Acrescente `fonte.url` quando disponível. No ponto exato da lacuna, escreva a sugestão entre colchetes e preserve as palavras legíveis dos dois lados. Explique se outra edição confirma as palavras ou se um paralelo apenas sustenta o sentido. Sem sugestão fundamentada, indique `[trecho apagado]` e omita `sugestao`.

Para uma lacuna no texto do versículo, escreva os colchetes diretamente em `texto` e indique em `notaEditorial` a chave da nota que contém as `correcoes`. Por exemplo, em «C[o]llecta», o próprio `[o]` é a única chamada editorial visível. Quando houver várias lacunas, registre uma correção por ocorrência, na ordem de leitura. Cada trecho abre diretamente a fotografia, a localização, a explicação e a fonte que sustenta aquela sugestão. O mesmo vínculo serve para `[trecho apagado]` quando falta base para uma sugestão. As chamadas impressas continuam com seu sinal, sua posição e seu rodapé. Se a rasura estiver dentro de um rodapé impresso, registre a correção nesse rodapé. [Exemplo com várias lacunas em Romanos 6](../../edicoes/figueiredo-original/romanos/6.json)

O leitor transforma os colchetes vinculados a uma correção em links vermelhos. Na leitura do capítulo e na comparação, abra cada link e confira se o painel do trecho mostra a fotografia, a explicação e a fonte daquele trecho. Feche o painel para voltar à passagem. Registre no cartão e na ficha que a fotografia comprova o dano e que a redação proposta permanece conjectural. [Exemplo em Ap 22:5, nota (3)](../../edicoes/figueiredo/apocalipse/22.json) · [Fotografia da página 463](../../edicoes/figueiredo/apocalipse/22-nota-3.png)

## Consultar a evidência

```sh
python scripts/conferencia.py recorte 1950 genesis 2
python scripts/conferencia.py ocr 1950 genesis 2
```

O primeiro comando verifica as assinaturas, compara cada página do PDF com a faixa indicada do volume usando `pypdfium2` e consulta pendências de recorte. O segundo exige também o JSON conferido, sua estrutura válida e a ausência de bloqueios de OCR. É possível passar vários capítulos, como `2 3 4`. Use `original` para verificar a ficha da edição antiga junto com a base de 1950. O resultado atesta a correspondência com a leitura registrada. A decisão sobre o que a página diz exige olhar o impresso.

Uma alteração nos arquivos ou uma nova dúvida bloqueadora exige reavaliar a evidência afetada. Registre a decisão no mesmo cartão. Para uma correção de OCR, confira a alteração na imagem e o restante do capítulo previamente atestado antes de renovar sua assinatura.
