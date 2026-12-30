"""Recorta a Literata do aplicativo para as letras latinas usadas no site.

Requer Python 3.9+, fonttools e brotli (python -m pip install fonttools brotli).
Execute ao trocar as TTF do Android ou a faixa LATINO. A mesma faixa fica no
unicode-range de src/styles/global.css. Os demais caracteres, como o grego de
algumas notas, continuam vindo da TTF completa.
"""

from pathlib import Path

from fontTools.subset import Options, Subsetter, load_font, parse_unicodes, save_font


RAIZ = Path(__file__).resolve().parents[1]
ORIGEM = RAIZ / "apps/android/app/src/main/res/font"
DESTINO = RAIZ / "src/fontes"
LATINO = ("U+0-17F, U+1FC-1FD, U+259, U+2BB-2DD, U+300-304, U+1EBC-1EBD, U+2000-209F, "
          "U+20AC, U+2116, U+2122, U+2190-2193, U+2212, U+FB01-FB02")


def recortar(origem, destino):
    # Todos os recursos tipográficos e o hinting ficam, para a letra não mudar.
    opcoes = Options(flavor="woff2", layout_features=["*"], name_IDs=["*"], notdef_outline=True)
    fonte = load_font(origem, opcoes)
    recorte = Subsetter(opcoes)
    recorte.populate(unicodes=parse_unicodes(LATINO.replace("U+", "")))
    recorte.subset(fonte)
    save_font(fonte, destino, opcoes)


if __name__ == "__main__":
    DESTINO.mkdir(exist_ok=True)
    for origem in sorted(ORIGEM.glob("literata_*.ttf")):
        destino = DESTINO / (origem.stem + ".woff2")
        recortar(origem, destino)
        print(f"{destino.name}: {origem.stat().st_size} → {destino.stat().st_size} bytes")
