# Conferir os vínculos de notas em 22 capítulos de Números

- Estado: concluido
- Prioridade: normal
- Bloqueia: ocr
- Edição: 1950
- Livro: numeros
- Capítulos: 1-2, 4-7, 10-12, 14-15, 21-26, 28, 31-33, 35

O comando `python scripts/conferir_ocr.py 1950 numeros` reproduziu 35 divergências estruturais nos [JSONs de Números](../../edicoes/figueiredo/numeros/). Em 18 ocorrências, havia chamada para uma chave de nota ausente. Outras 17 chaves tinham texto de nota e nenhuma chamada correspondente.

## Resolução

As 35 divergências atingiam os capítulos 1–2, 4–7, 10–12, 14–15, 21–26, 28, 31–33 e 35. Os vínculos foram cotejados com o volume II de 1950. A tabela identifica a passagem à qual se restituiu cada rodapé, inclusive quando o fim do versículo estava misturado ao texto de outra nota.

| Passagem | Páginas físicas | Leitura no exemplar |
| --- | --- | --- |
| 1:51 e 2:1 | 13 | (5) «SE ALGUM ESTRANHO» encerra a nota de 1:51. (1) «O SENHOR FALOU» pertence a 2:1. |
| 4:34 | 25 | A chamada e o rodapé «FIZERAM A RESENHA» trazem (5). |
| 5:5 e 5:22 | 27 e 29 | As chamadas (2) e (5) correspondem a «TORNOU O SENHOR A FALAR» e «AMÉM, AMÉM». O v. 23 termina em «maldições,». |
| 6:21, 6:26 e 7:2 | 33–34 | Os rodapés (3) e (4) são de Números 6. A nota (4) continua na p. 34, acima de (1) «OFERECERAM», de 7:2. |
| 10:9 | 48 | (5) «SE SAIRDES» precede (6) «OS DIAS DE FESTA E AS CALENDAS». |
| 11:8, 11:25 e 11:34 | 51–55 | (4) «NUM GRAL» e (6) «PROFETIZARAM» acompanham o fim dos versículos na página seguinte. (9) «SEPULCROS DE CONCUPISCÊNCIA» pertence ao v. 34, na página partilhada com o capítulo 12. |
| 14:45 | 65 | (8) «HORMA» precede a primeira nota do capítulo 15. |
| 21:10, 21:13, 21:14 e 21:18 | 86–88 | (5) «OBOT», (7) «ARNON», (8) «NO LIVRO DAS GUERRAS DO SENHOR» e (10) «MATANA». |
| 22:41 e 23:7 | 96–98 | (8) «BAAL» encerra o capítulo 22. O v. 7 do capítulo 23 prossegue na p. 98, onde aparecem (2) e o rodapé «EM PARÁBOLA». |
| 24:15 e 24:24 | 102–104 | (4) «PROSSEGUINDO POIS» acompanha o fim do v. 15. (6) «DA ITÁLIA» está na página partilhada com o capítulo 25. |
| 26:57 e 28:5 | 110–111 e 114–115 | Os dois versículos atravessam páginas e recebem (2) no fim. |
| 31:7, 31:17 e 31:52 | 123–125 e 128 | (4) «TODOS OS MACHOS», (8) «MATAI POIS TODOS OS MACHOS» e (12) «DEZESSEIS MIL E SETECENTOS E CINQÜENTA SICLOS». A última nota fica sob o início do capítulo 32. |
| 33:49 e 35:5 | 136–137 e 139 | (4) «ABELSATIM» continua na p. 137, além do recorte do capítulo 33. A chamada (2) de 35:5 abre «DOIS MIL CÔVADOS». |

O cotejo também recuperou uma nota ausente tanto do texto quanto da lista de rodapés em 3:43, (3), pp. 20–21. A verificação estrutural passou nos 36 JSONs. O alcance da revisão integral do OCR de cada capítulo consta nas [fichas de 1950](../conferencias/1950/numeros/).

A revisão integral abrangeu a introdução nas pp. 5–7 e os 36 capítulos nas pp. 9–143 do volume II. Vinte e seis recortes foram ampliados para incluir o fim do último versículo. Cada capítulo tem ficha de recorte e OCR. Os 1.288 versículos e 176 rodapés foram conferidos. Entre os trechos restaurados estão 18:5, 18:23, 19:18, 20:19, 25:13 e 27:20. [Fac-símile da introdução](../../edicoes/figueiredo/numeros/introducao.pdf) · [Volume II](../../material/biblia-figueiredo-1950/volume-02.pdf)
