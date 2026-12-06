# Transcrever Gênesis na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: genesis
- Capítulos: 1-50

Os capítulos 1–50 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 50 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/genesis/) · [Textos de 1950](../../edicoes/figueiredo/genesis/) · [Volume da original](../../material/biblia-figueiredo-original/at-01.pdf)

Gênesis 2 de 1950 já tem a ficha do recorte. Em Gênesis 1, a pontuação da nota de 1:1 aguarda decisão humana. Os demais capítulos podem avançar independentemente. [Ficha de Gênesis 2](../conferencias/1950/genesis/2.json) · [Cartão da nota de Gênesis 1](1950-genesis-1-nota-fn1-1.md)

Para cada capítulo, conferir o recorte de 1950 no volume e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 genesis N`, substituindo `N` pelo capítulo. [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 50 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original genesis N`.
