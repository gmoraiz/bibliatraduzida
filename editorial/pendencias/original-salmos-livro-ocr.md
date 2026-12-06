# Transcrever Salmos na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: salmos
- Capítulos: 1-150

Os capítulos 1–150 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 150 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/salmos/) · [Textos de 1950](../../edicoes/figueiredo/salmos/)

Na original, os Salmos 1–67 estão no tomo IX do Antigo Testamento e os Salmos 68–150, no tomo X. [Tomo IX](../../material/biblia-figueiredo-original/at-09.pdf) · [Tomo X](../../material/biblia-figueiredo-original/at-10.pdf)

Os vínculos de sete notas de 1950 precisam de conferência nos Salmos 14–16, 42 e 63. Retomar o cartão existente ao trabalhar nesses salmos. [Vínculos de notas dos Salmos](1950-salmos-livro-vinculos-de-notas.md)

Para cada capítulo, conferir o recorte de 1950 no volume e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 salmos N`, substituindo `N` pelo capítulo. [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 150 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original salmos N`.
