# Capturas do Bíblia Traduzida para o Google Play

Cada conjunto tem sete capturas. Siga a ordem dos nomes dos arquivos. O tablet de 10 polegadas abre com a comparação para mostrar as quatro colunas que cabem na tela em paisagem.

| Conjunto | Janela no Android | PNG em pixels |
| --- | --- | --- |
| [Celular](images/phoneScreenshots/) | 405 × 720 dp, 480 dpi | 1.215 × 2.160 |
| [Tablet de 7 polegadas](images/sevenInchScreenshots/) | 612 × 1.088 dp, 320 dpi | 1.224 × 2.176 |
| [Tablet de 10 polegadas](images/tenInchScreenshots/) | 1.440 × 810 dp, 240 dpi | 2.160 × 1.215 |

## Textos alternativos

| Arquivo | Dispositivo | Texto alternativo |
| --- | --- | --- |
| `01-leitura.png` | Celular e 7″ | Início de Gênesis 1 na edição de 1950 do Padre Figueiredo, com sumário e chamadas de notas. |
| `01-comparacao.png` | 10″ | Gênesis 1 em quatro colunas, com duas edições em português, a Vulgata em latim e a Douay-Rheims em inglês. |
| `02-liturgia.png` | Todos | Liturgia da Sagrada Família com a primeira leitura aberta e abas para o salmo, a segunda leitura e o Evangelho. |
| `03-comparacao.png` | Celular e 7″ | O primeiro versículo de Gênesis nas quatro edições, uma abaixo da outra, em português, latim e inglês. |
| `03-leitura.png` | 10″ | Primeira Carta aos Coríntios, capítulo 13, com o sumário e os versículos sobre a caridade em uma coluna central. |
| `04-tema-escuro.png` | Todos | Salmo 22 no tema escuro, com texto claro e os números dos versículos e das notas em destaque. |
| `05-compartilhar.png` | Celular | Prévia de 1 Coríntios 13,1 para compartilhar como imagem, com opções de texto e link. |
| `05-compartilhar.png` | 7″ e 10″ | Prévia de João 3,16 para compartilhar como imagem, com opções de texto e link. |
| `06-livros.png` | Celular e 10″ | Índice do Padre Figueiredo com os livros do Antigo Testamento e a opção de consultar o Novo Testamento. |
| `06-capitulos.png` | 7″ | Grade com os 50 capítulos de Gênesis e atalhos para ler o livro nas demais edições. |
| `07-nota.png` | Todos | Nota sobre a expressão “No princípio” aberta sobre o texto de Gênesis 1 no tema escuro. |

## Origem e conferência

As capturas mostram a atividade principal do app em português do Brasil, versão 1.0.0, código 10. Os testes locais executaram a interface do Compose com Robolectric e gráficos nativos da API 35, seguindo a técnica de [ReaderRenderTest](../../app/src/test/java/com/bibliatraduzida/ReaderRenderTest.kt). O aviso da liturgia foi dispensado antes da leitura. A tela de liturgia usa 27 de dezembro de 2026 como exemplo de consulta pelo calendário.

As capturas preservam as dimensões originais, sem moldura nem texto promocional. Os 21 arquivos foram conferidos visualmente e validados em PNG RGB de 24 bits, sem transparência, nas proporções 9:16 ou 16:9 das [diretrizes do Google Play](https://support.google.com/googleplay/android-developer/answer/9866151?hl=pt-BR).
