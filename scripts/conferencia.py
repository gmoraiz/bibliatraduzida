"""Confere se os arquivos atuais correspondem à conferência visual registrada."""

import argparse
import hashlib
import json
import re
import unicodedata
from html import unescape
from pathlib import Path

from conferir_ocr import EDICOES, RAIZ, ler_json, verificar_json
from quadro_editorial import bloqueios_editoriais
from recortar_pdf import conferir_recorte


def sha_pdf(arquivo, cache):
    if arquivo not in cache:
        assinatura = hashlib.sha256()
        with arquivo.open("rb") as entrada:
            for bloco in iter(lambda: entrada.read(1024 * 1024), b""):
                assinatura.update(bloco)
        cache[arquivo] = assinatura.hexdigest()
    return cache[arquivo]


def texto_json(arquivo):
    # A assinatura acompanha o conteúdo, inclusive a ordem dos versículos,
    # e pode ser reproduzida em checkouts com finais de linha diferentes.
    return json.dumps(ler_json(arquivo), ensure_ascii=False, sort_keys=True, separators=(",", ":"))


def texto_impresso(texto):
    sem_tags = unescape(re.sub(r"</?[A-Za-z][^>]*>", "", texto))
    return " ".join(unicodedata.normalize("NFC", sem_tags).split())


def conferir_extremos(capitulo, ficha):
    blocos = [capitulo]
    if "bis" in capitulo:
        blocos.append(capitulo["bis"])
    versos = [v for bloco in blocos for v in bloco["versiculos"]
              if type(v.get("n")) is int and v.get("tipo") not in ("bio", "estrofe")]
    if ficha["primeiro"]["versiculo"] > 0:
        versos = [v for v in versos if v["n"] > 0]  # Uma epígrafe pode ter n = 0.
    if not versos:
        raise ValueError("faltam os versículos dos extremos do recorte")
    for campo, verso in (("primeiro", versos[0]), ("ultimo", versos[-1])):
        marco = ficha[campo]
        trecho = texto_impresso(marco["trecho"])
        texto = texto_impresso(verso["texto"])
        coincide = texto.startswith(trecho) if campo == "primeiro" else texto.endswith(trecho)
        if verso["n"] != marco["versiculo"] or not trecho or not coincide:
            raise ValueError(f"o {campo} versículo do JSON diverge do limite testemunhado no PDF")


def arquivos(edicao, livro, n):
    pasta = RAIZ / "edicoes" / EDICOES[edicao] / livro
    local = RAIZ / "material" / "extracoes" / f"biblia-figueiredo-{edicao}" / livro / f"{n}.pdf"
    recorte = local if local.is_file() else pasta / f"{n}.pdf"
    ficha = RAIZ / "editorial" / "conferencias" / edicao / livro / f"{n}.json"
    return recorte, pasta / f"{n}.json", ficha


def conferir_capitulo(edicao, livro, n, etapa, cache):
    recorte, transcricao, ficha = arquivos(edicao, livro, n)
    impedimentos = bloqueios_editoriais(edicao, livro, n, etapa)
    if impedimentos:
        raise ValueError("pendências editoriais abertas: " + ", ".join(impedimentos))
    if not ficha.is_file():
        raise ValueError(f"falta a ficha de conferência visual {ficha.relative_to(RAIZ)}")
    dados = ler_json(ficha)
    if not isinstance(dados, dict):
        raise ValueError("formato de ficha inválido")
    for campo in ("primeiro", "ultimo"):
        marco = dados.get(campo)
        if not isinstance(marco, dict) or type(marco.get("versiculo")) is not int or marco["versiculo"] < 0:
            raise ValueError(f"falta o número do versículo em {campo}")
        if not isinstance(marco.get("trecho"), str) or not marco["trecho"].strip():
            raise ValueError(f"falta o trecho observado em {campo}")
    fontes = dados.get("fontes")
    if not isinstance(fontes, list) or not fontes:
        raise ValueError("falta a faixa física de origem")
    faixas = []
    for fonte in fontes:
        if not isinstance(fonte, dict):
            raise ValueError("fonte inválida")
        nome, paginas = fonte.get("volume"), fonte.get("paginas")
        if not isinstance(nome, str) or not re.fullmatch(r"[^/\\:]+\.[pP][dD][fF]", nome):
            raise ValueError("nome de volume inválido")
        if (not isinstance(paginas, list) or len(paginas) != 2 or
                any(type(p) is not int for p in paginas) or not 1 <= paginas[0] <= paginas[1]):
            raise ValueError("intervalo de páginas físicas inválido")
        volume = RAIZ / "material" / f"biblia-figueiredo-{edicao}" / nome
        if sha_pdf(volume, cache) != fonte.get("sha256"):
            raise ValueError(f"{nome} diverge da fonte conferida")
        faixas.append((volume, *paginas))
    if sha_pdf(recorte, cache) != dados.get("recorte_sha256"):
        raise ValueError("o PDF do capítulo diverge do recorte conferido")
    if etapa == "ocr":
        if not dados.get("ocr_sha256"):
            raise ValueError("falta registrar a conferência visual integral do OCR")
        texto = texto_json(transcricao)
        if "[ilegível]" in texto.casefold():
            raise ValueError("a transcrição contém o marcador [ilegível]")
        if hashlib.sha256(texto.encode("utf-8")).hexdigest() != dados["ocr_sha256"]:
            raise ValueError("o JSON mudou desde a conferência do OCR")
        erros = list(verificar_json(transcricao, n))
        if erros:
            raise ValueError(" | ".join(erros))
        conferir_extremos(json.loads(texto), dados)
    try:
        import pypdfium2 as pdfium
    except ModuleNotFoundError as erro:
        raise ValueError("instale pypdfium2 para comparar o recorte com as páginas do volume") from erro
    try:
        conferir_recorte(recorte, faixas, pdfium, silencioso=True)
    except pdfium.PdfiumError as erro:
        raise ValueError(f"erro ao renderizar o PDF: {erro}") from erro


def exigir(edicao, livro, capitulos, etapa, cache):
    erros = []
    for numero in capitulos:
        try:
            conferir_capitulo(edicao, livro, numero, etapa, cache)
        except (OSError, ValueError) as erro:
            erros.append(f"{edicao}/{livro}/{numero}: {erro}")
    if erros:
        raise ValueError("\n".join(erros))


def exigir_base(livro, capitulos, etapa="ocr"):
    exigir("1950", livro, capitulos, etapa, {})


def exigir_livro_1950(livro, capitulos=None):
    indice = ler_json(RAIZ / "edicoes" / "figueiredo" / livro / "index.json")
    previstos = indice.get("capitulos") if isinstance(indice, dict) else None
    if (not isinstance(previstos, list) or not previstos or
            any(type(n) is not int or n < 1 for n in previstos) or previstos != sorted(set(previstos))):
        raise ValueError(f"Índice de capítulos de 1950 inválido para {livro}.")
    if capitulos is None:
        if indice.get("totalCapitulos", len(previstos)) != len(previstos):
            raise ValueError(f"O índice de 1950 está incompleto para a conferência integral de {livro}.")
        capitulos = previstos
    elif not capitulos or any(n not in previstos for n in capitulos):
        raise ValueError(f"O pedido contém capítulo fora do índice de 1950 de {livro}.")
    exigir_base(livro, capitulos)


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("etapa", choices=("recorte", "ocr", "assinaturas"))
    cli.add_argument("edicao", choices=EDICOES)
    cli.add_argument("livro")
    cli.add_argument("capitulos", type=int, nargs="+")
    args = cli.parse_args()
    if not re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", args.livro) or min(args.capitulos) < 1:
        cli.error("use o identificador do livro e números positivos")
    cache = {}
    try:
        if args.etapa == "assinaturas":
            for n in args.capitulos:
                recorte, transcricao, _ = arquivos(args.edicao, args.livro, n)
                print(f"{args.edicao}/{args.livro}/{n}")
                print("recorte_sha256:", sha_pdf(recorte, cache))
                if transcricao.is_file():
                    print("ocr_sha256:", hashlib.sha256(texto_json(transcricao).encode("utf-8")).hexdigest())
            return
        if args.edicao == "original":
            exigir("1950", args.livro, args.capitulos, "ocr", cache)
        exigir(args.edicao, args.livro, args.capitulos, args.etapa, cache)
    except (OSError, ValueError) as erro:
        cli.exit(1, f"{erro}\n")
    print(f"{args.edicao}/{args.livro}: evidência de {args.etapa} válida para {args.capitulos}.")


if __name__ == "__main__":
    main()
