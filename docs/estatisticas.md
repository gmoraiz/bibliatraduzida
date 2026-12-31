# Estatísticas de uso do leitor

Os dois fluxos pertencem à propriedade **bibliatraduzida** (572069795). A [configuração de dimensões](https://analytics.google.com/analytics/web/#/a422245337p572069795/admin/customdefinitions/hub) é comum ao [site](../src/scripts/estatisticas.js) e ao [Android](../apps/android/app/src/main/java/com/bibliatraduzida/Estatisticas.kt).

| Fluxo | Identificação | Ativação |
| --- | --- | --- |
| Web e PWA | 16659535672 · G-LRWY5EXZW4 | Build de produção do Astro em `https://bibliatraduzida.com`. Inicia automaticamente sem diálogo. Desativar em Privacidade. |
| Android | 16659593355 · com.bibliatraduzida | Somente release com `-PestatisticasProducao=true` e o JSON local. Seguir o [roteiro de distribuição](../apps/android/play/README.md#pacote-para-envio). A partir da 1.0.3, desativar pelo menu. |

A coleta usa exclusivamente GA4, com armazenamento de análise e publicidade negados. O Google pode usar os sinais sem identificador para modelagem, sem necessariamente mostrar cada evento nos relatórios. O dia UTC da última visita fica no aparelho. Em **Eventos**, filtre `visita_diaria` e use a dimensão **Etapa do fluxo**. As categorias são `primeira` (sem registro), `ontem`, `semana` (2 a 7 dias), `mes` (8 a 30) e `mais_de_mes`. Reinstalar, limpar os dados ou trocar de aparelho pode reiniciar a contagem.

## Ler os dados

Abra a [exploração privada de descoberta e uso dos recursos](https://analytics.google.com/analytics/web/#/analysis/a422245337p572069795/edit/ggRrgE66SxSCfn1qceZXsA) com a conta que a criou. Cada linha mostra um recurso, evento, etapa e origem. As colunas comparam as plataformas. A tabela filtra os eventos desejados e mostra até 250 linhas. Para estudar uma única ferramenta, filtre **Recurso** pelo nome dela.

Em **Relatórios → Páginas e telas**, use o título da página e o nome da tela para ver a distribuição das visitas. O GA recebe `page_view` na web e `screen_view` no app. O evento comum `tela_aberta` permite analisar os dois fluxos com os mesmos filtros. Contabilize uma dessas formas por vez.

Em **Analisar**, use as dimensões de evento **Recurso** (`recurso`), **Etapa do fluxo** (`etapa`) e **Origem da ação** (`origem`). Separe por **Plataforma** e **Categoria do dispositivo**. Use total de usuários para estimar alcance e contagem de eventos para ver repetições. Um leitor que usa o navegador e o app pode contar nas duas plataformas.

| Evento | O que representa | Exemplos |
| --- | --- | --- |
| `tela_aberta` | Destino exibido | `inicio`, `indice_edicao`, `indice_livro`, `leitura`, `comparacao`, `liturgia`, `creditos`, `privacidade` |
| `recurso_visivel` | Pelo menos metade de um controle monitorado na área visível | Comparar pela barra, menu ou atalho. Uma oportunidade de uso não comprova que a pessoa reparou no controle. |
| `painel_aberto` | Abertura de um painel | Menu, livros, capítulos, nota, correção, fontes, seletor de comparação ou calendário |
| `navegacao` | Ação de ir a um destino | Avançar por gesto ou rodapé, trocar edição, retomar a leitura, abrir um capítulo da liturgia |
| `acao_recurso` | Interação com uma ferramenta | Adicionar edições, alternar tema, escolher celebração, iniciar compartilhamento, pausar download |
| `resultado_fluxo` | Resultado observado | Comparação pronta, cópia, download concluído ou pausa |
| `erro_fluxo` | Falha com motivo categorizado | Rede indisponível, comparação incompleta, falha de leitura ou falta de espaço |

### Perguntas úteis

1. **Encontram a comparação?** Em um funil com passos indiretos, filtre o recurso `comparacao`. Compare usuários com `recurso_visivel`, depois `painel_aberto` e depois `tela_aberta`. Separe quem abre um link já em comparação. Compare menu e atalhos no primeiro passo. Uma queda antes do painel sugere investigar o acesso. Depois do painel, olhe os erros e a clareza do seletor.
2. **Conseguem chegar ao texto?** Compare `painel_aberto` de `livros` ou `capitulos`, `navegacao` para `leitura` e `tela_aberta` de `leitura` ou `comparacao`. Admita atalhos, livros com capítulo único e entradas diretas. Para investigar o sentido da navegação, cruze `proximo` ou `anterior` com `gesto` e `rodape`.
3. **A liturgia leva à Bíblia?** Comece em `tela_aberta` de `liturgia`, procure a navegação para leitura e confira a chegada à tela. Escolher outra data, missa ou celebração também é um uso válido, mesmo sem abrir o capítulo.
4. **Que operações falham?** Filtre `erro_fluxo` e agrupe por recurso, etapa, origem e versão. Compare com ações e resultados da mesma operação. Um cancelamento não é uma falha. Abrir o seletor de compartilhamento não confirma entrega, e um painel de PDF no desktop pode abrir sem o navegador confirmar a renderização.

### Limites

A coleta inicia automaticamente, respeitando recusas anteriores. O modo sem armazenamento do Analytics limita a atribuição, a contagem de usuários e a modelagem de jornadas. Priorize contagens de eventos e a origem das transições. Bloqueadores e uso sem rede podem reduzir a amostra. Não há fila própria de navegação offline no site. O SDK Android pode transmitir depois de recuperar a conexão. A web deduplica exposições por recurso e posição na página. O app considera a visita ou abertura do menu. Não divida cliques repetidos por exposições únicas. Ausência de eventos pode indicar falta de amostra, indisponibilidade do recurso ou uma ação sem instrumento. Reproduza a dificuldade antes de mudar a interface.

O [inventário](android/recursos.md) documenta diferenças, como a arcada e os créditos na web e os lembretes de liturgia no app. Na web, a leitura usa a rota analítica genérica `/leitura/`, inclusive quando o endereço público identifica a passagem. Os eventos personalizados omitem a referência bíblica. Os registros técnicos de hospedagem são separados.

## Liturgia e grupos de livros

Na web e no Android 1.0.4, filtre o evento `liturgia_secao` por **Recurso**, **Etapa do fluxo** e **Origem da ação**. Remova filtros antigos que só aceitam sete eventos. Para contar toques, use `selecionar` e separe `abas` de `lista`. O evento geral de escolha da leitura continua disponível, portanto não some os dois. Os recursos são `primeira_leitura`, `segunda_leitura`, `salmo`, `cantico`, `evangelho`, `epistola` e `outra_leitura`.

As etapas `exibida`, `metade_visivel` e `fim_visivel` medem linhas na tela após a rolagem parar. Um bloco curto pode exibir tudo de uma vez. Os gestos `rolar_baixo` e `rolar_cima` são contados uma vez por direção e seção exibida. Saltos animados pelas abas não são gestos. Há ainda `abrir_capitulo` e `abrir_nota`. Para medir a abertura da Liturgia use `tela_aberta` com recurso `liturgia`. O sucesso de carregamento aparece em `resultado_fluxo` com recurso `liturgia`.

Apenas no Android, `grupo_leitura` registra em **Recurso** o grupo da passagem aberta no leitor, sem título ou número. Atos integra `evangelhos_atos` e Apocalipse integra `epistolas_catolicas_apocalipse`. Alternar comparação no mesmo trecho não conta novamente. Abrir outro capítulo do mesmo grupo conta outra exibição. A liturgia não envia grupos por conta própria.

## Verificar uma publicação

- Mantenha a medição otimizada desligada no fluxo web. Não há eventos de lead, publicidade, ID de usuário ou vínculo de contas. O [aviso de privacidade](../src/pages/privacidade.astro) descreve os identificadores técnicos e como revogar a escolha.
- Rode `node --test tests/*.test.js` com Node 24, `npm run build` e `npm run verificar:site`. Os [testes do coletor](../tests/estatisticas.test.js) usam uma janela em memória, inclusive para simular o endereço de produção. O preview local não carrega a tag. No Android, rode os [testes sem Firebase](../apps/android/README.md).
- Após publicar as duas versões, confira separadamente os primeiros acessos reais em **Tempo real**. Em **Eventos**, filtre o fluxo e confira os nomes na tabela. Em **Páginas e telas**, procure os nomes genéricos. Se surgirem URLs com parâmetros, títulos de capítulos ou textos livres, suspenda a coleta e confira a configuração antes de retomar.
