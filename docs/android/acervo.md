# Acervo no Android

[Plano de trabalho](../plano-android.md) · [Recursos do leitor](recursos.md) · [Conferência das plataformas](paridade.md)

**Compromisso do app** — toda versão inclui os JSONs da revisão publicada escolhida para aquela compilação. A primeira leitura, inclusive de um livro nunca aberto, funciona em modo avião. O leitor pode baixar revisões posteriores por livro.

## Etapa 5.2 no Android 0.5.2

Em **Menu → Textos e atualizações**, a folha inferior segue o padrão da comparação. **Fechar** e **Verificar atualizações** ficam juntos no rodapé. Se faltar largura com fonte ampliada, os botões podem ocupar duas linhas. A data da revisão identifica os textos instalados. A data da última verificação só aparece depois de uma consulta concluída com sucesso. Uma nova tentativa que falhe conserva essa data.

Se o servidor responder HTTP 404 ou 410 à consulta de `/textos.json`, o painel informa que o catálogo ainda está indisponível. Se a resposta for ao pedido de um livro, o leitor pode consultar o catálogo novamente. A mensagem de falta de internet depende de falha de transporte e ausência de rede no Android. Há mensagens próprias para erro do serviço, gravação no aparelho, espaço insuficiente e validação.

Uma nova revisão aparece com os livros de cada edição e o tamanho a baixar. A seta circular permite verificar novamente. **Atualizar textos** inicia um trabalho único do WorkManager. Fechar o painel mantém a tarefa. **Pausar** conserva pacotes completos e validados. O livro interrompido recomeça do início. Se todos os arquivos já estiverem prontos, **Concluir atualização** usa a cópia local. A passagem aberta conserva sua revisão até **Reabrir passagem** ou uma nova abertura do processo. A remoção exige confirmação e preserva as preferências de leitura.

O [build do site](../../scripts/pwa.mjs) grava `/textos.json` após gerar os pacotes do PWA. O Android consulta a origem HTTPS fixa do projeto, sem redirecionamentos. O manifesto traz o esquema, a versão mínima do aplicativo, a navegação e as assinaturas dos livros. O horário do commit em segundos identifica a publicação. Gere o site e o APK a partir de commits identificados e publique em ordem crescente. Duas versões com o mesmo horário não avançam a revisão. O hash do conteúdo cobre o índice seguido dos capítulos em ordem, em UTF-8 com CRLF convertido em LF e um byte nulo após cada arquivo. Outra assinatura SHA-256 cobre os bytes gzip servidos pelo Pages.

O [validador](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/TextRelease.kt) confere caminhos, limites, assinaturas, capítulos e notas, e refaz os sumários. O [armazenamento](../../apps/android/app/src/main/java/com/bibliatraduzida/reader/TextStore.kt) guarda os livros por assinatura em área privada excluída do backup. A troca do manifesto ativo usa uma renomeação atômica no mesmo diretório. Uma nova instalação do APK reaproveita a revisão local mais recente quando todos os livros continuam disponíveis. Na abertura do processo, o leitor descarta arquivos temporários e diretórios sem referência.

### Repetir a verificação

1. Na raiz, execute `node --test tests/pwa.test.js` e `npm run build` com Node 20 ou posterior.
2. No PowerShell, defina `$env:ANDROID_TEXT_PACKAGES = (Resolve-Path dist).Path` e entre em `apps/android`.
3. Execute `.\gradlew.bat :app:testDebugUnitTest --tests "*TextStoreTest" --rerun`. A variável habilita a verificação de todos os pacotes gerados contra o APK. Os demais testes usam uma revisão temporária de Gênesis de 1950. Interrompem a escrita e a ativação, reabrem o armazenamento, conferem passagem, nota e índice sem rede e simulam falta de espaço, pacote truncado, esquema incompatível, atualização do APK e remoção.

O PWA oferece baixar a coleção inteira. O Android já inclui os textos e só oferece buscar revisões. A [comparação local](../../apps/android/build/etapa52/conferencia.html) usa Gênesis 1 de 1950 no Chrome e no Robolectric em 390 × 844, 800 × 1.024 e 1.280 × 800. Inclui tema escuro no tablet e fonte ampliada na janela larga. O ensaio local com os 292 pacotes gerados pelo empacotador do PWA confirmou assinaturas e equivalência dos índices.

Na revisão do painel, o tablet virtual de 600 × 1.024 abriu Gênesis 6 de 1950. Em modo avião, a verificação informou falta de conexão. Com o Wi-Fi restaurado, o site respondia, mas o catálogo público devolvia HTTP 404 antes da publicação. O app informou que o catálogo estava indisponível. Fechar e reabrir o painel retirou o aviso anterior sem perder a passagem. Falta conferir o download após a publicação, o ciclo completo em aparelho físico, TalkBack e a janela dividida.

## O que entra no APK 0.3.0

O [build Android](../../apps/android/app/build.gradle.kts) registra `PrepareReaderAssets` por variante na API de fontes geradas do Android Gradle Plugin. A tarefa percorre [edicoes/index.json](../../edicoes/index.json), os 292 índices de livros e os 5.336 capítulos. Verifica caminhos, duplicatas, existência dos arquivos, número do capítulo e presença de versículos. Sincroniza os 5.629 JSONs referenciados em `assets/edicoes/`, preservando os bytes e removendo do diretório gerado os caminhos que saírem do catálogo. A licença da Literata fica em `assets/licenses/`.

O índice derivado `assets/navegacao.json` reúne identificadores, nomes, idiomas, agrupamentos e números de capítulos na ordem das edições. O app abre esse índice e os capítulos necessários com `AssetManager`. O estado mantém o capítulo aberto e até dois vizinhos. As introduções permanecem nos índices completos. Consulte as [medições e verificações da etapa 2.1](navegacao.md).

Na [etapa 2.2](indices.md), o build também extrai de `src/data/catalog.js` os nomes curtos em português usados pelo site. A ordem, os títulos de leitura, os grupos e o conteúdo vêm de `edicoes/`. O catálogo de navegação indica se existe introdução. Ao abrir o índice de um livro, o app lê o respectivo `index.json` e `assets/sumarios/<edição>/<livro>.json` em uma corrotina de E/S. As 292 tabelas geradas têm 667.243 bytes antes da compressão e 276.609 bytes comprimidos no APK desta revisão. Cada uma inclui somente capítulos com cabeçalho, suas seções e as notas necessárias às chamadas. A lista de capítulos do livro determina a ordem inclusive nas lacunas. Não é preciso abrir os 150 capítulos dos Salmos para montar o índice.

Na [etapa 5.1](fontes.md), o APK inclui os dois diagramas de Lucas 3 e preserva suas descrições. Os fac-símiles ficam no cache privado após a primeira consulta. O catálogo registra os atalhos de introdução disponíveis.

Na [etapa 3](passagens.md), os dados de cada correção vêm do próprio capítulo ou da nota já incluída no índice de sumários. A descrição e a explicação estão disponíveis sem rede. A permissão `INTERNET` atende à consulta explícita da fotografia em HTTPS. O aplicativo mantém em memória apenas a imagem do detalhe enquanto estiver aberto. Desde a etapa 5.1, a página indicada no PDF abre sobre a nota. Os links externos e a imagem integral abrem no navegador. O aplicativo usa a permissão normal `ACCESS_NETWORK_STATE` para identificar falta de rede.

## Primeira instalação

1. Partir de um commit identificado. Percorrer o [catálogo](../../edicoes/index.json), índices e capítulos em ordem. Recusar arquivo ausente, JSON inválido, capítulo vazio ou número incompatível com o índice. Conferir a equivalência dos objetos antes e depois de empacotar. O repositório mantém uma só cópia editorial.
2. Gerar os [assets do aplicativo](https://developer.android.com/reference/android/content/res/AssetManager) no build do Gradle. Incluir textos, índices de navegação, metadados das edições, mapas de capítulos e um manifesto de revisões. Um índice de sumários por livro deve conter também as chamadas necessárias para abrir suas notas. Isso evita reler 150 capítulos ao entrar no índice de Salmos.
3. Abrir apenas os arquivos da tela atual e pré-carregar vizinhos com limite de memória. Ler e interpretar o JSON fora da thread da interface. Disponibilizar conteúdo local sem esperar rede, preparar banco de dados na primeira execução ou duplicar a coleção no armazenamento do usuário.
4. Embutir a Literata e os ícones. Como exceção pequena entre as mídias, incluir os dois diagramas da [nota 5 de Lucas 3,23 de 1950](../../edicoes/figueiredo/lucas/3.json), que juntos ocupam 52.720 bytes. PDFs, demais fotos e sites externos ficam sob demanda. Preservar sempre o texto, a descrição e o vínculo editorial quando a foto exigir internet.

## Atualizações escolhidas pelo leitor

**A unidade de atualização é um livro de uma edição.** Se um capítulo de Gênesis de 1950 mudar, basta baixar o manifesto e o pacote desse livro. Os outros 291 livros das quatro edições permanecem locais. Uma mudança só na interface dispensa a transferência de pacotes de texto.

| Situação | Comportamento esperado |
| --- | --- |
| Sem rede ou sem verificação | Mostrar a revisão local e a data da última consulta, se houver. Não afirmar que está em dia sem ter consultado o servidor. |
| Há novas revisões | Em **Textos e atualizações**, listar livros por edição e bytes necessários. Aguardar o toque em **Atualizar textos**. |
| Transferência | Trabalho único com [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/manage-work). Exibir progresso, permitir pausar e retomar pelos pacotes já validados. Fechar o painel mantém a tarefa. |
| Falha de rede, integridade, espaço ou processo encerrado | Continuar lendo a versão válida. Explicar a pendência e permitir nova tentativa. Testar interrupção durante a gravação e antes da ativação. |
| Conclusão | Ativar uma revisão consistente de textos, notas e índices. Manter a passagem aberta estável. Oferecer recarregar conservando a posição ou aplicar ao navegar. |
| Nova versão do APK | Usar sua base como referência e reter somente as atualizações compatíveis que ainda sejam mais novas. Limpar cópias redundantes após a validação. |
| Remover atualizações | Confirmar a volta à revisão incluída no app. Preservar os textos da instalação, o tema e a última passagem válida. |

### Como preparar o servidor e o armazenamento

- O [build do PWA](../../scripts/pwa.mjs) já publica pacotes gzip em `/pacotes/`. A rota `/pwa-pacotes.json` é uma resposta virtual do [service worker](../../public/service-worker.js). Gerar no Pages um **manifesto estático** acessível por HTTPS ao cliente nativo, a partir dos mesmos dados. Publicar os pacotes antes de apontar para eles.
- Separar a versão do app da versão do conteúdo. O manifesto deve trazer uma revisão ordenável da publicação, versão de esquema e compatibilidade mínima. Para cada pacote, informar identificador, URL, tamanhos, revisão e hashes. Hash informa igualdade, não informa qual revisão é mais nova. Calcular revisões dos mesmos bytes no mesmo build para não confundir diferenças de fim de linha com alterações editoriais.
- Guardar as atualizações no armazenamento privado do app. O leitor consulta primeiro a revisão ativa e compatível, depois os arquivos do APK. A lista de unidades da revisão ativa define o que existe, inclusive se houver remoções.
- Conferir procedência do manifesto, limites de descompressão, caminhos previstos, hashes, esquema, chamadas e índices em área temporária. Interpretar somente a marcação editorial suportada. Trocar de forma atômica a referência ao conjunto validado. Se o catálogo mudar, ativá-lo junto com seus livros dependentes. Esquema incompatível exige atualização do app e mantém a base válida até lá.
- Teste de aceite com duas revisões controladas. Alterar um único livro em uma cópia de teste, registrar quais pacotes foram requisitados e comparar a leitura, a nota e o índice offline após a troca. Repetir com pacote incompleto, com o mesmo manifesto e com novo APK. Usar [os testes do PWA](../../tests/pwa.test.js) como referência.

## Medições da base `f92d6fef`

O [catálogo](../../edicoes/index.json) aponta para 73 livros e 1.334 capítulos em cada uma das quatro edições. Os **5.336 capítulos** estão presentes e têm texto. Com 292 índices e um catálogo, são **5.629 JSONs**, totalizando 36,10 MB no Git. Essa é uma verificação de estrutura e leitura pelo código. A revisão editorial continua independente.

O [build web](../../astro.config.mjs) copia `edicoes/` inteiro e gera também páginas estáticas e pacotes do PWA. O `dist/` local preexistente, anterior ao commit analisado, ocupa 1,21 GB, incluindo 260,87 MB de HTML de capítulos. Só no Git há 826,86 MB de PDFs e 68,38 MB de PNGs. O Gradle deve incluir apenas os arquivos previstos para o Android.

### Experimento de empacotamento

Medi os mesmos conteúdos em ZIP com DEFLATE nível 6, usando os bytes do Git e caminhos sob `assets/public/`. MB e kB são decimais. A última coluna mostra o volume de JSON descomprimido que seria lido ao comparar o Salmo 118 nas quatro edições, com catálogo e índices já disponíveis quando separados.

| Formato | Arquivos | ZIP só dos textos | Dados lidos para o Salmo 118 |
| --- | ---: | ---: | ---: |
| JSON original por arquivo | 5.629 | 14,45 MB | 135 kB |
| JSON minificado por arquivo | 5.629 | 14,16 MB | 114 kB |
| JSON minificado em blocos de até 16 capítulos | 781 | 10,76 MB | 229 kB |
| JSON minificado por livro, incluindo índice | 293 | 10,38 MB | 2.289 kB |

O ZIP simula a contribuição dos dados. Somam-se ao APK o código nativo, as bibliotecas, fontes, índices de navegação, ícones e metadados. O Gradle e o Google Play podem comprimir os arquivos de outra forma. Os pacotes gzip do [PWA](../../scripts/pwa.mjs) somam cerca de 10,6 MB e têm outro formato, voltado para download por livro.

**Começar pelos JSONs originais** permite manter os caminhos existentes e testar o leitor local com a menor mudança. Em seguida, comparar com blocos de 16. No ensaio, os blocos economizaram 3,70 MB frente aos originais e custaram apenas 0,38 MB a mais que agrupar por livro inteiro. O maior bloco ficou em 265 kB. Preferir os blocos se a economia se confirmar no pacote entregue sem prejudicar os tempos de leitura e o uso de memória. Caso contrário, ficar com os arquivos individuais.

Gerar blocos apenas durante o build, na ordem de `capitulos` de cada índice. Localizar o bloco pela posição nessa lista, evitando pressupor que os números sejam consecutivos. Comparar cada objeto recuperado ao JSON de origem. Preservar os arquivos editoriais.

## Como reproduzir o ensaio de tamanho

O teste lê o commit pelo Git para evitar variações de quebra de linha entre Windows e Linux. O checkout local com CRLF explica o valor de 36,7 MB no [guia offline](../leitura-offline.md).

<details>
<summary>Ensaio de compressão em Python 3.9 ou superior, sem dependências externas</summary>

Executar na raiz do repositório com o commit disponível. A saída informa formato, quantidade de arquivos, bytes do ZIP e bytes de JSON para a amostra. O ensaio trabalha em memória. Os resultados podem variar ligeiramente com a versão do compressor.

```python
import io, json, subprocess, tarfile, zipfile

rev = "f92d6fef"
archive = subprocess.check_output([
    "git", "archive", "--format=tar", rev, "--", ":(glob)edicoes/**/*.json"
])
with tarfile.open(fileobj=io.BytesIO(archive)) as tar:
    raw = {f.name: tar.extractfile(f).read() for f in tar if f.isfile()}
data = {p: json.loads(b) for p, b in raw.items()}

def compact(obj):
    return json.dumps(obj, ensure_ascii=False, separators=(",", ":")).encode()

def measure(label, files, sample):
    output = io.BytesIO()
    with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as z:
        for path, body in files.items():
            z.writestr("assets/public/" + path, body)
    print(label, len(files), output.tell(), sum(len(files[p]) for p in sample))

sample = [p for p in data if p.endswith("/salmos/118.json")]
measure("original", raw, sample)
measure("compacto", {p: compact(obj) for p, obj in data.items()}, sample)

catalog = "edicoes/index.json"
blocks = {catalog: compact(data[catalog])}
books = blocks.copy()
sample_blocks, sample_books = [], []
for edition in data[catalog]:
    for index in edition["livros"]:
        book = data[index]
        folder = index.removesuffix("index.json")
        blocks[index] = compact(book)
        keys = [str(n) for n in book["capitulos"]]
        chapters = {n: data[folder + n + ".json"] for n in keys}
        path = folder[:-1] + ".json"
        books[path] = compact({"index": book, "chapters": chapters})
        if book["id"] == "salmos":
            sample_books.append(path)
        for i in range(0, len(keys), 16):
            path = f"{folder}bloco-{i // 16}.json"
            group = keys[i:i + 16]
            blocks[path] = compact({n: chapters[n] for n in group})
            if book["id"] == "salmos" and "118" in group:
                sample_blocks.append(path)

measure("blocos", blocks, sample_blocks)
measure("livros", books, sample_books)
```

</details>
