# Transcrever 1 Reis em 1950 e na original

- Estado: em-andamento
- Prioridade: normal
- Livro: 1-reis
- Capítulos: 1-22

Os capítulos 1–22 têm PDF nas duas edições. O capítulo 5 está transcrito nas duas edições. Faltam os capítulos 1–4 e 6–22 em ambas. [PDFs de 1950](../../edicoes/figueiredo/1-reis/) · [PDFs da original](../../edicoes/figueiredo-original/1-reis/)

1. **1950.** Conferir o recorte no exemplar, registrar as páginas na ficha do capítulo e transcrever os versículos, o sumário e os rodapés. Fonte de 1950 em [volume-03.pdf](../../material/biblia-figueiredo-1950/volume-03.pdf).
2. **Original.** Para cada capítulo N, consultar `python scripts/conferencia.py ocr 1950 1-reis N`. Com a base aceita, conferir o PDF da original na própria fonte, registrar a ficha e transcrever o texto e as notas conforme o impresso. Fonte da original em [at-06.pdf](../../material/biblia-figueiredo-original/at-06.pdf). O tomo antigo identifica 1 Reis como o terceiro Livro dos Reis. Confirmar a abertura para distingui-lo de Samuel.

Concluir quando os capítulos 1–22 tiverem JSON nas duas edições, com segunda leitura e evidência integral por capítulo. Validar com `python scripts/conferir_ocr.py 1950 1-reis` e `python scripts/conferir_ocr.py original 1-reis`. Ao publicar o primeiro texto da original, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)

As 22 fichas dos recortes de 1950 identificam as páginas físicas 205–307 do volume III. A nota (3) de 17:24 continua na página 284. O capítulo 5 foi cotejado nas páginas 225–227. Na original, o PDF anteriormente publicado como capítulo 5 continha a narrativa da arca em 1 Samuel. O fac-símile corrigido reproduz as páginas físicas 59–64 do tomo VI (impressas 39–44), com os 18 versículos e as quatro notas.
