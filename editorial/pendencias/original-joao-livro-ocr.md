# Transcrever João na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: joao
- Capítulos: 1-21

Os capítulos 1–21 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 21 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/joao/) · [Textos de 1950](../../edicoes/figueiredo/joao/) · [Volume da original](../../material/biblia-figueiredo-original/nt-02.pdf)

Para cada capítulo, conferir o recorte de 1950 no volume e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 joao N`, substituindo `N` pelo capítulo. [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 21 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original joao N`.
