# Transcrever Filêmon em 1950 e na original

- Estado: backlog
- Prioridade: normal
- Livro: filemon
- Capítulos: 1

O capítulo 1 tem PDF nas duas edições. Falta o JSON nas duas pastas. [PDFs de 1950](../../edicoes/figueiredo/filemon/) · [PDFs da original](../../edicoes/figueiredo-original/filemon/)

1. **1950.** Conferir o recorte no exemplar, registrar as páginas na ficha do capítulo e transcrever os versículos, o sumário e os rodapés. Fonte de 1950 em [volume-12.pdf](../../material/biblia-figueiredo-1950/volume-12.pdf).
2. **Original.** Para cada capítulo N, consultar `python scripts/conferencia.py ocr 1950 filemon N`. Com a base aceita, conferir o PDF da original na própria fonte, registrar a ficha e transcrever o texto e as notas conforme o impresso. Fonte da original em [nt-05.pdf](../../material/biblia-figueiredo-original/nt-05.pdf).

Concluir quando o capítulo 1 tiver JSON nas duas edições, com segunda leitura e evidência integral por capítulo. Validar com `python scripts/conferir_ocr.py 1950 filemon` e `python scripts/conferir_ocr.py original filemon`. Ao publicar o primeiro texto da original, cadastrar o livro no índice da edição. [rotina editorial](../../AGENTS.md) · [ficha de conferência](../conferencias/README.md)
