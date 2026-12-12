"""Inventaria os recortes de um livro e confere a estrutura dos JSONs de OCR."""

import argparse
import json
import re
from html import unescape
from itertools import groupby
from pathlib import Path


RAIZ = Path(__file__).resolve().parents[1]
EDICOES = {"1950": "figueiredo", "original": "figueiredo-original"}
CHAMADA = re.compile(r'<sup data-nota="([\w-]+)">(.*?)</sup>', re.DOTALL | re.ASCII)


def faixas(numeros):
    partes = []
    for _, grupo in groupby(enumerate(sorted(numeros)), lambda par: par[1] - par[0]):
        sequencia = [n for _, n in grupo]
        inicio, fim = sequencia[0], sequencia[-1]
        partes.append(str(inicio) if inicio == fim else f"{inicio}–{fim}")
    return ", ".join(partes) or "nenhum"


def texto(valor):
    return isinstance(valor, str) and bool(valor.strip())


def verificar_correcoes(nota, chave, arquivo, blocos):
    correcoes = nota.get("correcoes", [])
    if not isinstance(correcoes, list):
        yield f"correcoes precisa ser uma lista na nota {chave}"
        return
    pasta = arquivo.parent
    prefixo = f"/edicoes/{pasta.parent.name}/{pasta.name}/"
    passagens = [nota["rotulo"], nota["texto"]]
    for bloco in blocos:
        if not isinstance(bloco, dict):
            continue
        if bloco.get("sumarioNota") == chave and texto(bloco.get("sumario")):
            passagens.append(bloco["sumario"])
        if not isinstance(bloco.get("versiculos"), list):
            continue
        for verso in bloco["versiculos"]:
            if isinstance(verso, dict) and texto(verso.get("texto")):
                if verso.get("notaEditorial") == chave:
                    passagens.extend([verso["texto"], str(verso.get("margem", ""))])
                if any(ref == chave for ref, _ in CHAMADA.findall(verso["texto"])):
                    passagens.append(verso["texto"])
    for i, item in enumerate(correcoes, 1):
        onde = f"correção {i} da nota {chave}"
        if not isinstance(item, dict) or not all(texto(item.get(c)) for c in ("local", "descricao", "explicacao")):
            yield f"{onde}: informe localização, descrição da linha e explicação"
            continue
        imagem = item.get("imagem")
        if not (texto(imagem) and imagem.startswith(prefixo)
                and re.fullmatch(r"[\w-]+\.(?:png|jpe?g)", imagem[len(prefixo):])
                and (pasta / imagem[len(prefixo):]).is_file()):
            yield f"{onde}: imagem da linha ausente ou caminho inválido"
        pdf = item.get("pdf")
        if pdf is not None and not (texto(pdf) and pdf.startswith(prefixo)
                and re.fullmatch(r"[\w-]+\.pdf#page=[1-9][0-9]*", pdf[len(prefixo):])
                and (pasta / pdf[len(prefixo):].split("#")[0]).is_file()):
            yield f"{onde}: referência de página do PDF inválida"
        fonte = item.get("fonte")
        if "sugestao" in item and not (texto(item["sugestao"]) and isinstance(fonte, dict) and texto(fonte.get("titulo"))):
            yield f"{onde}: a sugestão precisa de texto e fonte identificada"
        if texto(item.get("sugestao")) and not any(f"[{item['sugestao']}]" in p for p in passagens):
            yield f"{onde}: sugestão ausente entre colchetes no trecho anotado"
        if fonte is not None and (not isinstance(fonte, dict) or not texto(fonte.get("titulo"))):
            yield f"{onde}: fonte sem referência bibliográfica"


def ler_json(arquivo):
    def montar_objeto(pares):
        dados = {}
        for chave, valor in pares:
            if chave in dados:
                raise ValueError(f"chave JSON duplicada: {chave}")
            dados[chave] = valor
        return dados

    def constante_invalida(valor):
        raise ValueError(f"constante inválida em JSON: {valor}")

    return json.loads(arquivo.read_text(encoding="utf-8"),
                      object_pairs_hook=montar_objeto, parse_constant=constante_invalida)


def verificar_nota_editorial(verso, notas, referencias):
    chave = verso["notaEditorial"]
    if not texto(chave):
        yield "referência notaEditorial inválida"
        return
    referencias.add(chave)
    nota = notas.get(chave)
    if not isinstance(nota, dict) or not isinstance(nota.get("correcoes"), list) or not nota["correcoes"]:
        yield f"notaEditorial sem correções: {chave}"
        return
    passagem = CHAMADA.sub("", str(verso.get("texto", ""))) + str(verso.get("margem", ""))
    for correcao in nota["correcoes"]:
        if isinstance(correcao, dict):
            trecho = f"[{correcao.get('sugestao') or 'trecho apagado'}]"
            _, encontrado, depois = passagem.partition(trecho)
            if not encontrado:
                yield f"notaEditorial {chave}: falta o trecho {trecho} na ordem indicada"
            else:
                passagem = depois


def verificar_versiculos(bloco, referencias, notas):
    versiculos = bloco.get("versiculos")
    if not isinstance(versiculos, list) or not versiculos:
        yield "versiculos deve ser uma lista preenchida"
        return
    anterior = -1
    for posicao, item in enumerate(versiculos, 1):
        if not isinstance(item, dict):
            yield f"item {posicao} precisa ser um objeto"
            continue
        tipo = item.get("tipo")
        if tipo in ("bio", "estrofe"):
            if not texto(item.get("titulo")):
                yield f"título ausente no item {posicao}"
        else:
            n = item.get("n")
            if type(n) is not int or n < 0 or n <= anterior:
                yield f"numeração inválida ou fora de ordem no item {posicao}"
            else:
                anterior = n
        if tipo != "estrofe" and not texto(item.get("texto")):
            yield f"texto ausente no item {posicao}"
        if "margem" in item and not texto(item["margem"]):
            yield f"anotação marginal vazia no item {posicao}"
        if "notaEditorial" in item:
            yield from verificar_nota_editorial(item, notas, referencias)

        # Há referências múltiplas em listas e em strings com vírgula no acervo.
        referencias_item = item.get("notas", [])
        if not isinstance(referencias_item, list):
            yield f"lista de notas inválida no item {posicao}"
            referencias_item = []
        if "nota" in item:
            nota = item["nota"]
            if texto(nota):
                referencias_item = referencias_item + nota.split(",")
            elif isinstance(nota, list):
                referencias_item = referencias_item + nota
            else:
                yield f"referência de nota inválida no item {posicao}"
        corpo = item.get("texto")
        if isinstance(corpo, str):
            chamadas = CHAMADA.findall(corpo)
            if 'data-nota=' in CHAMADA.sub('', corpo):
                yield f"marcação de chamada inválida no item {posicao}"
            finais = {chave.strip() for chave in referencias_item if texto(chave)}
            for chave, sinal in chamadas:
                if not texto(unescape(re.sub(r"<[^>]*>", "", sinal))):
                    yield f"chamada sem sinal visível no item {posicao}"
                if chave in finais:
                    yield f"chamada repetida no fim do item {posicao}: {chave}"
                referencias.add(chave)
        for chave in referencias_item:
            if texto(chave):
                referencias.add(chave.strip())
            else:
                yield f"referência de nota inválida no item {posicao}"
    if anterior < 1:
        yield "o capítulo precisa conter ao menos um versículo numerado"


def verificar_json(arquivo, numero):
    capitulo = ler_json(arquivo)
    if not isinstance(capitulo, dict):
        yield "o capítulo precisa ser um objeto"
        return
    if type(capitulo.get("num")) is not int or capitulo["num"] != numero:
        yield f"num precisa corresponder ao nome {arquivo.name}"
    notas = capitulo.get("notas", {})
    if not isinstance(notas, dict):
        yield "notas precisa ser um objeto"
        return
    referencias = set()
    if "tituloNota" in capitulo:
        if texto(capitulo["tituloNota"]):
            referencias.add(capitulo["tituloNota"])
        else:
            yield "referência tituloNota inválida"
    if "tituloNotaSinal" in capitulo:
        sinal = capitulo["tituloNotaSinal"]
        if "tituloNota" not in capitulo or not texto(sinal) or not texto(re.sub(r"<[^>]*>", "", sinal)):
            yield "sinal de nota de título inválido"
    blocos = [capitulo]
    if "bis" in capitulo:
        blocos.append(capitulo["bis"])
    for bloco in blocos:
        if not isinstance(bloco, dict):
            yield "seção do capítulo inválida"
            continue
        if not isinstance(bloco.get("sumario", ""), str):
            yield "sumario deve conter texto"
        if "sumarioNota" in bloco:
            if texto(bloco["sumarioNota"]):
                referencias.add(bloco["sumarioNota"])
            else:
                yield "referência sumarioNota inválida"
        yield from verificar_versiculos(bloco, referencias, notas)
    for chave, nota in notas.items():
        if not isinstance(nota, dict) or not isinstance(nota.get("rotulo"), str) or not texto(nota.get("texto")):
            yield f"formato inválido da nota {chave}"
        elif "correcoes" in nota:
            yield from verificar_correcoes(nota, chave, arquivo, blocos)
    for chave in sorted(referencias - notas.keys()):
        yield f"nota referenciada e ausente: {chave}"
    for chave in sorted(notas.keys() - referencias):
        yield f"nota sem referência: {chave}"


def numeros_em(pasta, extensao):
    return {int(f.stem) for f in pasta.glob(f"*.{extensao}")
            if re.fullmatch(r"[1-9][0-9]*", f.stem) and f.is_file()}


def main():
    cli = argparse.ArgumentParser(description=__doc__,
        epilog="Saída 0 inclui capítulos pendentes. Saída 1 indica erro nos dados lidos.")
    cli.add_argument("edicao", choices=EDICOES)
    cli.add_argument("livro", help="slug do catálogo, como 1-samuel")
    cli.add_argument("capitulos", nargs="*", type=int, help="números a conferir (padrão: livro inteiro)")
    args = cli.parse_args()
    if not re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", args.livro) or any(n < 1 for n in args.capitulos):
        cli.error("use o slug do livro e capítulos positivos")

    publicado = RAIZ / "edicoes" / EDICOES[args.edicao] / args.livro
    base = RAIZ / "material" / "extracoes" / f"biblia-figueiredo-{args.edicao}"
    indice = publicado / "index.json"
    if not indice.is_file():
        indice = RAIZ / "edicoes" / "figueiredo" / args.livro / "index.json"
    if not indice.is_file():
        cli.error(f"livro sem índice de referência: {args.livro}")
    try:
        dados = ler_json(indice)
        capitulos = dados["capitulos"]
        if not isinstance(capitulos, list) or not capitulos or not all(type(n) is int and n > 0 for n in capitulos):
            raise ValueError("capitulos deve ser uma lista de inteiros positivos")
        if capitulos != sorted(set(capitulos)):
            raise ValueError("capitulos contém duplicatas ou números fora de ordem")
    except (KeyError, TypeError, ValueError, OSError) as erro:
        cli.exit(1, f"Índice inválido em {indice}: {erro}\n")

    locais = numeros_em(base / args.livro, "pdf")
    fac_similes = numeros_em(publicado, "pdf")
    jsons = numeros_em(publicado, "json")
    previstos = set(capitulos)
    selecao = set(args.capitulos) or (previstos | locais | fac_similes | jsons)
    print(f"{args.livro} | edição {args.edicao} | {len(selecao)} capítulos consultados")
    print(f"Índice de referência: {indice.relative_to(RAIZ).as_posix()}")
    if selecao - previstos:
        print(f"Capítulos fora desse índice: {faixas(selecao - previstos)}")
    print(f"PDF local do livro: {'presente' if (base / (args.livro + '.pdf')).is_file() else 'ausente'}")
    for titulo, numeros in (("Recortes locais", locais), ("Fac-símiles publicados", fac_similes),
                            ("JSONs presentes", jsons), ("JSONs pendentes", selecao - jsons)):
        print(f"{titulo}: {faixas(selecao & numeros)}")
    invalidos = set()
    for numero in sorted(selecao & jsons):
        try:
            erros = list(verificar_json(publicado / f"{numero}.json", numero))
        except (ValueError, OSError) as erro:
            erros = [str(erro)]
        if erros:
            invalidos.add(numero)
            print(f"{numero}.json: " + " | ".join(erros))
    print(f"JSONs analisados estruturalmente: {len(selecao & jsons)}. Com erro estrutural: {faixas(invalidos)}.")
    print("Para consultar a conferência visual registrada, use scripts/conferencia.py.")
    return int(bool(invalidos))


if __name__ == "__main__":
    raise SystemExit(main())
