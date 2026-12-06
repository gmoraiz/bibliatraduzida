# Separar 5 capítulos de Efésios na edição original

- Estado: concluido
- Prioridade: normal
- Edição: original
- Livro: efesios
- Capítulos: 1-3, 5-6
- Depende de: 1950-efesios-livro-ocr

O capítulo 4 já tem PDF individual. Localizar a abertura da epístola após Gálatas e conferir as páginas compartilhadas com o capítulo 4. A fonte é o [tomo IV do Novo Testamento](../../material/biblia-figueiredo-original/nt-04.pdf).

Cada capítulo pode ser recortado assim que a conferência de 1950 comprovar seu PDF e seu OCR integral. Antes de começar, executar `python scripts/conferencia.py ocr 1950 efesios N`, substituindo `N` pelo capítulo.

Entregar os 5 PDFs em `edicoes/figueiredo-original/efesios/<n>.pdf`. Reabrir cada um e comparar com o volume, desde a página de abertura até a última palavra do versículo final, incluindo as páginas intermediárias e as compartilhadas. Registrar na ficha de cada capítulo as páginas físicas, a evidência das duas extremidades e as páginas suplementares das notas que continuarem adiante. [Modelo de ficha](../conferencias/README.md)

Os PDFs conferidos serão usados na [tarefa de OCR de Efésios](original-efesios-livro-ocr.md).

## Resolução

A prefação ocupa as páginas físicas 283–284 do tomo IV do Novo Testamento. Os seis capítulos ocupam, na ordem, as páginas 285–291, 291–297, 298–304, 304–312, 312–322 e 322–329. O bloco completo corresponde às páginas impressas 255–301. Foram preparados os capítulos 1–3, 5–6 e a prefação. No PDF anterior do capítulo 4 estavam apenas as páginas 305–311. A página 304 traz o primeiro versículo e a 312 completa o versículo 31 e traz o 32. [Prefação](../../edicoes/figueiredo-original/efesios/introducao.pdf) · [Capítulo 4](../../edicoes/figueiredo-original/efesios/4.pdf)

Os seis PDFs e a prefação foram comparados página a página com o tomo. A nota (h) de 2:22 continua na primeira página do PDF do capítulo 3, onde se lê o fecho “Versão Ethiopica. Pereira.”. A ficha de 2 indica essa página suplementar e a transcrição reúne o rodapé completo em 2:22. [Ficha de 2](../conferencias/original/efesios/2.json) · [Página suplementar](../../edicoes/figueiredo-original/efesios/3.pdf#page=1) · [Seis fichas](../conferencias/original/efesios/)
