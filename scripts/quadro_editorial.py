"""Consulta o Kanban editorial mantido em arquivos Markdown."""

import argparse
import re
from dataclasses import dataclass
from datetime import date
from graphlib import CycleError, TopologicalSorter
from pathlib import Path


PENDENCIAS = Path(__file__).resolve().parents[1] / "editorial" / "pendencias"
ESTADOS = ("backlog", "em-andamento", "revisao-humana", "concluido")
PRIORIDADES = ("alta", "normal", "baixa")
CAMPOS = {"Estado", "Prioridade", "Prazo", "Depende de", "Bloqueia", "Edição", "Livro", "Capítulos"}
ID = r"[a-z0-9]+(?:-[a-z0-9]+)*"


@dataclass
class Cartao:
    id: str
    titulo: str
    estado: str
    prioridade: str
    prazo: str
    dependencias: list
    bloqueia: str
    edicao: str
    livro: str
    faixas: list


def ler_faixas(texto):
    if texto == "livro":
        return []  # O impedimento vale para qualquer capítulo do livro.
    faixas = []
    for item in texto.split(","):
        trecho = re.fullmatch(r"([1-9][0-9]*)(?:-([1-9][0-9]*))?", item.strip())
        if not trecho:
            raise ValueError("Capítulos deve conter números, faixas ou 'livro'")
        inicio = int(trecho[1])
        fim = int(trecho[2] or inicio)
        if fim < inicio:
            raise ValueError(f"faixa invertida em Capítulos: {item}")
        faixas.append((inicio, fim))
    return faixas


def ler_cartao(arquivo):
    conteudo = arquivo.read_text(encoding="utf-8-sig")
    linhas = conteudo.splitlines()
    if not re.fullmatch(ID, arquivo.stem) or not linhas or not linhas[0].startswith("# "):
        raise ValueError("use um ID em minúsculas no nome do arquivo e um título Markdown")
    campos = {}
    for linha in linhas[1:]:
        if not linha.strip() and not campos:
            continue
        if not linha.strip():
            break
        chave, separador, valor = linha.removeprefix("- ").partition(": ")
        if not linha.startswith("- ") or not separador or chave not in CAMPOS or chave in campos:
            raise ValueError(f"metadado inválido ou duplicado: {linha}")
        campos[chave] = valor.strip()
    estado = campos.get("Estado")
    prioridade = campos.get("Prioridade")
    if estado not in ESTADOS or prioridade not in PRIORIDADES:
        raise ValueError("Estado ou Prioridade inválidos")
    prazo = campos.get("Prazo", "")
    if prazo and date.fromisoformat(prazo).isoformat() != prazo:
        raise ValueError("use AAAA-MM-DD no Prazo")
    depende = [item.strip() for item in campos.get("Depende de", "").split(",") if item.strip()]
    bloqueia = campos.get("Bloqueia", "")
    edicao = campos.get("Edição", "")
    livro = campos.get("Livro", "")
    if "Bloqueia" in campos and (bloqueia not in ("recorte", "ocr") or edicao not in ("1950", "original")
                                 or not re.fullmatch(ID, livro) or not campos.get("Capítulos")):
        raise ValueError("Bloqueia exige etapa recorte/ocr, Edição 1950/original, Livro e Capítulos")
    if bloqueia and estado == "concluido":
        resolucao = conteudo.partition("\n## Resolução\n")[2].partition("\n#")[0]
        if not resolucao.strip():
            raise ValueError("registre a decisão e sua evidência em '## Resolução' antes de encerrar o impedimento")
    faixas = ler_faixas(campos["Capítulos"]) if "Capítulos" in campos else []
    return Cartao(arquivo.stem, linhas[0][2:].strip(), estado, prioridade, prazo, depende,
                  bloqueia, edicao, livro, faixas)


def ler_cartoes(pasta=None):
    pasta = PENDENCIAS if pasta is None else Path(pasta)
    if not pasta.is_dir():
        raise ValueError(f"pasta de pendências ausente: {pasta}")
    cartoes = {}
    for arquivo in sorted(pasta.glob("*.md")):
        try:
            cartoes[arquivo.stem] = ler_cartao(arquivo)
        except (ValueError, OSError) as erro:
            raise ValueError(f"{arquivo.name}: {erro}") from erro
    for c in cartoes.values():
        ausentes = set(c.dependencias) - cartoes.keys()
        if ausentes:
            raise ValueError(f"{c.id}: dependência ausente: {', '.join(sorted(ausentes))}")
    try:
        TopologicalSorter({c.id: c.dependencias for c in cartoes.values()}).prepare()
    except CycleError as erro:
        raise ValueError(f"dependência circular: {' → '.join(erro.args[1])}") from erro
    return cartoes


def bloqueios_editoriais(edicao, livro, numero, etapa, *, pasta=None):
    """IDs dos cartões abertos que impedem o aceite da etapa neste capítulo e edição."""
    if edicao not in ("1950", "original"):
        raise ValueError(f"edição desconhecida: {edicao}")
    if etapa not in ("recorte", "ocr"):
        raise ValueError(f"etapa desconhecida: {etapa}")
    return sorted(c.id for c in ler_cartoes(pasta).values()
                  if c.estado != "concluido" and c.edicao == edicao and c.livro == livro
                  and c.bloqueia in ("recorte", etapa)
                  and (not c.faixas or any(inicio <= numero <= fim for inicio, fim in c.faixas)))


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    filtros = cli.add_mutually_exclusive_group()
    filtros.add_argument("--estado", choices=ESTADOS)
    filtros.add_argument("--proximas", action="store_true", help="trabalho disponível a um agente")
    args = cli.parse_args()
    try:
        cartoes = ler_cartoes()
    except (ValueError, OSError) as erro:
        cli.exit(1, f"Erro no quadro: {erro}\n")
    ordem = sorted(cartoes.values(), key=lambda c: (PRIORIDADES.index(c.prioridade), c.prazo or "9999-12-31", c.id))
    for estado in ESTADOS:
        if (args.estado and estado != args.estado) or (args.proximas and estado != "backlog"):
            continue
        print(f"\n## {estado}")
        quantidade = 0
        for c in ordem:
            if c.estado != estado:
                continue
            aguarda = [dep for dep in c.dependencias if cartoes[dep].estado != "concluido"]
            if args.proximas and aguarda:
                continue
            detalhes = [f"prioridade {c.prioridade}"]
            if c.prazo:
                detalhes.append(f"prazo {c.prazo}")
            if aguarda:
                detalhes.append(f"aguarda {', '.join(aguarda)}")
            if c.bloqueia and c.estado != "concluido":
                detalhes.append(f"bloqueia {c.bloqueia}")
            print(f"- [{c.titulo}](editorial/pendencias/{c.id}.md) ({' · '.join(detalhes)})")
            quantidade += 1
        if not quantidade:
            print("Nenhum item.")


if __name__ == "__main__":
    main()
