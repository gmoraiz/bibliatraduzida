# Transcrever 2 Reis na edição original

- Estado: backlog
- Prioridade: normal
- Depende de: 1950-2-reis-livro-ocr
- Edição: original
- Livro: 2-reis
- Capítulos: 1-25

O capítulo 4 já tem PDF e pode seguir para OCR assim que a base de 1950 e o recorte da original forem aceitos. Os capítulos 1–3, 5–25 aguardam os PDFs do [cartão de recortes](original-2-reis-livro-recortes.md). [PDFs da original](../../edicoes/figueiredo-original/2-reis/)

Para cada capítulo N, verificar `python scripts/conferencia.py ocr 1950 2-reis N` e a ficha do recorte da original. Transcrever a grafia, o sumário, os versículos e as notas da própria edição, lendo também as páginas suplementares indicadas. Fonte em [at-06.pdf](../../material/biblia-figueiredo-original/at-06.pdf).

Concluir com os JSONs dos capítulos 1–25 em `edicoes/figueiredo-original/2-reis/`, duas leituras registradas por capítulo e validação com `python scripts/conferir_ocr.py original 2-reis`. Ao publicar o primeiro capítulo, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)
