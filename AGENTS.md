# Interface web e Android

O site usa Astro e o [app planejado](docs/plano-android.md) usa Kotlin e Jetpack Compose. Para mudanças que afetem telas, texto renderizado, gestos, navegação ou estados visíveis de qualquer uma das plataformas, siga o [roteiro de comparação](docs/android/paridade.md).

- Localize o fluxo no [inventário](docs/android/recursos.md) e confira o mesmo conteúdo e estado nas duas interfaces disponíveis. Compare antes e depois na plataforma alterada. No relato ou PR, inclua os cenários, a evidência e as diferenças intencionais com sua justificativa.
- Preserve Literata e as cores dos dois temas em [shared/tema.json](shared/tema.json). O layout pode variar para favorecer a leitura, os controles e a acessibilidade nativos. Ao mudar um comportamento de referência, atualize o inventário e o cenário correspondente.
- Se uma tela ainda não existir ou uma verificação não puder ser executada, identifique a pendência e confira a parte disponível. Não declare paridade sem conferir. Alterações exclusivamente editoriais continuam seguindo as regras abaixo.

## Entrega do APK pelo Google Drive

O usuário autoriza, sem nova confirmação, o envio do APK deste projeto para a raiz de Meu Drive no Google Drive pessoal dele. Use sempre o nome `bibliatraduzida.apk` e mantenha o acesso privado.

Se o arquivo já existir, envie o APK como nova versão do mesmo arquivo para substituir a anterior e preservar o link. Na primeira entrega com esse nome, se houver apenas a versão anterior `Biblia-Traduzida-Liturgia.apk`, renomeie-a para `bibliatraduzida.apk` e atualize-a. Se nenhum dos dois existir, crie o arquivo. Confira a conclusão do envio e informe o link ao usuário.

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
3. Faça uma segunda leitura, incluindo o início e o fim do capítulo e os rodapés. Confira se alguma linha se perdeu entre colunas, se as notas terminam na página seguinte e se cada chamada aponta para o texto correspondente. Preserve o sinal e a posição da chamada que o exemplar traz. Em 1950 é comum a chamada numérica ao fim do versículo. Na original, letras como `(a)` e `(b)` podem aparecer entre palavras, repetir-se em outra página ou remeter a rodapés com letras divergentes. Confira cada vínculo pela passagem e conserve também o rótulo impresso no rodapé. Inglês e latim auxiliam a localizar passagens. Uma leitura incerta em português precisa de confirmação no exemplar.
4. Quando uma rasura, falha de impressão ou perda na digitalização impedir a leitura, guarde a fotografia ampliada da **linha da própria edição**, com palavras vizinhas suficientes para localizar o defeito. Use `[ilegível]` apenas no rascunho. Abra ou atualize o [cartão do trecho](editorial/README.md) com edição, passagem, página e fontes consultadas. Na edição para leitura, aplique a [convenção para trechos danificados](editorial/conferencias/README.md#trechos-danificados). Uma sugestão exige fundamento identificável e aparece entre colchetes. Sem base para uma sugestão, publique a foto com a indicação editorial `[trecho apagado]` se o restante da passagem estiver conferido. Outras dúvidas de leitura seguem pendentes para revisão humana.
5. Registre na ficha e no cartão o alcance da perda e a solução editorial adotada. A convenção permite concluir o capítulo após as duas leituras, preservando a incerteza e a evidência no rodapé. Se aparecer um exemplar legível, volte ao cartão para conferir a leitura. Mencione a lacuna no relato do livro.

## Salvar o resultado

- O texto revisado fica em `edicoes/<edição>/<livro>/<n>.json`. Use `figueiredo` para 1950 e `figueiredo-original` para a original. Ao publicar o primeiro capítulo de um livro, confira seu índice e seu cadastro na edição em `edicoes/index.json`.
- Siga o formato do acervo. `num` identifica o capítulo, `sumario` guarda o sumário impresso e `versiculos` guarda os pares `n` e `texto` na ordem da edição. Uma `nota` remete a uma chave de `notas` com `rotulo` e `texto`. Preserve `sumarioNota`, epígrafes (`n: 0`) e itens `tipo: "bio"` quando existirem. A introdução do livro vai em `index.json`, campo `introducao`. [Exemplo com notas](edicoes/figueiredo/genesis/1.json) · [Exemplo com nota de sumário](edicoes/figueiredo/salmos/3.json)
- O campo legado `nota` apresenta a chamada numérica de fim de versículo como `[1]`, `[2]` etc. Em 1 Samuel 1:1 de 1950, por exemplo, o impresso traz `(1)` ao final. Para registrar o sinal exato de uma chamada nova, envolva-o no próprio `texto` com `<sup data-nota="chave">(1)</sup>` ou `<sup data-nota="chave"><em>(a)</em></sup>`, conforme a grafia, ênfase e posição no exemplar. Cada chamada abre seu próprio rodapé em `notas`, inclusive se houver várias no mesmo versículo. Use um único vínculo por chamada. Abra as notas na leitura do capítulo e na comparação para conferir o sinal visível, a posição e o rodapé de destino. [Exemplo na original](edicoes/figueiredo-original/1-samuel/1.json)
- Guarde em `margem` do versículo a data ou anotação que o exemplar imprime na margem sem chamada. O leitor a identifica como “À margem”. [Data marginal e duas chamadas em 1 Samuel 13:1](edicoes/figueiredo-original/1-samuel/13.json)
- Execute `python scripts/conferir_ocr.py 1950 1-samuel`, ajustando edição e livro. Confira a sequência impressa e investigue lacunas ou duplicatas. O índice pode listar capítulos planejados antes da transcrição. Use os JSONs efetivamente presentes e a conferência visual para relatar o progresso.
- Mantenha o rascunho em `material/` enquanto houver dúvida. Para concluir, valide o JSON e registre a [evidência visual](editorial/conferencias/README.md). No relato ao usuário, identifique edição e escopo efetivamente conferidos, páginas de origem, capítulos pendentes e links dos cartões que exigem decisão. Separe as partes já conferidas das ainda abertas ao resumir um livro. Atualize os índices somente quando a publicação exigir. Preserve a ordem canônica e os capítulos existentes.

## Comparar com o Wikisource

O [extrator do Wikisource](scripts/extrair_wikisource.py) usa Python 3.9+ e `lxml` (`python -m pip install lxml`). Execute `python scripts/extrair_wikisource.py douay-rheims 1-samuel` ou troque a edição por `vulgata`. Para repetir a extração a partir do HTML completo salvo da página oficial, acrescente `--html ARQUIVO`. Confira os JSONs em `material/wikisource/<edição>/<livro>/`. A reexecução aceita uma cópia idêntica e avisa quando a pasta já contém outra revisão.

Antes de publicar, confira a identidade do livro, títulos, âncoras, capítulos, versículos, notas e o campo `link`. Conserve as anotações editoriais já conferidas e registre divergências de versificação. [Douay-Rheims, Challoner](https://en.wikisource.org/wiki/Bible_(Douay-Rheims,_Challoner)) · [Vulgata Clementina](https://la.wikisource.org/wiki/Vulgata_Clementina)
