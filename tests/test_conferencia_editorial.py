import hashlib
import json
import sys
import tempfile
import unittest
from contextlib import redirect_stdout
from io import StringIO
from pathlib import Path
from unittest.mock import patch

from pypdf import PdfWriter

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import conferencia
import quadro_editorial
import recortar_pdf


class ConferenciaEditorialTest(unittest.TestCase):
    def setUp(self):
        pasta = tempfile.TemporaryDirectory()
        self.addCleanup(pasta.cleanup)
        raiz = Path(pasta.name)
        self.pendencias = raiz / "editorial" / "pendencias"
        self.pendencias.mkdir(parents=True)
        for modulo, atributo, valor in ((conferencia, "RAIZ", raiz),
                                       (quadro_editorial, "PENDENCIAS", self.pendencias)):
            substituicao = patch.object(modulo, atributo, valor)
            substituicao.start()
            self.addCleanup(substituicao.stop)

        self.recorte, self.json, self.ficha = conferencia.arquivos("1950", "amostra", 1)
        self.volume = raiz / "material" / "biblia-figueiredo-1950" / "volume-01.pdf"
        self.volume.parent.mkdir(parents=True)
        # Páginas sintéticas de tamanhos distintos tornam uma troca de ordem observável.
        pdf = PdfWriter()
        for largura in (40, 50, 60):
            pdf.add_blank_page(width=largura, height=70)
        pdf.write(self.volume)
        with redirect_stdout(StringIO()):
            recortar_pdf.recortar(self.recorte.parent, {"1": [(self.volume, 1, 2)]})
        self.capitulo = {"num": 1, "versiculos": [
            {"n": 1, "texto": "Começo do trecho."}, {"n": 2, "texto": "Final do trecho."}]}
        self.gravar(self.json, self.capitulo)
        self.evidencia = {
            "fontes": [{"volume": self.volume.name, "paginas": [1, 2],
                        "sha256": hashlib.sha256(self.volume.read_bytes()).hexdigest()}],
            "primeiro": {"versiculo": 1, "trecho": "Começo"},
            "ultimo": {"versiculo": 2, "trecho": "do trecho."},
            "recorte_sha256": hashlib.sha256(self.recorte.read_bytes()).hexdigest(),
        }

    def gravar(self, arquivo, dados):
        arquivo.parent.mkdir(parents=True, exist_ok=True)
        arquivo.write_text(json.dumps(dados, ensure_ascii=False), encoding="utf-8")

    def registrar_ocr(self):
        texto = conferencia.texto_json(self.json).encode("utf-8")
        self.evidencia["ocr_sha256"] = hashlib.sha256(texto).hexdigest()
        self.gravar(self.ficha, self.evidencia)

    def exigir(self, etapa="ocr"):
        conferencia.exigir_base("amostra", [1], etapa)

    def test_legado_recorte_e_ocr_sao_estados_distintos(self):
        with self.assertRaisesRegex(ValueError, "ficha"):
            self.exigir("recorte")
        self.gravar(self.ficha, self.evidencia)
        self.exigir("recorte")
        with self.assertRaisesRegex(ValueError, "OCR"):
            self.exigir()
        self.registrar_ocr()
        self.exigir()

    def test_comando_da_original_exige_base_de_1950_mesmo_com_ficha_propria(self):
        self.registrar_ocr()
        recorte, texto, ficha = conferencia.arquivos("original", "amostra", 1)
        volume = self.volume.parent.with_name("biblia-figueiredo-original") / self.volume.name
        for origem, copia in ((self.volume, volume), (self.recorte, recorte),
                              (self.json, texto), (self.ficha, ficha)):
            copia.parent.mkdir(parents=True, exist_ok=True)
            copia.write_bytes(origem.read_bytes())
        self.ficha.unlink()
        args = ["conferencia.py", "ocr", "original", "amostra", "1"]
        with patch.object(sys, "argv", args), redirect_stdout(StringIO()):
            with self.assertRaises(SystemExit) as bloqueio, patch("sys.stderr", new_callable=StringIO) as erro:
                conferencia.main()
            self.assertEqual(bloqueio.exception.code, 1)
            self.assertIn("1950/amostra/1", erro.getvalue())
            self.registrar_ocr()
            conferencia.main()

    def test_original_distingue_escopo_parcial_do_livro_inteiro(self):
        self.gravar(self.json.parent / "index.json", {"capitulos": [1, 2], "totalCapitulos": 2})
        self.registrar_ocr()
        conferencia.exigir_livro_1950("amostra", [1])
        for escopo in (None, [2], [1, 2], [3]):
            with self.subTest(escopo=escopo), self.assertRaises(ValueError):
                conferencia.exigir_livro_1950("amostra", escopo)

    def test_marcador_bloqueia_ate_com_assinatura_atual(self):
        self.capitulo["sumario"] = "[ilegível]"
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "ilegível"):
            self.exigir()

    def test_nota_do_titulo_exige_rodape_e_sinal_visivel(self):
        self.capitulo.update(tituloNota="a", tituloNotaSinal="<em>(a)</em>")
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "nota referenciada e ausente"):
            self.exigir()
        self.capitulo["notas"] = {"a": {"rotulo": "(a)", "texto": "Nota de título."}}
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        self.exigir()
        self.capitulo["tituloNotaSinal"] = "<em></em>"
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "sinal de nota de título inválido"):
            self.exigir()

    def test_sugestao_editorial_exige_fotografia_e_fonte(self):
        self.capitulo["versiculos"][0]["nota"] = "n"
        correcao = {
            "sugestao": "palavra", "local": "p. 2", "descricao": "Linha apagada",
            "explicacao": "Leitura conjectural pelo paralelo.",
            "fonte": {"titulo": "Comentário à passagem"},
            "imagem": "/edicoes/figueiredo/amostra/linha.png",
        }
        self.capitulo["notas"] = {"n": {"rotulo": "(1)", "texto": "Uma [palavra].", "correcoes": [correcao]}}
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "imagem da linha ausente"):
            self.exigir()
        (self.json.parent / "linha.png").touch()
        self.exigir()
        del correcao["fonte"]
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "fonte identificada"):
            self.exigir()
        correcao["fonte"] = {"titulo": "Comentário à passagem"}
        self.capitulo["notas"]["n"]["texto"] = "Uma palavra."
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "entre colchetes"):
            self.exigir()
        self.capitulo["notas"]["n"]["rotulo"] = "(1) Uma [palavra]."
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        self.exigir()

    def test_chamadas_no_texto_exigem_sinal_e_destino_proprios(self):
        verso = self.capitulo["versiculos"][0]
        verso["texto"] = 'Começo <sup data-nota="a"><em>(a)</em></sup> do <sup data-nota="b">(b)</sup> trecho.'
        self.capitulo["notas"] = {k: {"rotulo": k, "texto": "Rodapé."} for k in ("a", "b")}
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        self.exigir()
        for sinal in ("", "&nbsp;"):
            with self.subTest(sinal=sinal):
                original = verso["texto"]
                verso["texto"] = original.replace("<em>(a)</em>", sinal)
                self.gravar(self.json, self.capitulo)
                self.registrar_ocr()
                with self.assertRaisesRegex(ValueError, "sem sinal"):
                    self.exigir()
                verso["texto"] = original
        verso["nota"] = "a"
        del self.capitulo["notas"]["b"]
        self.gravar(self.json, self.capitulo)
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "chamada repetida.*nota referenciada e ausente: b"):
            self.exigir()

    def test_alteracoes_dos_arquivos_invalidam_o_registro(self):
        self.registrar_ocr()
        for arquivo in (self.volume, self.recorte, self.json):
            with self.subTest(arquivo=arquivo.name):
                original = arquivo.read_bytes()
                if arquivo == self.json:
                    self.gravar(arquivo, dict(self.capitulo, sumario="Outra leitura."))
                else:
                    arquivo.write_bytes(original + b"\n")
                with self.assertRaises(ValueError):
                    self.exigir()
                arquivo.write_bytes(original)
        self.exigir()

    def test_faixa_deslocada_de_mesmo_tamanho_diverge_do_volume(self):
        self.evidencia["fontes"][0]["paginas"] = [2, 3]
        self.registrar_ocr()
        with self.assertRaisesRegex(ValueError, "página 1"):
            self.exigir("recorte")

    def test_marcos_visuais_prevalecem_sobre_json_reassinado(self):
        for campo in ("primeiro", "ultimo"):
            with self.subTest(campo=campo):
                marco = self.evidencia[campo]
                anterior = marco["trecho"]
                marco["trecho"] = "Palavras divergentes."
                self.registrar_ocr()
                with self.assertRaises(ValueError):
                    self.exigir()
                marco["trecho"] = anterior

    def test_cartao_humano_exige_resolucao_para_liberar_ocr(self):
        self.registrar_ocr()
        arquivo = self.pendencias / "duvida-amostra.md"
        cartao = ("# Leitura da amostra\n\n- Estado: revisao-humana\n- Prioridade: normal\n"
                  "- Bloqueia: ocr\n- Edição: 1950\n- Livro: amostra\n- Capítulos: 1\n")
        arquivo.write_text(cartao, encoding="utf-8")
        self.exigir("recorte")
        with self.assertRaisesRegex(ValueError, "duvida-amostra"):
            self.exigir()
        encerrado = cartao.replace("revisao-humana", "concluido")
        arquivo.write_text(encerrado, encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "Resolução"):
            self.exigir()
        arquivo.write_text(encerrado + "\n## Resolução\n\nLeitura confirmada na página 2.\n", encoding="utf-8")
        self.exigir()


if __name__ == "__main__":
    unittest.main()
