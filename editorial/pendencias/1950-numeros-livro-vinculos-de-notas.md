# Conferir os vínculos de notas em 22 capítulos de Números

- Estado: backlog
- Prioridade: normal
- Bloqueia: ocr
- Edição: 1950
- Livro: numeros
- Capítulos: 1-2, 4-7, 10-12, 14-15, 21-26, 28, 31-33, 35

O comando `python scripts/conferir_ocr.py 1950 numeros` reproduziu 35 divergências estruturais nos [JSONs de Números](../../edicoes/figueiredo/numeros/). Em 18 ocorrências, há chamada para uma chave de nota ausente. Outras 17 chaves têm texto de nota e nenhuma chamada correspondente. Os números em **Capítulos** identificam os arquivos afetados. O comando lista as chaves de cada arquivo.

A verificação constatou a inconsistência no JSON. A posição da chamada e a leitura da nota ainda exigem cotejo com a página da própria edição. Ao tratar um capítulo, conferir primeiro o recorte de 1950 e registrar página, versículo e resultado. Quando os vínculos e o texto estiverem confirmados, remover aquele capítulo de **Capítulos** e anotar o resultado na seção de resolução. No último capítulo, manter seu número e encerrar o cartão com a evidência. Se restar dúvida de leitura, abrir o cartão específico de revisão humana antes de liberar o capítulo desta triagem.
