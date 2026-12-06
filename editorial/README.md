# Quadro editorial

Cada arquivo em [pendencias/](pendencias/) é um cartão do projeto. Os cartões registram dúvidas para leitura humana, defeitos de recorte e trabalhos planejados. O histórico acompanha o Git. Na pasta deste projeto, peça ao Codex pelo celular ou pelo PC `Mostrar o quadro`, `O que aguarda revisão humana?` ou `Pegar a próxima tarefa de Samuel`.

Para localizar uma tarefa por livro e edição, consulte o [levantamento de recortes e OCR dos 73 livros](levantamento-recortes-ocr.md). As tabelas indicam os capítulos sem PDF e os PDFs que aguardam transcrição, com acesso direto aos cartões.

## Consultar e trabalhar

Execute na raiz com Python 3.9 ou superior. O quadro é montado diretamente dos arquivos Markdown.

```sh
python scripts/quadro_editorial.py
python scripts/quadro_editorial.py --estado revisao-humana
python scripts/quadro_editorial.py --proximas
```

O quadro agrupa os cartões por estado. Dentro de cada estado, ordena por prioridade e, em seguida, por prazo. A lista de próximas tarefas traz os itens do backlog cujas dependências foram concluídas. Ao assumir uma tarefa disponível, releia o cartão, confira os pré-requisitos editoriais e altere seu estado para `em-andamento`. Para encerrar, registre o resultado e os arquivos ou páginas conferidos. Um livro inteiro só está concluído quando todos os capítulos do escopo atenderem aos critérios de aceite. [Regras de recorte, transcrição e revisão](../AGENTS.md)

## Registrar uma pendência

Antes de abrir um cartão, procure pela edição, livro, capítulo e localização do achado nos cartões existentes, inclusive nos concluídos. Use um arquivo por problema que possa ser resolvido de forma independente. Ao encontrar o mesmo problema novamente, atualize a evidência no arquivo existente. Preserve seu nome ao mudar o estado ou o título. Dois chats em livros diferentes podem atualizar cartões diferentes.

Use um ID estável, como `1950-genesis-1-nota-fn1-1`, e a extensão `.md`. Comece por um título de nível 1 e uma lista contínua de metadados. Deixe uma linha em branco entre os metadados e a descrição. O [cartão de Gênesis 1:1](pendencias/1950-genesis-1-nota-fn1-1.md) serve de modelo para uma dúvida humana.

| Campo | Uso |
| --- | --- |
| Estado | `backlog`, `em-andamento`, `revisao-humana` ou `concluido`. |
| Prioridade | `alta`, `normal` ou `baixa`. Para uma nova demanda sem prioridade combinada, use `normal`. |
| Prazo | Opcional. Use `AAAA-MM-DD` quando houver data combinada. |
| Depende de | Opcional. IDs de cartões separados por vírgula. Indica a sequência de trabalho. |
| Bloqueia | Para um defeito que impede aprovar o capítulo, use `recorte` ou `ocr`. Um problema no recorte compromete também seu OCR. Melhorias e tarefas de planejamento podem omitir este campo. |
| Edição, Livro, Capítulos | Obrigatórios em cartões com `Bloqueia`. Use `1950` ou `original`, o identificador do livro e um capítulo, lista (`1, 3-5`) ou `livro` para o livro inteiro. |

Em uma leitura incerta, registre o versículo ou a nota, o volume e a página física, a dificuldade e a pergunta que a pessoa precisa responder. Identifique as hipóteses como hipóteses. Use `revisao-humana` e `Bloqueia: ocr`. Para uma fronteira duvidosa do PDF, informe os capítulos afetados e use `Bloqueia: recorte`. Mostre ao usuário os IDs que aguardam sua decisão. Quando a pessoa responder, registre a decisão e a evidência na seção `## Resolução` do cartão. Para encerrar um impedimento de recorte, registre nessa seção as páginas conferidas no volume. Se houver correção a aplicar, mantenha o cartão aberto até corrigir e conferir o resultado.

O agente consulta os impedimentos abertos do capítulo ao validar as conferências. Para um novo achado em capítulo já conferido, abra ou reabra o cartão antes de relatar a revisão. Para a edição original, confira também o aceite da etapa exigida em 1950.

## Se quiser um serviço com Kanban

O quadro local já funciona com o Git e os chats do projeto, sem assinatura adicional. Se quiser arrastar cartões no navegador e ver datas numa linha do tempo, **GitHub Issues + Projects** é a escolha mais simples para este repositório. O GitHub Free inclui ambos. Projects exibe as issues como tabela, Kanban ou cronograma. Com a CLI autenticada e as permissões correspondentes, um agente pode consultar as issues e atualizar o projeto. [Plano gratuito](https://github.com/pricing) · [Visualizações do Projects](https://docs.github.com/en/issues/planning-and-tracking-with-projects/learning-about-projects/about-projects) · [CLI de Projects](https://cli.github.com/manual/gh_project)

O **Linear** também oferece quadros e acesso por agentes via MCP autenticado. O plano gratuito lista duas equipes e 250 issues, um limite relevante para um acervo com pendências por capítulo. [Planos do Linear](https://linear.app/pricing) · [Integração MCP](https://linear.app/docs/mcp)

O quadro deste projeto é local. Uma futura integração pode espelhar os cartões por ID e guardar o vínculo entre o Markdown e a issue. Manter o estado editorial em um só lugar evita que a leitura seja marcada como resolvida em um sistema enquanto continua pendente no outro.
