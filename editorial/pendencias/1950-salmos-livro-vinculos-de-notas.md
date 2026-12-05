# Conferir sete notas sem chamada em cinco Salmos

- Estado: backlog
- Prioridade: normal
- Bloqueia: ocr
- Edição: 1950
- Livro: salmos
- Capítulos: 14-16, 42, 63

O comando `python scripts/conferir_ocr.py 1950 salmos` encontrou sete textos de nota cujas chaves não aparecem em uma chamada nos [JSONs dos Salmos](../../edicoes/figueiredo/salmos/).

| Salmo | Chaves apontadas |
| --- | --- |
| 14 | `fn14_4b` |
| 15 | `fn15_1b`, `fn15_4b` |
| 16 | `fn16_14b`, `fn16_1b` |
| 42 | `fn42_titulo` |
| 63 | `fn63_7b` |

A constatação é estrutural. A página impressa ainda precisa ser cotejada para identificar se a chamada pertence a um versículo, título ou epígrafe. Ao resolver um capítulo, registrar a página e a evidência na seção de resolução e ajustar **Capítulos** para manter bloqueados os demais. No último capítulo, manter seu número e encerrar o cartão com a evidência. Se restar dúvida de leitura, abrir um cartão específico de revisão humana antes de liberar o Salmo desta triagem.
