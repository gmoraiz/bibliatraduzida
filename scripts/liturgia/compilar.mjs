// Converte exemplos datados do Lecionário em um catálogo por celebração.
// A consulta no navegador recebe apenas o índice preparado pelo Node.
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { amostrasBrasileiras, fonteDiocese, gravar, lerFonte } from './arquivos.mjs';
import { santoral } from '../../shared/liturgia/santoral.mjs';
import { consultas, consultasPascais, solenidadesLocais } from '../../shared/liturgia/fontes/consultas.mjs';
import { calcularCalendario } from './calendario.mjs';
import { chaveLecionario } from './lecionario.mjs';

const modelos = [...amostrasBrasileiras(), 'complementos', 'ferias-comuns', 'domingos'];

// Nas festas do Senhor que substituem o domingo há uma leitura a mais.
// As referências são brasileiras, mesmo quando o formulário de exemplo
// foi coletado num dia de semana.
const fontesDominicais = lerFonte('segundas');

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
  // As sugestões não são amostras de um dia civil. Não participam da
  // escolha da missa nacional nem substituem seus formulários feriais.
  function incluir(id, modelo, local = false) {
    const tipos = ['1ª leitura', 'Salmo', ...(local ? ['2ª leitura'] : []), 'Evangelho'];
    const { leituras, selecao, fonteModelo } = modelo ?? {};
    if (!selecao || !fonteModelo?.startsWith('https://') ||
        leituras?.length !== tipos.length || leituras.some(ref => !ref.trim()))
      throw new Error('Seleção de leituras incompleta em ' + id);
    tabela.set(id, { fonteModelo, selecao, grupos: { dia: tipos.map((tipo, i) => [tipo, leituras[i]]) } });
  }
  for (const [md, santo] of Object.entries(santoral)) {
    if (santo.leiturasProprias || !['memoria', 'facultativa'].includes(santo.grau)) continue;
    incluir('consulta.' + md, consultas[md]);
    if (santo.consultaPascal) incluir('consulta.' + md + '.pascoa', consultasPascais[md]);
    if (santo.solenidadeLocal) incluir('local.' + md, solenidadesLocais[md], true);
  }
  const segundas = {};
  for (const [md, { segundaLeitura }] of Object.entries(santoral)) {
    if (!segundaLeitura) continue;
    const fonte = fontesDominicais[md];
    if (!fonte) throw new Error('Segunda leitura sem fonte em ' + md);
    segundas['santos.' + md] = { fonte, referencia: segundaLeitura };
  }
  return { celebracoes: Object.fromEntries([...tabela.keys()].sort().map(k => [k, tabela.get(k)])), segundas };
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const tabela = compilar();
  gravar('lecionario.json', tabela);
  console.log('Formulários por celebração e ciclo:', Object.keys(tabela.celebracoes).length);
}
