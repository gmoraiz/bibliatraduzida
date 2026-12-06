# Transcrever Provérbios na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: proverbios
- Capítulos: 1-31

Os capítulos 1–31 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 31 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/proverbios/) · [Textos de 1950](../../edicoes/figueiredo/proverbios/) · [Volume da original](../../material/biblia-figueiredo-original/at-11.pdf)

Na edição de 1950, usar o volume V para os capítulos 1–19 e o volume VI para 20–31. Conferir cada recorte no volume correspondente e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 proverbios N`, substituindo `N` pelo capítulo. [Volume V](../../material/biblia-figueiredo-1950/volume-05.pdf) · [Volume VI](../../material/biblia-figueiredo-1950/volume-06.pdf) · [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 31 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original proverbios N`.
