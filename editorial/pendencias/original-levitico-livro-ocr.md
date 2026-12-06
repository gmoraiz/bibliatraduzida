# Transcrever Levítico na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: levitico
- Capítulos: 1-27

Os capítulos 1–27 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 27 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/levitico/) · [Textos de 1950](../../edicoes/figueiredo/levitico/) · [Volume da original](../../material/biblia-figueiredo-original/at-02.pdf)

Para cada capítulo, conferir o recorte de 1950 no volume e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 levitico N`, substituindo `N` pelo capítulo. [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 27 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original levitico N`.
