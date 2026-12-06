# Transcrever Esdras na edição original

- Estado: concluido
- Prioridade: normal
- Depende de: 1950-esdras-livro-ocr
- Edição: original
- Livro: esdras
- Capítulos: 1-10

Ao abrir este cartão, apenas o capítulo 4 tinha PDF. Os demais foram preparados no [cartão de recortes](original-esdras-livro-recortes.md). [PDFs da original](../../edicoes/figueiredo-original/esdras/)

Para cada capítulo N, verificar `python scripts/conferencia.py ocr 1950 esdras N` e a ficha do recorte da original. Transcrever a grafia, o sumário, os versículos e as notas da própria edição, lendo também as páginas suplementares indicadas. Fonte em [at-08.pdf](../../material/biblia-figueiredo-original/at-08.pdf).

Concluir com os JSONs dos capítulos 1–10 em `edicoes/figueiredo-original/esdras/`, duas leituras registradas por capítulo e validação com `python scripts/conferir_ocr.py original esdras`. Ao publicar o primeiro capítulo, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)

## Resolução

Os capítulos 1–10 foram transcritos e relidos no tomo VIII, páginas físicas 41–113 (páginas impressas 1–73). A conferência abrangeu os dez sumários, os 280 versículos, as 78 notas e as nove datas marginais. As notas foram abertas na leitura do capítulo e na comparação com 1950. A validação estrutural e a verificação das fichas passaram nos dez capítulos. [Transcrições e fac-símiles](../../edicoes/figueiredo-original/esdras/) · [Fichas por capítulo](../conferencias/original/esdras/)

O livro está cadastrado na edição original. A prefação das páginas físicas 27–40 está transcrita no índice do livro e tem fac-símile próprio. [Índice de Esdras](../../edicoes/figueiredo-original/esdras/index.json)
