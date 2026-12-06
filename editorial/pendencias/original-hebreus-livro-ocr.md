# Transcrever Hebreus na edição original

- Estado: backlog
- Prioridade: normal
- Depende de: 1950-hebreus-livro-ocr
- Edição: original
- Livro: hebreus
- Capítulos: 1-13

Os capítulos 7, 11 já têm PDF e podem seguir para OCR assim que a base de 1950 e o recorte da original forem aceitos. Os capítulos 1–6, 8–10, 12–13 aguardam os PDFs do [cartão de recortes](original-hebreus-livro-recortes.md). [PDFs da original](../../edicoes/figueiredo-original/hebreus/)

Para cada capítulo N, verificar `python scripts/conferencia.py ocr 1950 hebreus N` e a ficha do recorte da original. Transcrever a grafia, o sumário, os versículos e as notas da própria edição, lendo também as páginas suplementares indicadas. Fonte em [nt-05.pdf](../../material/biblia-figueiredo-original/nt-05.pdf).

Concluir com os JSONs dos capítulos 1–13 em `edicoes/figueiredo-original/hebreus/`, duas leituras registradas por capítulo e validação com `python scripts/conferir_ocr.py original hebreus`. Ao publicar o primeiro capítulo, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)
