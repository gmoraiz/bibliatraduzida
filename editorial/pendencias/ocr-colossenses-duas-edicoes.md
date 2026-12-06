# Transcrever Colossenses em 1950 e na original

- Estado: backlog
- Prioridade: normal
- Livro: colossenses
- Capítulos: 1-4

Os capítulos 1–4 têm PDF nas duas edições. Falta o JSON de cada capítulo nas duas pastas. [PDFs de 1950](../../edicoes/figueiredo/colossenses/) · [PDFs da original](../../edicoes/figueiredo-original/colossenses/)

1. **1950.** Conferir o recorte no exemplar, registrar as páginas na ficha do capítulo e transcrever os versículos, o sumário e os rodapés. Fonte de 1950 em [volume-12.pdf](../../material/biblia-figueiredo-1950/volume-12.pdf).
2. **Original.** Para cada capítulo N, consultar `python scripts/conferencia.py ocr 1950 colossenses N`. Com a base aceita, conferir o PDF da original na própria fonte, registrar a ficha e transcrever o texto e as notas conforme o impresso. Fonte da original em [nt-05.pdf](../../material/biblia-figueiredo-original/nt-05.pdf).

Concluir quando os capítulos 1–4 tiverem JSON nas duas edições, com segunda leitura e evidência integral por capítulo. Validar com `python scripts/conferir_ocr.py 1950 colossenses` e `python scripts/conferir_ocr.py original colossenses`. Ao publicar o primeiro texto da original, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)
