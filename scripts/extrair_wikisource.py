"""Gera uma cópia de trabalho de um livro do Wikisource. Requer Python 3.9+ e lxml."""

import argparse
import json
import re
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.parse import unquote, urldefrag
from urllib.request import Request, urlopen

from lxml import html


RAIZ = Path(__file__).resolve().parents[1]
FONTES = {
    "douay-rheims": "https://en.wikisource.org/wiki/Bible_(Douay-Rheims,_Challoner)/",
    "vulgata": "https://la.wikisource.org/wiki/Vulgata_Clementina/",
}
# Os links antigos de Samuel em inglês redirecionam para os livros de Reis.
# Alguns capítulos latinos do acervo ainda não têm link.
SUBARTIGOS = {
    "douay-rheims": {"1-samuel": "1_Samuel", "2-samuel": "2_Samuel",
                    "1-reis": "3_Kings", "2-reis": "4_Kings",
                    "cantico-dos-canticos": "Song_of_Solomon",
                    "neemias": "Nehemiah", "tobias": "Tobit",
                    "sabedoria": "Wisdom_of_Solomon"},
    "vulgata": {"filemon": "Pauli_Epistola_ad_Philemonem",
                "tito": "Pauli_Epistola_ad_Titum", "tiago": "Jacobi_Epistola"},
}
CAPITULOS_HISTORICOS = {"1-samuel": 31, "2-samuel": 24, "1-reis": 22, "2-reis": 25}


def ler_json(arquivo):
    return json.loads(arquivo.read_text(encoding="utf-8"))


def url_do_livro(edicao, livro, pasta, indice):
    base = FONTES[edicao]
    if livro in SUBARTIGOS[edicao]:
        return base + SUBARTIGOS[edicao][livro]
    for numero in indice["capitulos"]:
        arquivo = pasta / f"{numero}.json"
        if arquivo.is_file():
            url, _ = urldefrag(ler_json(arquivo).get("link", ""))
            if url.startswith(base):
                return url
    raise ValueError(f"Falta um link do Wikisource no acervo de {livro}.")


def limpar(texto):
    return " ".join(texto.split())


def notas_do_livro(corpo):
    notas = {}
    for alvo in corpo.xpath('.//cite[starts-with(@id, "endnote_")]'):
        identificador = alvo.get("id")
        paragrafo = alvo.getparent()
        alvo.drop_tree()
        texto = re.sub(r"^\s*\d+\s*", "", paragrafo.text_content())
        notas[identificador] = limpar(texto)
        paragrafo.drop_tree()
    for item in corpo.xpath('.//li[starts-with(@id, "cite_note-")]'):
        referencia = item.xpath('.//*[contains(concat(" ", @class, " "), " reference-text ")]')
        if referencia:
            notas[item.get("id")] = limpar(referencia[0].text_content())
        item.drop_tree()
    return notas


def preparar_paragrafo(paragrafo):
    # Marcadores internos preservam texto e caudas de nós inline, inclusive entre notas.
    for sup in paragrafo.iter("sup"):
        links = sup.xpath(".//a/@href")
        numero = limpar(sup.text_content())
        if links and re.search(r"#(?:endnote_|cite_note-)", links[0]):
            marca = "{{nota:" + urldefrag(links[0]).fragment + "}}"
        elif numero.isdecimal():
            marca = "{{verso:" + numero + "}}"
        else:
            raise ValueError(f"Sobrescrito não reconhecido: {numero!r}")
        cauda = sup.tail or ""
        sup.clear()
        sup.text, sup.tail = marca, cauda
    texto = limpar(paragrafo.text_content())
    if re.match(r"^\[\d+\]", texto):
        texto = re.sub(r"\[(\d+)\]", r"{{verso:\1}}", texto)
    else:
        texto = re.sub(r"^(\d+)\s+-\s+", r"{{verso:\1}}", texto)
    return texto


def vincular_notas(capitulo, verso, notas):
    refs = list(dict.fromkeys(re.findall(r"\{\{nota:([^}]+)\}\}", verso["texto"])))
    if not refs:
        return
    numeros, textos = [], []
    for ref in refs:
        if not notas.get(ref):
            raise ValueError(f"Nota {ref} sem texto em {capitulo['num']},{verso['n']}.")
        numeros.append(ref.removeprefix("endnote_").removeprefix("cite_note-"))
        textos.append(notas[ref])
    if len(refs) == 1:
        rotulo = f"Nota {numeros[0]}"
        texto = textos[0]
        destaque = re.fullmatch(r'^"([^"]+)"\s*(?:\.{3}|…|:)\s*(.+)$', texto)
        if destaque:
            rotulo, texto = destaque.groups()
    else:
        # O leitor abre uma única nota por versículo. Conservar cada texto e seu número.
        rotulo = "Notas " + ", ".join(numeros)
        texto = " ".join(f"[{n}] {texto}" for n, texto in zip(numeros, textos))
    chave = f"fn{capitulo['num']}_v{verso['n']}"
    capitulo["notas"][chave] = {"rotulo": rotulo, "texto": texto}
    verso["nota"] = chave
    verso["texto"] = limpar(re.sub(r"\{\{nota:[^}]+\}\}", "", verso["texto"]))


def extrair_livro(documento, url):
    pagina = html.document_fromstring(documento.decode("utf-8"))
    canonica = pagina.xpath('string(//link[@rel="canonical"]/@href)')
    if unquote(canonica) != unquote(url):
        raise ValueError(f"Página inesperada para {url}. URL canônica do HTML: {canonica!r}")
    corpo = pagina.find_class("mw-parser-output")
    if not corpo:
        raise ValueError("O HTML não contém o texto da página do Wikisource.")
    corpo = corpo[0]
    for classe in ("wst-biblecontents", "ws-noexport", "mw-editsection", "noprint"):
        for elemento in corpo.find_class(classe):
            elemento.drop_tree()
    for elemento in corpo.xpath(".//style|.//script|.//table|.//nav"):
        elemento.drop_tree()
    for quebra in corpo.iter("br"):
        quebra.tail = " " + (quebra.tail or "")
    notas = notas_do_livro(corpo)
    capitulos = {}
    capitulo = None
    for elemento in corpo.xpath(".//h2|.//h3|.//h4|.//p"):
        if elemento.tag != "p":
            ancora = elemento.get("id") or elemento.xpath("string(.//*[@id][1]/@id)")
            numero = re.fullmatch(r"(?:Chapter|Psalm|Caput|Psalmus|Capitulum)_(\d+)", ancora, re.I)
            if elemento.tag == "h4" and not numero:
                continue
            capitulo = None
            if numero:
                n = int(numero[1])
                if n in capitulos:
                    raise ValueError(f"Capítulo repetido: {n}")
                capitulo = {"num": n, "sumario": "", "versiculos": [], "notas": {}, "link": f"{url}#{ancora}"}
                capitulos[n] = capitulo
        elif capitulo is not None:
            partes = re.split(r"\{\{verso:(\d+)\}\}", preparar_paragrafo(elemento))
            versiculos = capitulo["versiculos"]
            # Em Gn 23:12 e 23:18 há um algarismo solto antes da âncora do versículo.
            if (url == FONTES["douay-rheims"] + "Genesis" and capitulo["num"] == 23
                    and partes[0].strip() == "2" and len(partes) > 1 and partes[1] in ("12", "18")):
                partes[0] = ""
            if partes[0]:
                if versiculos:
                    ultimo = versiculos[-1]
                    ultimo["texto"] = limpar(ultimo["texto"] + " " + partes[0])
                else:
                    capitulo["sumario"] = limpar(capitulo["sumario"] + " " + partes[0])
            for numero, texto in zip(partes[1::2], partes[2::2]):
                versiculos.append({"n": int(numero), "texto": limpar(texto)})

    if not capitulos or list(capitulos) != list(range(1, len(capitulos) + 1)):
        raise ValueError(f"Capítulos ausentes ou fora de ordem: {list(capitulos)}")
    for n, capitulo in capitulos.items():
        versiculos = capitulo["versiculos"]
        numeros = [verso["n"] for verso in versiculos]
        if not numeros or numeros != sorted(set(numeros)):
            raise ValueError(f"Versículos ausentes, duplicados ou fora de ordem no capítulo {n}: {numeros}")
        faltantes = sorted(set(range(1, numeros[-1] + 1)).difference(numeros))
        if faltantes:
            print(f"Confira a numeração do capítulo {n} na fonte. Versículos ausentes: {faltantes}", file=sys.stderr)
        for verso in versiculos:
            vincular_notas(capitulo, verso, notas)
            if not verso["texto"]:
                raise ValueError(f"Versículo vazio: {n},{verso['n']}")
        if "{{nota:" in capitulo["sumario"]:
            raise ValueError(f"Nota no sumário do capítulo {n}. Confira sua posição na fonte.")
    if url.startswith(FONTES["douay-rheims"]):
        ultimo = capitulos[len(capitulos)]["versiculos"][-1]
        if "Old Testament New Testament" in ultimo["texto"]:
            raise ValueError("Navegação do Wikisource incorporada ao último versículo.")
    titulo = limpar(pagina.xpath('string(//h1[@id="firstHeading"])')).rsplit("/", 1)[-1]
    return titulo, capitulos


def salvar_previa(destino, indice, capitulos):
    arquivos = {f"{n}.json": capitulo for n, capitulo in capitulos.items()}
    arquivos["index.json"] = indice
    if destino.exists():
        nomes = {arquivo.name for arquivo in destino.glob("*.json")}
        if nomes == set(arquivos) and all(ler_json(destino / nome) == dados for nome, dados in arquivos.items()):
            return
        raise ValueError(f"A pasta {destino} já contém outra revisão. Renomeie-a para conservar a cópia anterior.")
    destino.parent.mkdir(exist_ok=True, parents=True)
    with TemporaryDirectory(dir=destino.parent) as temporaria:
        pasta = Path(temporaria) / destino.name
        pasta.mkdir()
        for nome, dados in arquivos.items():
            (pasta / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        pasta.rename(destino)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("edicao", choices=FONTES)
    parser.add_argument("livro", help="ID do livro no catálogo, por exemplo 1-samuel")
    parser.add_argument("--html", type=Path, help="usar uma cópia HTML completa da página oficial")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", args.livro):
        parser.error("ID de livro inválido.")
    pasta = RAIZ / "edicoes" / args.edicao / args.livro
    if not (pasta / "index.json").is_file():
        parser.error(f"Livro fora do catálogo de {args.edicao}: {args.livro}")
    indice = ler_json(pasta / "index.json")
    url = url_do_livro(args.edicao, args.livro, pasta, indice)
    if args.html:
        documento = args.html.read_bytes()
    else:
        pedido = Request(url, headers={"User-Agent": "BibliaTraduzida/1.0 (editorial review)"})
        with urlopen(pedido, timeout=45) as resposta:
            documento = resposta.read()
    titulo, capitulos = extrair_livro(documento, url)
    esperado = CAPITULOS_HISTORICOS.get(args.livro)
    if esperado and len(capitulos) != esperado:
        raise ValueError(f"{args.livro}: esperados {esperado} capítulos, encontrados {len(capitulos)}.")
    if titulo:
        indice["titulo"] = titulo
    indice["capitulos"] = list(capitulos)
    if "totalCapitulos" in indice:
        indice["totalCapitulos"] = len(capitulos)
    destino = RAIZ / "material" / "wikisource" / args.edicao / args.livro
    salvar_previa(destino, indice, capitulos)
    print(f"{len(capitulos)} capítulos disponíveis para revisão em {destino}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError) as erro:
        raise SystemExit(str(erro))
