# Transcrever Deuteronômio na edição original

- Estado: backlog
- Prioridade: normal
- Edição: original
- Livro: deuteronomio
- Capítulos: 1-34

Os capítulos 1–34 têm PDFs individuais na original e aguardam transcrição. A edição de 1950 já tem os 34 capítulos em JSON. [PDFs da original](../../edicoes/figueiredo-original/deuteronomio/) · [Textos de 1950](../../edicoes/figueiredo/deuteronomio/) · [Volume da original](../../material/biblia-figueiredo-original/at-03.pdf)

Para cada capítulo, conferir o recorte de 1950 no volume e cotejar integralmente o JSON existente, dos versículos aos rodapés. Registrar a evidência e verificar `python scripts/conferencia.py ocr 1950 deuteronomio N`, substituindo `N` pelo capítulo. [Fichas de conferência](../conferencias/README.md)

Com o capítulo de 1950 aceito, conferir no tomo da original as páginas do PDF correspondente e registrar a ficha do recorte. Transcrever o sumário, os versículos e as notas da original, incluindo as continuações em páginas suplementares. Fazer a segunda leitura e validar o JSON antes de registrar o OCR. [Rotina de transcrição e publicação](../../AGENTS.md)

Concluir quando os 34 capítulos constarem no índice da original e cada um passar em `python scripts/conferencia.py ocr original deuteronomio N`.
