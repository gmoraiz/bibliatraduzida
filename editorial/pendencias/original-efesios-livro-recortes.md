# Separar 5 capítulos de Efésios na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: efesios
- Capítulos: 1-3, 5-6
- Depende de: 1950-efesios-livro-ocr

O capítulo 4 já tem PDF individual. Localizar a abertura da epístola após Gálatas e conferir as páginas compartilhadas com o capítulo 4. A fonte é o [tomo IV do Novo Testamento](../../material/biblia-figueiredo-original/nt-04.pdf).

Cada capítulo pode ser recortado assim que a conferência de 1950 comprovar seu PDF e seu OCR integral. Antes de começar, executar `python scripts/conferencia.py ocr 1950 efesios N`, substituindo `N` pelo capítulo.

Entregar os 5 PDFs em `edicoes/figueiredo-original/efesios/<n>.pdf`. Reabrir cada um e comparar com o volume, desde a página de abertura até a última palavra do versículo final, incluindo as páginas intermediárias e as compartilhadas. Registrar na ficha de cada capítulo as páginas físicas, a evidência das duas extremidades e as páginas suplementares das notas que continuarem adiante. [Modelo de ficha](../conferencias/README.md)

Os PDFs conferidos serão usados na [tarefa de OCR de Efésios](original-efesios-livro-ocr.md).
