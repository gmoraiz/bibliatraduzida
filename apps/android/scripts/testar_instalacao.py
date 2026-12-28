"""Confere primeira abertura ou troca de APK em um emulador de teste sem o app."""

import argparse
import json
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree


PACKAGE = "com.bibliatraduzida"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial", help="Identificador do emulador com modo avião ativo e Wi-Fi desligado")
    parser.add_argument("apk", type=Path, help="APK de debug a validar")
    parser.add_argument("--anterior", type=Path, help="APK de debug anterior para testar a atualização")
    parser.add_argument("--saida", type=Path, required=True)
    args = parser.parse_args()
    if not re.fullmatch(r"emulator-\d+", args.serial):
        parser.error("Use um emulador descartável.")
    for apk in (args.anterior, args.apk):
        if apk and not apk.is_file():
            parser.error(f"APK ausente em {apk}")
    args.saida.mkdir(parents=True, exist_ok=True)

    def adb(*command):
        return subprocess.check_output(["adb", "-s", args.serial, *command], timeout=120)

    def shell(command):
        return adb("shell", command).decode().strip()

    def capture(name):
        (args.saida / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))

    def screen(*labels):
        # O primeiro quadro pode conter apenas o indicador de carregamento.
        nodes = {}
        for _ in range(8):
            time.sleep(0.5)
            # Sem raiz durante a troca de janela, o comando pode sair com código
            # zero sem XML. Ler a saída direta evita reaproveitar a tela anterior.
            data = adb("exec-out", "uiautomator", "dump", "/dev/tty")
            xml, end, _ = data.partition(b"</hierarchy>")
            if not end:
                continue
            root = ElementTree.fromstring(xml + end)
            nodes = {node.get(field): node.get("bounds") for node in root.iter("node")
                     for field in ("text", "content-desc") if node.get(field)}
            if all(label in nodes for label in labels):
                return nodes
        capture("falha")
        raise RuntimeError(f"Esperado {labels}, encontrei {list(nodes)}")

    def tap(bounds):
        left, top, right, bottom = map(int, re.findall(r"\d+", bounds))
        shell(f"input tap {(left + right) // 2} {(top + bottom) // 2}")

    def launch():
        print(shell(f"am start -W -n {PACKAGE}/.MainActivity"), flush=True)

    def install(apk, replace=False):
        print(adb("install", *(["-r"] if replace else []), str(apk)).decode(), flush=True)
        print(shell(f"dumpsys package {PACKAGE} | grep versionName"), flush=True)

    if f"package:{PACKAGE}" in shell(f"pm list packages {PACKAGE}").splitlines():
        parser.error("O emulador já tem o leitor. Use outro sem o app.")
    if shell("settings get global airplane_mode_on") != "1" or shell("settings get global wifi_on") != "0":
        parser.error("Ative o modo avião e desligue o Wi-Fi no emulador de teste.")
    install(args.anterior or args.apk)
    launch()
    nodes = screen("Pe. Figueiredo (1950)", "GÊNESIS", "Capítulo 1", "Entendi")
    capture("primeira-abertura")
    tap(nodes["Entendi"])
    menu = screen("Abrir menu", "Capítulo 1")
    capture("genesis")
    if not args.anterior:
        return

    tap(menu["Abrir menu"])
    tap(screen("Ativar tema escuro")["Ativar tema escuro"])
    screen("Abrir menu")
    path = "https://bibliatraduzida.com/figueiredo/salmos/118/?compare=all&v=100"
    shell(f"am start -W -a android.intent.action.VIEW -d '{path}' -p {PACKAGE}")
    counter = "Comparar edições, mais 3 edições"
    verse = "Pe. Figueiredo (1950), Versículo 100"
    screen(counter, verse)
    shell("input keyevent KEYCODE_HOME")
    time.sleep(1)
    shell(f"am force-stop {PACKAGE}")

    def resume(name):
        launch()
        nodes = screen(counter, verse, "Abrir menu")
        if "Entendi" in nodes:
            raise RuntimeError("A dica reapareceu")
        capture(name)
        tap(nodes["Abrir menu"])
        screen("Ativar tema claro")
        shell("input keyevent KEYCODE_BACK")
        screen(counter)
        prefs = ElementTree.fromstring(adb("exec-out", "run-as", PACKAGE, "cat", "shared_prefs/reader.xml"))
        position = json.loads(prefs.find("string[@name='lastReading']").text)
        print(name, position, flush=True)
        if (position["book"], position["chapter"], position["verse"]) != ("salmos", 118, 100):
            raise RuntimeError("A passagem mudou")
        return position, nodes[verse]

    before = resume("antes")
    install(args.apk, replace=True)
    after = resume("depois")
    if before != after:
        raise RuntimeError("A posição do versículo ou as edições mudaram")
    print("Atualização confirmada em modo avião.")


if __name__ == "__main__":
    main()
