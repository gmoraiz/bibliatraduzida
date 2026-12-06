# Separar 24 capítulos de 2 Reis na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: 2-reis
- Capítulos: 1-3, 5-25
- Depende de: 1950-2-reis-livro-ocr

O capítulo 4 já tem PDF individual. O livro corresponde ao quarto livro dos Reis no tomo. Usar o início e o fim do capítulo 4 como referências para os recortes vizinhos. A fonte é o [tomo VI do Antigo Testamento](../../material/biblia-figueiredo-original/at-06.pdf).

Cada capítulo pode ser recortado assim que a conferência de 1950 comprovar seu PDF e seu OCR integral. Antes de começar, executar `python scripts/conferencia.py ocr 1950 2-reis N`, substituindo `N` pelo capítulo.

Entregar os 24 PDFs em `edicoes/figueiredo-original/2-reis/<n>.pdf`. Reabrir cada um e comparar com o volume, desde a página de abertura até a última palavra do versículo final, incluindo as páginas intermediárias e as compartilhadas. Registrar na ficha de cada capítulo as páginas físicas, a evidência das duas extremidades e as páginas suplementares das notas que continuarem adiante. [Modelo de ficha](../conferencias/README.md)

Os PDFs conferidos serão usados na [tarefa de OCR de 2 Reis](original-2-reis-livro-ocr.md).
