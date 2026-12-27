// Converte exemplos datados do Lecionário em um catálogo por celebração.
// A consulta no navegador recebe apenas o índice preparado pelo Node.
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { fonteDiocese, gravar, lerFonte } from './arquivos.mjs';
import { calcularCalendario } from './calendario.mjs';
import { chaveLecionario } from './lecionario.mjs';

const modelos = ['br-2026', 'br-2027', 'complementos', 'ferias-comuns', 'domingos'];

// Nas festas do Senhor que substituem o domingo há uma leitura a mais.
// As referências são brasileiras, mesmo quando o formulário de exemplo
// foi coletado num dia de semana.
const dominicais = {
  '02-02': ['2025-02-02', 'https://liturgia.cancaonova.com/pb/liturgia/apresentacao-senhor-festa-domingo/'],
  '08-06': ['2028-08-06', 'https://nsraperpetuosocorro.com.br/liturgia?date=2028-08-06'],
  '09-14': ['2025-09-14', 'https://arquisp.org.br/wp-content/uploads/2025/06/Ano-49C-51-EXALTACAO-DA-SANTA-CRUZ.pdf#page=2'],
  '11-09': ['2025-11-09', 'https://www.cnbb.org.br/dedicacao-da-basilica-de-latrao/'],
};

function validar(dia, calendario) {
  if (!dia.grupos?.dia?.length || !dia.titulo || (dia.semana && dia.semana !== calendario.semana) ||
      (dia.anoDominical && dia.anoDominical !== calendario.anoDominical))
    throw new Error('Modelo inconsistente em ' + dia.data);
  for (const [nome, blocos] of Object.entries(dia.grupos)) {
    if (!blocos.length || blocos[blocos.length - 1][0] !== 'Evangelho' ||
        blocos.some(([tipo, ref]) => !tipo || !ref?.trim()))
      throw new Error('Formulário incompleto em ' + dia.data + ' — ' + nome);
  }
}

export function compilar() {
  const tabela = new Map();
  for (const nome of modelos) {
    for (const dia of lerFonte(nome)) {
      const calendario = calcularCalendario(dia.data);
      validar(dia, calendario);
      const id = chaveLecionario(calendario);
      const anterior = tabela.get(id);
      if (anterior) {
        // Nunca escolher silenciosamente entre dois formulários diferentes.
        if (JSON.stringify(anterior.grupos) !== JSON.stringify(dia.grupos))
          throw new Error('Verificar ciclo de ' + id + ' em ' + anterior.dataModelo + ' e ' + dia.data);
        continue;
      }
      const fonteModelo = dia.fonte || fonteDiocese(dia.data);
      const { grupos, conferenciaBrasilPendente, fontesComplementares } = dia;
      tabela.set(id, { dataModelo: dia.data, fonteModelo, conferenciaBrasilPendente, fontesComplementares, grupos });
    }
  }
  const segundas = {};
  for (const [md, [dataModelo, fonte]] of Object.entries(dominicais)) {
    const { chave, segundaLeituraDominical: referencia } = calcularCalendario(dataModelo);
    if (chave !== 'santos.' + md || !referencia) throw new Error('Festa do Senhor inválida em ' + dataModelo);
    segundas[chave] = { dataModelo, fonte, referencia };
  }
  return { celebracoes: Object.fromEntries([...tabela.keys()].sort().map(k => [k, tabela.get(k)])), segundas };
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const tabela = compilar();
  gravar('lecionario.json', tabela);
  console.log('Formulários por celebração e ciclo:', Object.keys(tabela.celebracoes).length);
}
