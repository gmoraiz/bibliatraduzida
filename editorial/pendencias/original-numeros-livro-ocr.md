# Transcrever Números na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: numeros
- Capítulos: 1-36

Os capítulos 1–36 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 36 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/numeros/) · [Textos de 1950](../../edicoes/figueiredo/numeros/) · [Volume da original](../../material/biblia-figueiredo-original/at-03.pdf)

Em 1950, há vínculos de notas a resolver nos capítulos 1–2, 4–7, 10–12, 14–15, 21–26, 28, 31–33 e 35. Retomar o cartão existente ao conferir cada um desses capítulos. [Vínculos de notas de Números](1950-numeros-livro-vinculos-de-notas.md)

Para cada capítulo, conferir o recorte de 1950 no volume e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 numeros N`, substituindo `N` pelo capítulo. [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 36 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original numeros N`.
