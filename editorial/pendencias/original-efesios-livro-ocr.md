# Transcrever Efésios na edição original

- Estado: backlog
- Prioridade: normal
- Depende de: 1950-efesios-livro-ocr
- Edição: original
- Livro: efesios
- Capítulos: 1-6

O capítulo 4 já tem PDF e pode seguir para OCR assim que a base de 1950 e o recorte da original forem aceitos. Os capítulos 1–3, 5–6 aguardam os PDFs do [cartão de recortes](original-efesios-livro-recortes.md). [PDFs da original](../../edicoes/figueiredo-original/efesios/)

Para cada capítulo N, verificar `python scripts/conferencia.py ocr 1950 efesios N` e a ficha do recorte da original. Transcrever a grafia, o sumário, os versículos e as notas da própria edição, lendo também as páginas suplementares indicadas. Fonte em [nt-04.pdf](../../material/biblia-figueiredo-original/nt-04.pdf).

Concluir com os JSONs dos capítulos 1–6 em `edicoes/figueiredo-original/efesios/`, duas leituras registradas por capítulo e validação com `python scripts/conferir_ocr.py original efesios`. Ao publicar o primeiro capítulo, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)
