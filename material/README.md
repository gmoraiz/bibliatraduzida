# Material de digitalização

Guarde os volumes integrais de cada coleção e os recortes que servirão de fonte para a transcrição. Só este README entra no Git. Os scripts ficam em [scripts/](../scripts/).

| Coleção | Nomes locais dos volumes | Onde procurar Samuel |
| --- | --- | --- |
| [Figueiredo original, Google Drive](https://drive.google.com/drive/folders/1mvO_FCFjprnPMe1lRw9zQQ5FbRCMVkFC) | `biblia-figueiredo-original/at-01.pdf` a `at-17.pdf` e `nt-01.pdf` a `nt-06.pdf`. A numeração recomeça no Novo Testamento. | `at-05.pdf` |
| [Figueiredo 1950, Alexandria Católica](https://alexandriacatolica.blogspot.com/2021/01/colecao-biblia-vulgata-pe-figueiredo.html) | `biblia-figueiredo-1950/volume-01.pdf` a `volume-12.pdf`, seguindo os volumes do texto bíblico. | `volume-03.pdf`, “Reis — Livro primeiro” e “Reis — Livro segundo” |

Cada pasta de volumes baixados contém um `origens.tsv` local com nome de origem, link, número de páginas e SHA-256. A coleção original soma 10.334 páginas e os 12 volumes de 1950 somam 5.909. Em um clone novo, use as fontes acima para repor os PDFs.

```text
material/
  biblia-figueiredo-original/
    at-05.pdf
  biblia-figueiredo-1950/
    volume-03.pdf
  extracoes/
    biblia-figueiredo-original/
      1-samuel.pdf
      1-samuel/
        1.pdf
        2.pdf
    biblia-figueiredo-1950/
      1-samuel.pdf
      1-samuel/
        1.pdf
        2.pdf
```

O nome do livro segue o identificador do [catálogo](../src/data/catalog.js). Cada `<livro>.pdf` contém o livro inteiro daquela edição. Cada `<livro>/<n>.pdf` contém as páginas físicas do capítulo, numerado sem zero à esquerda. Use `introducao.pdf` quando houver introdução a conservar. As ferramentas criam as pastas de saída.

## Do volume ao capítulo

Execute os comandos na raiz do projeto, com Python 3. Para gerar e conferir os recortes, use `python -m pip install "pypdf>=5" "pypdfium2>=4"`. Nos exemplos, substitua cada `INICIO` e `FIM` pelas páginas físicas conferidas naquele PDF, contando a primeira como 1. Os dois extremos entram no recorte.

```sh
python scripts/recortar_pdf.py livro 1950 1-samuel "volume-03.pdf:INICIO:FIM"
python scripts/recortar_pdf.py capitulos 1950 1-samuel "1:INICIO:FIM" "2:INICIO:FIM"
```

O comando `livro` usa a paginação física **de cada volume**. Quando um livro atravessar dois volumes, passe os dois trechos em ordem de leitura. O sumário de 1950, por exemplo, situa Isaías nos volumes VI e VII.

```sh
python scripts/recortar_pdf.py livro 1950 isaias "volume-06.pdf:INICIO:FIM" "volume-07.pdf:INICIO:FIM"
```

O comando `capitulos` usa a paginação física **do livro extraído**, que recomeça em 1. É possível incluir `"introducao:INICIO:FIM"` junto aos capítulos. O utilitário preserva a fonte e recusa destinos já existentes. No mesmo lote, aceita a página de transição nos dois capítulos e aponta as páginas puladas entre capítulos consecutivos para conferência no volume.

Comece pela edição de 1950. Para montar um livro da original, primeiro conclua e registre a conferência do PDF e do OCR de 1950 de todos os capítulos no índice do livro. Para um pedido limitado a capítulos determinados, acrescente `--para-capitulos` com os números desse pedido. Nesse caso, o PDF do livro é material de apoio. Ao gerar os PDFs individuais, o comando `capitulos original` verifica novamente a base de cada capítulo. Para `introducao`, exige também o capítulo 1. As duas formas abaixo são alternativas para montar o mesmo PDF de apoio.

```sh
# Pedido do livro original inteiro
python scripts/recortar_pdf.py livro original 1-samuel "at-05.pdf:INICIO:FIM"
# Pedido referente apenas aos capítulos 1 e 2 da original
python scripts/recortar_pdf.py livro original 1-samuel "at-05.pdf:INICIO:FIM" --para-capitulos 1 2
python scripts/recortar_pdf.py capitulos original 1-samuel "1:INICIO:FIM" "2:INICIO:FIM"
```

A [rotina editorial](../AGENTS.md) define as evidências exigidas também para revisões de OCR já existente.

## Como aceitar um PDF de capítulo

1. Abra o volume da própria edição e localize o início do capítulo e as últimas palavras do último versículo. Confira também as páginas vizinhas quando existirem. Um cabeçalho corrido ou um número encontrado pelo OCR serve apenas para localizar uma página candidata.
2. A primeira página do recorte deve mostrar **o início efetivo do capítulo**, mesmo que o anterior termine nessa página. A última deve conter **o fim completo do último versículo**, mesmo que o capítulo seguinte já comece nela. Inclua **todas as páginas físicas entre as duas, em ordem**. Se o versículo termina em outra página, inclua essa página até sua última palavra. Uma página compartilhada pertence aos dois recortes.
3. Se uma nota do capítulo continuar numa página posterior ao último versículo, registre o volume e as páginas suplementares e leia a continuação diretamente ali para o OCR. Mantenha o PDF do capítulo terminando na página do último versículo.
4. Reabra o PDF gerado, leia as duas extremidades e compare as páginas com o intervalo que identificou no volume. O comando `conferir` faz uma comparação de imagem e tamanho, página a página, a 144 dpi, somente para leitura. Ele também aceita várias faixas de volume na ordem em que o livro foi montado. A verificação de que as páginas contêm os versículos corretos depende da leitura visual nos passos anteriores.
5. Registre a fonte e as páginas físicas, incluindo as suplementares, e a evidência de início e fim em `editorial/conferencias/<edição>/<livro>/<n>.json`, conforme o [AGENTS.md](../AGENTS.md). Se encontrar página ausente, imagem divergente ou limite incerto, registre a pendência para revisão e deixe o recorte em aberto.

Em **2 Samuel 2 de 1950**, a página física 120 do volume III contém o fim do capítulo 1 e o começo de 2:1. A página 124 contém o fim de 2:32 e o começo do capítulo 3. Para verificar as cinco páginas do PDF já publicado, execute:

```sh
python scripts/recortar_pdf.py conferir edicoes/figueiredo/2-samuel/2.pdf "material/biblia-figueiredo-1950/volume-03.pdf:120:124"
```

## Reutilizar um recorte publicado

Se faltar o recorte local, procure em `edicoes/figueiredo/<livro>/` (1950) ou `edicoes/figueiredo-original/<livro>/` (original). Aplique as verificações acima também aos recortes antigos e às cópias já presentes em `material/`. Depois de conferir o PDF, você pode reutilizá-lo na pasta de trabalho. Em um clone novo, reponha também o volume de origem para o cotejo. Por exemplo, os 24 PDFs de `edicoes/figueiredo/2-samuel/` correspondem a `material/extracoes/biblia-figueiredo-1950/2-samuel/`.

Guarde imagens de páginas, texto bruto e rascunhos em `material/`. Para renderizar todas as páginas do primeiro capítulo de 2 Samuel, use o Poppler a partir da raiz.

```sh
pdftoppm -r 300 -png material/extracoes/biblia-figueiredo-1950/2-samuel/1.pdf material/amostra
```

Se usar o Tesseract com o idioma português instalado, `tesseract material/amostra-1.png stdout -l por` produz um rascunho da primeira página desse recorte. A [rotina editorial](../AGENTS.md) define como conferir a leitura e salvar o JSON revisado.
