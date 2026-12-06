# Separar 11 capítulos de Hebreus na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: hebreus
- Capítulos: 1-6, 8-10, 12-13
- Depende de: 1950-hebreus-livro-ocr

Os capítulos 7 e 11 já têm PDFs individuais. Localizar a epístola depois de Filêmon e conferir as transições com esses dois capítulos. A fonte é o [tomo V do Novo Testamento](../../material/biblia-figueiredo-original/nt-05.pdf).

Cada capítulo pode ser recortado assim que a conferência de 1950 comprovar seu PDF e seu OCR integral. Antes de começar, executar `python scripts/conferencia.py ocr 1950 hebreus N`, substituindo `N` pelo capítulo.

Entregar os 11 PDFs em `edicoes/figueiredo-original/hebreus/<n>.pdf`. Reabrir cada um e comparar com o volume, desde a página de abertura até a última palavra do versículo final, incluindo as páginas intermediárias e as compartilhadas. Registrar na ficha de cada capítulo as páginas físicas, a evidência das duas extremidades e as páginas suplementares das notas que continuarem adiante. [Modelo de ficha](../conferencias/README.md)

Os PDFs conferidos serão usados na [tarefa de OCR de Hebreus](original-hebreus-livro-ocr.md).
