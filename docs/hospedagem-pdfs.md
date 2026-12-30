# Publicar os fac-símiles na Cloudflare

O leitor web e o Android usam [Gênesis 1](https://bibliatraduzida.com/pdfs/figueiredo/genesis/1.pdf#page=1) e os demais fac-símiles em `/pdfs/`. O Worker atende somente `https://bibliatraduzida.com/pdfs/*`. O GitHub Pages serve as páginas, as fotos, os textos e os pacotes offline. Os arquivos do repositório continuam em `edicoes/`. Os leitores convertem as referências editoriais na abertura e mantêm a página indicada por `#page`.

## O que cabe no plano gratuito

No acervo de 28/12/2026 há **2.809 PDFs** de 826,9 MB no total e um inventário JSON. O maior arquivo tem 23,1 MiB. O [Workers Free aceita 20.000 arquivos por versão e 25 MiB por arquivo](https://developers.cloudflare.com/workers/platform/limits/). O armazenamento em Static Assets está incluído. Esta configuração dispensa um bucket e um segundo domínio.

**Acompanhe o uso diário do Worker.** O plano gratuito tem 100.000 chamadas por dia por conta e 10 ms de CPU por chamada. Para abrir trechos de documentos, o Worker implementa HTTP 206. [A Cloudflare contabiliza as chamadas com `run_worker_first`](https://developers.cloudflare.com/workers/static-assets/billing-and-limitations/), inclusive pedidos parciais, robôs e consultas ao inventário. Os JSONs de leitura e as fotos em `/edicoes/` ficam fora da rota. Acima da franquia essas requisições podem receber HTTP 429. Um leitor pode gerar várias chamadas. Confira uso e erros no painel de Workers, principalmente nos volumes grandes de Salmos.

## Ordem da migração

1. Publique primeiro o Worker desta branch e confira os novos endereços. Enquanto o site anterior estiver no Pages, ele ainda poderá servir os PDFs antigos.
2. Teste o app atualizado contra a nova rota antes de distribuir a versão. **A versão anterior do Android pede PDFs em `/edicoes/` e rejeita redirecionamentos.** Se ela ainda precisar funcionar, mantenha o site anterior até a atualização dos usuários ou valide uma regra interna que entregue o PDF antigo diretamente com HTTP 200, sem redirecionar.
3. Só então publique o novo site. A partir daí os endereços antigos de PDF deixam de funcionar sem uma regra adicional. Isso também afeta favoritos externos. A geração local usa os mesmos endereços novos e inclui os PDFs, portanto voltar ao modo local por si só não restaura os caminhos antigos.

## Ativar uma vez

Se o DNS já estiver ativo na Cloudflare, confira o proxy e o certificado e siga para o passo 4.

1. [Crie a conta](https://dash.cloudflare.com/sign-up) e adicione **bibliatraduzida.com** no plano Free. O registro do domínio continua no provedor atual.
2. Salve uma cópia dos registros DNS atuais. Confira a importação na Cloudflare, inclusive `@`, `www`, MX, TXT, verificações do Google e GitHub, subdomínios e registros de e-mail. Mantenha os destinos atuais do Pages e o domínio personalizado no GitHub. Deixe o e-mail em **DNS only**. Revise o DNSSEC antes da troca, seguindo o [roteiro oficial de ativação do DNS](https://developers.cloudflare.com/dns/zone-setups/full-setup/setup/).
3. No registrador do domínio, substitua os servidores de nomes pelos dois indicados na sua conta. Aguarde o domínio ficar ativo e o certificado da Cloudflare ser emitido. Com o certificado HTTPS válido do Pages, use [Full (strict)](https://developers.cloudflare.com/ssl/origin-configuration/ssl-modes/full-strict/). Ative o proxy laranja nos registros do domínio raiz `bibliatraduzida.com` que apontam para o site. É o que permite usar a [rota do Worker](https://developers.cloudflare.com/workers/configuration/routing/routes/). Confira a página inicial, os capítulos e o e-mail antes de continuar.
4. Abra o PowerShell na raiz deste projeto. Use Node.js 24. Para usar a versão já instalada pelo NVM neste computador apenas nessa janela, execute o bloco abaixo. Em outro ambiente com Node 24 ativo, pule a primeira linha.

```powershell
$env:Path = "$env:NVM_HOME\v24.24.0;$env:Path"
node --version
npm.cmd run pdfs:login
npm.cmd run pdfs:publicar
```

No login, autorize o Wrangler no navegador com a conta que contém o domínio. Se houver mais de uma conta, indique a correta em `CLOUDFLARE_ACCOUNT_ID`. Nenhuma credencial da Cloudflare precisa ir para o GitHub ou para o site.

O último comando prepara novamente os arquivos, publica o Worker e os documentos e verifica a versão entregue ao público. A rota começa a servir os fac-símiles assim que a publicação entra em vigor. **Não é necessário selecionar arquivos no painel.** O Wrangler usa [a configuração do projeto](../infra/pdfs/wrangler.jsonc) e envia somente os arquivos em `.pdfs/worker/` como conteúdo estático. Nunca envie a pasta inteira do projeto, `.pdfs/` ou `material/`.

5. Aguarde a confirmação das assinaturas, de `GET`, `HEAD` e de `Range`. Se a rota estiver propagando, repita apenas `npm.cmd run pdfs:verificar`. Esse comando compara todos os tamanhos e hashes SHA-256 do inventário com o acervo local. Confere também três downloads reais, com os cabeçalhos, os primeiros bytes e o hash do documento inteiro. Um inventário igual por si só não testa cada download.
6. Com o código atualizado na `main`, use [Actions → Deploy to GitHub Pages → Run workflow](https://github.com/gmoraiz/bibliatraduzida/actions/workflows/deploy.yml) ou aguarde o próximo envio para a `main`. A publicação detecta a Cloudflare automaticamente. No log de `verificar:site`, confira **0 PDFs locais** e o tamanho total. O espaço só é liberado no Pages após esse deploy. Os originais continuam versionados em `edicoes/`.

## Conferir e manter

- Para testar localmente, `npm.cmd run pdfs:preparar` monta e confere a pasta de envio sem rede. Inclui capítulos, introduções, apêndices, notas e volumes antigos. Arquivos estranhos ou obsoletos na pasta interrompem o processo para conferência. Não apague a fonte em `edicoes/`.
- Quando um PDF mudar, execute `npm.cmd run pdfs:publicar` com o acervo atualizado **antes** de publicar o site correspondente. Para alterações somente de HTML, texto ou fotos, basta o fluxo normal do Pages. A geração local com `npm.cmd run build` continua completa mesmo sem conexão à Cloudflare.
- Teste [Gênesis 1 de 1950](https://bibliatraduzida.com/pdfs/figueiredo/genesis/1.pdf), [Gênesis 1 original](https://bibliatraduzida.com/pdfs/figueiredo-original/genesis/1.pdf), [introdução de Isaías](https://bibliatraduzida.com/pdfs/figueiredo/isaias/introducao.pdf) e [Salmos, página 10](https://bibliatraduzida.com/pdfs/figueiredo-original/salmos/salmos-1-a-67.pdf#page=10). Confira no Android e no navegador, incluindo o avanço para a página seguinte. Confira também [o JSON do capítulo](https://bibliatraduzida.com/edicoes/figueiredo/genesis/1.json) e o acesso offline aos textos baixados.
- O [workflow](../.github/workflows/deploy.yml) aceita a variável de repositório `BIBLIA_PDFS` em **Settings → Secrets and variables → Actions → Variables**. O padrão `auto` mantém os PDFs se o inventário responder 404. Quando já estiver tudo funcionando, a opção `nuvem` exige a publicação remota até em caso de 404. Com qualquer uma dessas opções, inventário divergente, redirecionamento, falha de rede ou falha da amostra interrompem o build antes da troca do site.
- Para desfazer uma atualização de PDFs, prefira restaurar a versão anterior do Worker com o inventário correspondente. Para voltar ao Pages, defina a variável como `local`, execute o workflow, confira se o site completo foi aceito e **só então** retire a rota. Essa volta depende do [limite de tamanho do GitHub Pages](https://docs.github.com/pt/pages/getting-started-with-github-pages/github-pages-limits). Se o deploy completo falhar, mantenha a rota ativa.

