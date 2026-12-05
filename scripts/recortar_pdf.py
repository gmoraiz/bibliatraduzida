# /// script
# dependencies = ["pypdf>=5", "pypdfium2>=4"]
# ///
"""Recorta PDFs por páginas físicas e compara as páginas com os volumes de origem."""

import argparse
import hashlib
import os
import re
from contextlib import ExitStack, closing
from pathlib import Path
from tempfile import TemporaryDirectory


MATERIAL = Path(__file__).resolve().parents[1] / "material"
SLUG = r"[a-z0-9]+(?:-[a-z0-9]+)*"
NUMERO = r"[1-9][0-9]*"


def ler_faixas(tokens, padrao_nome):
    for token in tokens:
        partes = re.fullmatch(fr"({padrao_nome}):({NUMERO}):({NUMERO})", token)
        if partes is None:
            raise ValueError(f"Faixa inválida: {token}. Use nome:início:fim, com páginas a partir de 1.")
        nome, inicio, fim = partes.groups()
        inicio, fim = int(inicio), int(fim)
        if fim < inicio:
            raise ValueError(f"Faixa invertida: {token}.")
        yield nome, inicio, fim


def imagem_da_pagina(documento, indice):
    with closing(documento[indice]) as pagina:
        with closing(pagina.render(scale=2)) as imagem:
            return (pagina.get_size(), imagem.width, imagem.height,
                    hashlib.sha256(imagem.buffer).digest())


def conferir_recorte(recorte, faixas, pdfium, *, silencioso=False):
    with pdfium.PdfDocument(recorte) as pdf:
        esperado = sum(fim - inicio + 1 for _, inicio, fim in faixas)
        if len(pdf) != esperado:
            raise ValueError(f"{recorte} tem {len(pdf)} páginas. Os intervalos somam {esperado}.")

        indice = 0
        for fonte, inicio, fim in faixas:
            with pdfium.PdfDocument(fonte) as volume:
                if fim > len(volume):
                    raise ValueError(f"{fonte} só tem {len(volume)} páginas. Intervalo solicitado até {fim}.")
                for pagina in range(inicio, fim + 1):
                    if imagem_da_pagina(pdf, indice) != imagem_da_pagina(volume, pagina - 1):
                        raise ValueError(f"A página {indice + 1} de {recorte} difere da página {pagina} de {fonte}.")
                    indice += 1
    if not silencioso:
        print(f"{recorte}: as {esperado} páginas coincidem com as faixas indicadas, na ordem, a 144 dpi.")
        print("Confira visualmente o início do capítulo e o fim do último versículo antes de registrar a conferência.")


def conferir_ordem(recortes):
    numerados = sorted(int(nome) for nome in recortes if nome != "introducao")
    for anterior, seguinte in zip(numerados, numerados[1:]):
        _, _, fim = recortes[str(anterior)][0]
        _, inicio, _ = recortes[str(seguinte)][0]
        if fim > inicio:
            raise ValueError(f"O capítulo {anterior} termina na página {fim}, depois do início do {seguinte} na página {inicio}.")
        if seguinte == anterior + 1 and inicio > fim + 1:
            print(f"Confira as páginas {fim + 1}–{inicio - 1} entre os capítulos {anterior} e {seguinte}.")
    return numerados


def recortar(destino, recortes):
    from pypdf import PdfReader, PdfWriter

    with ExitStack() as arquivos:
        leitores = {}
        for nome, faixas in recortes.items():
            caminho = destino / f"{nome}.pdf"
            if os.path.lexists(caminho):
                raise FileExistsError(f"Já existe um recorte em {caminho}.")
            for fonte, _, fim in faixas:
                if fonte not in leitores:
                    arquivo = arquivos.enter_context(fonte.open("rb"))
                    leitores[fonte] = PdfReader(arquivo)
                total = len(leitores[fonte].pages)
                if fim > total:
                    raise ValueError(f"{nome}: página {fim} excede as {total} páginas de {fonte.name}.")

        destino.mkdir(parents=True, exist_ok=True)
        with TemporaryDirectory(prefix=".recorte-", dir=destino) as pasta:
            temporarios = Path(pasta)
            for nome, faixas in recortes.items():
                escritor = PdfWriter()
                for fonte, inicio, fim in faixas:
                    for pagina in range(inicio - 1, fim):
                        escritor.add_page(leitores[fonte].pages[pagina])
                with (temporarios / f"{nome}.pdf").open("wb") as saida:
                    escritor.write(saida)

            # Publica apenas PDFs completos e protege arquivos criados por outra execução.
            publicados = []
            try:
                for nome in recortes:
                    caminho = destino / f"{nome}.pdf"
                    pronto = temporarios / caminho.name
                    if os.name == "nt":
                        os.rename(pronto, caminho)  # No Windows, falha se o destino existir.
                    else:
                        os.link(pronto, caminho)
                    publicados.append(caminho)
            except (OSError, KeyboardInterrupt):
                for caminho in publicados:
                    caminho.unlink(missing_ok=True)
                raise

    for nome, faixas in recortes.items():
        origem = ", ".join(f"{inicio}–{fim} de {fonte.name}" for fonte, inicio, fim in faixas)
        print(f"{nome}.pdf  [{origem}]")
    print(f"Destino: {destino}")


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    modos = cli.add_subparsers(dest="modo", required=True)
    livro = modos.add_parser("livro", help="montar um livro a partir dos volumes da edição")
    capitulos = modos.add_parser("capitulos", help="recortar capítulos do PDF de um livro")
    conferir = modos.add_parser("conferir", help="comparar cada página do recorte com o intervalo do volume")
    for comando in (livro, capitulos):
        comando.add_argument("edicao", choices=("original", "1950"))
        comando.add_argument("livro", help="slug do livro, como 1-samuel")
    livro.add_argument("faixas", nargs="+", metavar="volume.pdf:início:fim",
                       help="nome do PDF da edição e páginas inclusivas, na ordem de leitura")
    livro.add_argument("--para-capitulos", nargs="+", type=int, action="extend", metavar="N",
                       help="somente na original, capítulos do pedido que usará o livro de apoio (padrão: livro inteiro)")
    capitulos.add_argument("faixas", nargs="+", metavar="capítulo:início:fim",
                          help="número do capítulo ou introducao e páginas inclusivas do livro")
    conferir.add_argument("recorte", type=Path, help="PDF do capítulo local ou já publicado")
    conferir.add_argument("faixas", nargs="+", metavar="caminho.pdf:início:fim",
                          help="PDF do volume e intervalo físico inclusivo, na ordem do recorte")
    args = cli.parse_args()

    if args.modo == "conferir":
        try:
            import pypdfium2 as pdfium
        except ModuleNotFoundError:
            cli.exit(1, "Instale pypdfium2 com python -m pip install pypdfium2 ou use uv run scripts/recortar_pdf.py.\n")
        try:
            faixas = list(ler_faixas(args.faixas, r".+\.(?i:pdf)"))
            conferir_recorte(args.recorte, faixas, pdfium)
        except (OSError, ValueError, pdfium.PdfiumError) as erro:
            cli.exit(1, f"Erro: {erro}\n")
        return

    edicao = f"biblia-figueiredo-{args.edicao}"
    pasta = MATERIAL / "extracoes" / edicao
    if not re.fullmatch(SLUG, args.livro):
        cli.error("Nome de livro inválido. Use o slug do catálogo, como 1-samuel.")
    if args.modo == "livro" and args.para_capitulos is not None:
        if args.edicao != "original" or min(args.para_capitulos) < 1:
            cli.error("--para-capitulos aceita capítulos positivos apenas no modo livro original.")

    try:
        from pypdf.errors import PyPdfError
    except ModuleNotFoundError:
        cli.exit(1, "Instale pypdf com python -m pip install pypdf ou use uv run scripts/recortar_pdf.py.\n")
    try:
        if args.modo == "livro":
            volumes = ler_faixas(args.faixas, r'[^<>:"/\\|?*\x00-\x1f]+\.(?i:pdf)')
            faixas = [(MATERIAL / edicao / volume, inicio, fim) for volume, inicio, fim in volumes]
            if args.edicao == "original":
                from conferencia import exigir_livro_1950
                exigir_livro_1950(args.livro, args.para_capitulos)
            recortar(pasta, {args.livro: faixas})
        else:
            fonte = pasta / f"{args.livro}.pdf"
            recortes = {}
            for nome, inicio, fim in ler_faixas(args.faixas, fr"{NUMERO}|introducao"):
                if nome in recortes:
                    raise ValueError(f"Saída repetida no mesmo lote: {nome}.pdf.")
                recortes[nome] = [(fonte, inicio, fim)]
            numeros = conferir_ordem(recortes)
            if args.edicao == "original":
                from conferencia import exigir_livro_1950
                if "introducao" in recortes and 1 not in numeros:
                    numeros.insert(0, 1)
                exigir_livro_1950(args.livro, numeros)
            recortar(pasta / args.livro, recortes)
    except (OSError, ValueError, PyPdfError) as erro:
        cli.exit(1, f"Erro: {erro}\n")


if __name__ == "__main__":
    main()
