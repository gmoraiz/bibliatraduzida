# Transcrever Efésios na edição original

- Estado: concluido
- Prioridade: normal
- Depende de: 1950-efesios-livro-ocr
- Edição: original
- Livro: efesios
- Capítulos: 1-6

O capítulo 4 já tem PDF e pode seguir para OCR assim que a base de 1950 e o recorte da original forem aceitos. Os capítulos 1–3, 5–6 aguardam os PDFs do [cartão de recortes](original-efesios-livro-recortes.md). [PDFs da original](../../edicoes/figueiredo-original/efesios/)

Para cada capítulo N, verificar `python scripts/conferencia.py ocr 1950 efesios N` e a ficha do recorte da original. Transcrever a grafia, o sumário, os versículos e as notas da própria edição, lendo também as páginas suplementares indicadas. Fonte em [nt-04.pdf](../../material/biblia-figueiredo-original/nt-04.pdf).

Concluir com os JSONs dos capítulos 1–6 em `edicoes/figueiredo-original/efesios/`, duas leituras registradas por capítulo e validação com `python scripts/conferir_ocr.py original efesios`. Ao publicar o primeiro capítulo, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)

## Resolução

Foram cotejados a prefação, os seis sumários, os 155 versículos, os 47 rodapés, as referências marginais em 4:8 e 6:2 e a indicação de fim da epístola. As duas leituras cobriram as páginas físicas 283–329 do tomo IV, inclusive a continuação da nota de 2:22 na página 298. O índice da edição inclui o livro, e cada capítulo tem ficha de recorte e OCR. [Índice e prefação](../../edicoes/figueiredo-original/efesios/index.json) · [Fichas](../conferencias/original/efesios/) · [Páginas por capítulo](original-efesios-livro-recortes.md)

Sete restituições de letras em cinco rodapés permanecem conjecturais. Os colchetes delimitam as letras propostas. As fotografias e os fundamentos de leitura estão vinculados às chamadas do exemplar. [1:11 (d)](original-efesios-1-11-nota-d.md) · [3:5 (c)](original-efesios-3-5-nota-c.md) · [3:18 (g)](original-efesios-3-18-nota-g.md) · [4:8 (a)](original-efesios-4-8-nota-a.md) · [6:12 (d)](original-efesios-6-12-nota-d.md)

Na leitura de cada capítulo e na comparação com 1950, foram abertas as 47 chamadas da original e as 25 de 1950. Em cada caso foram conferidos o versículo, o sinal, o rótulo e o texto de destino. As imagens das linhas danificadas também abriram nos dois modos.
