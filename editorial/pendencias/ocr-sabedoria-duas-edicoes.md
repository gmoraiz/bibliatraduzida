# Transcrever Sabedoria em 1950 e na original

- Estado: backlog
- Prioridade: normal
- Livro: sabedoria
- Capítulos: 1-19

Os capítulos 1–19 têm PDF nas duas edições. Falta o JSON de cada capítulo nas duas pastas. [PDFs de 1950](../../edicoes/figueiredo/sabedoria/) · [PDFs da original](../../edicoes/figueiredo-original/sabedoria/)

1. **1950.** Conferir o recorte no exemplar, registrar as páginas na ficha do capítulo e transcrever os versículos, o sumário e os rodapés. Fonte de 1950 em [volume-06.pdf](../../material/biblia-figueiredo-1950/volume-06.pdf).
2. **Original.** Para cada capítulo N, consultar `python scripts/conferencia.py ocr 1950 sabedoria N`. Com a base aceita, conferir o PDF da original na própria fonte, registrar a ficha e transcrever o texto e as notas conforme o impresso. Fonte da original em [at-12.pdf](../../material/biblia-figueiredo-original/at-12.pdf).

Concluir quando os capítulos 1–19 tiverem JSON nas duas edições, com segunda leitura e evidência integral por capítulo. Validar com `python scripts/conferir_ocr.py 1950 sabedoria` e `python scripts/conferir_ocr.py original sabedoria`. Ao publicar o primeiro texto da original, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)
