# Edição e revisão do texto bíblico

Para pedidos de **revisão**, **separação de capítulos**, **OCR**, **busca no Wikisource** ou **backlog**, siga a [skill editorial do projeto](.agents/skills/biblia/SKILL.md), inclusive quando o usuário escrever só o verbo, o livro e os capítulos.

## Escolher a fonte

- Identifique edição, livro e capítulo no [catálogo](src/data/catalog.js). O [guia de material](material/README.md) relaciona as coleções, os nomes locais e a ordem dos volumes. Se um livro atravessar volumes, confira o fim de um e o início do seguinte e monte o recorte na ordem impressa. As duas edições portuguesas têm paginação, grafia e notas próprias.
- Para Samuel, leia a [pendência sobre a Douay-Rheims](README.md#retomada-por-samuel) antes de comparar os textos. Confira títulos do impresso, primeiras linhas e sequência de capítulos quando o nome histórico do livro diferir do identificador atual.

## Ordem obrigatória por capítulo

1. **Conferir o PDF de 1950.** A primeira página do recorte deve mostrar o início do capítulo, e a última deve conter o final completo do último versículo. Preserve todas as páginas intermediárias. Se o capítulo seguinte começar na última página, inclua-a nos dois recortes. Leia as notas que seguem além desse limite nas páginas suplementares do volume e registre onde encontrá-las. Aplique o mesmo critério à edição original quando chegar a vez dela.
2. **Transcrever ou revisar 1950.** Antes de cotejar texto, inclusive JSON legado, verifique a [ficha do recorte](editorial/conferencias/README.md) com `python scripts/conferencia.py recorte 1950 <livro> <capítulos>`. Se faltar a ficha, confira o recorte no volume. Uma revisão de um só versículo ou rodapé pode prosseguir após essa conferência, mas sua conclusão vale só para o trecho solicitado.
3. **Trabalhar na original.** Antes de iniciar o recorte, OCR, revisão ou correção da original, execute `python scripts/conferencia.py ocr 1950 <livro> <capítulos>` para os capítulos pedidos. Exija o recorte íntegro e o OCR de 1950 integralmente cotejado, inclusive para capítulos antigos com PDF e JSON já existentes. Prepare primeiro a base que faltar. Se faltar acesso ao volume ou persistir dúvida de leitura, registre o bloqueio, identifique os capítulos atingidos e prossiga com os independentes. Em uma revisão pedida apenas para relatar, preserve os textos já publicados e informe a preparação ainda necessária.

A ordem é por capítulo das duas edições portuguesas. Para transcrever ou revisar a original, com a base de 1950 pronta, confira também o recorte da original com `python scripts/conferencia.py recorte original <livro> <capítulos>`. O inglês e o latim podem ser buscados independentemente. A leitura visual é que certifica o texto.

## Transcrever e conferir

1. Abra as imagens das páginas em ordem. Identifique título, sumário, colunas, versículos, chamadas de notas e rodapés. Use a camada de texto do PDF ou um OCR em português para obter um rascunho quando ajudar.
2. Confira a transcrição linha a linha com a imagem da **mesma edição**. Cada palavra, frase, acento e sinal de pontuação precisa de evidência no exemplar. É proibido completar por plausibilidade, memória, tradução ou semelhança com outra edição. Na original, 1950 pode indicar **onde procurar** uma passagem. Confirme a leitura na imagem antiga antes de transcrevê-la. Preserve divergências entre as edições, inclusive grafia, numeração e ênfases. Reúna palavras hifenizadas apenas por quebra de linha. Em páginas compartilhadas, atribua cada versículo e nota ao seu capítulo.
3. Faça uma segunda leitura, incluindo o início e o fim do capítulo e os rodapés. Confira se alguma linha se perdeu entre colunas, se as notas terminam na página seguinte e se cada chamada aponta para o texto correspondente. Inglês e latim auxiliam a localizar passagens. Uma leitura incerta em português precisa de confirmação no exemplar.
4. Se a imagem continuar ilegível após ampliar e conferir o contexto, use `[ilegível]` **apenas no rascunho local** e abra ou atualize um [cartão de revisão humana](editorial/README.md). Identifique edição, livro, capítulo, versículo ou nota, PDF e página física, trecho afetado e o que o humano precisa decidir. Uma hipótese, se útil, fica identificada no cartão. Mantenha o texto existente e o capítulo pendentes até haver evidência para a leitura. Uma dúvida já registrada deve reaparecer no relato mesmo que o validador de JSON passe.

## Salvar o resultado

- O texto revisado fica em `edicoes/<edição>/<livro>/<n>.json`. Use `figueiredo` para 1950 e `figueiredo-original` para a original. Hoje o leitor usa a original como fac-símile. Ao publicar seu primeiro texto, crie o índice do livro e cadastre essa edição em `edicoes/index.json` com os livros que tenham texto.
- Siga o formato do acervo. `num` identifica o capítulo, `sumario` guarda o sumário impresso e `versiculos` guarda os pares `n` e `texto` na ordem da edição. Uma `nota` remete a uma chave de `notas` com `rotulo` e `texto`. Preserve `sumarioNota`, epígrafes (`n: 0`) e itens `tipo: "bio"` quando existirem. A introdução do livro vai em `index.json`, campo `introducao`. [Exemplo com notas](edicoes/figueiredo/genesis/1.json) · [Exemplo com nota de sumário](edicoes/figueiredo/salmos/3.json)
- Execute `python scripts/conferir_ocr.py 1950 1-samuel`, ajustando edição e livro. Confira a sequência impressa e investigue lacunas ou duplicatas. O índice pode listar capítulos planejados antes da transcrição. Use os JSONs efetivamente presentes e a conferência visual para relatar o progresso.
- Mantenha o rascunho em `material/` enquanto houver dúvida. Para concluir, valide o JSON e registre a [evidência visual](editorial/conferencias/README.md). No relato ao usuário, identifique edição e escopo efetivamente conferidos, páginas de origem, capítulos pendentes e links dos cartões que exigem decisão. Separe as partes já conferidas das ainda abertas ao resumir um livro. Atualize os índices somente quando a publicação exigir. Preserve a ordem canônica e os capítulos existentes.

## Comparar com o Wikisource

O [extrator do Wikisource](scripts/extrair_wikisource.py) usa Python 3.9+ e `lxml` (`python -m pip install lxml`). Execute `python scripts/extrair_wikisource.py douay-rheims 1-samuel` ou troque a edição por `vulgata`. Para repetir a extração a partir do HTML completo salvo da página oficial, acrescente `--html ARQUIVO`. Confira os JSONs em `material/wikisource/<edição>/<livro>/`. A reexecução aceita uma cópia idêntica e avisa quando a pasta já contém outra revisão.

Antes de publicar, confira a identidade do livro, títulos, âncoras, capítulos, versículos, notas e o campo `link`. Conserve as anotações editoriais já conferidas e registre divergências de versificação. [Douay-Rheims, Challoner](https://en.wikisource.org/wiki/Bible_(Douay-Rheims,_Challoner)) · [Vulgata Clementina](https://la.wikisource.org/wiki/Vulgata_Clementina)
