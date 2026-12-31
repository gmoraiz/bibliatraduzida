import { dataLocal, deslocarData } from '../utils/liturgia.js';
import { registrar } from './estatisticas.js';

const porId = id => document.getElementById(id);
const nomeMes = new Intl.DateTimeFormat('pt-BR', { month: 'long', timeZone: 'UTC' });
const dataCompleta = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'full', timeZone: 'UTC' });

export function criarCalendario(escolher) {
  const abrir = porId('escolher-dia');
  const painel = porId('calendario');
  const mes = porId('mes');
  const ano = porId('ano');
  const grade = porId('dias');
  let selecionada;

  for (let m = 0; m < 12; m++) {
    const nome = nomeMes.format(Date.UTC(2000, m, 1));
    mes.add(new Option(nome[0].toUpperCase() + nome.slice(1), m));
  }

  function mostrarMes(data, focar = false) {
    const dia = new Date(data);
    const a = dia.getUTCFullYear();
    const m = dia.getUTCMonth();
    ano.value = a;
    mes.value = m;
    porId('mes-anterior').disabled = a === Number(ano.min) && m === 0;
    porId('mes-seguinte').disabled = a === Number(ano.max) && m === 11;
    const total = new Date(Date.UTC(a, m + 1, 0)).getUTCDate();
    const hoje = dataLocal();
    grade.inert = false;
    grade.replaceChildren();
    for (let n = 1; n <= total; n++) {
      const d = new Date(Date.UTC(a, m, n));
      const iso = d.toISOString().slice(0, 10);
      const botao = document.createElement('button');
      botao.type = 'button';
      botao.textContent = n;
      botao.dataset.data = iso;
      botao.setAttribute('aria-label', dataCompleta.format(d));
      botao.setAttribute('aria-pressed', String(iso === selecionada));
      if (iso === hoje) botao.setAttribute('aria-current', 'date');
      if (n === 1) botao.style.gridColumnStart = d.getUTCDay() + 1;
      botao.tabIndex = iso === data ? 0 : -1;
      botao.onclick = () => confirmar(iso);
      grade.append(botao);
    }
    if (focar) grade.querySelector('[tabindex="0"]').focus();
  }

  function trocarMes(delta) {
    if (!ano.reportValidity()) return;
    const inicio = new Date(Date.UTC(Number(ano.value), Number(mes.value) + delta, 1));
    mostrarMes(inicio.toISOString().slice(0, 10));
  }
  function confirmar(data, etapa = 'escolher') {
    painel.close();
    registrar('navegacao', 'liturgia', etapa, 'calendario');
    escolher(data);
  }

  abrir.onclick = () => {
    mostrarMes(selecionada);
    painel.showModal();
    registrar('painel_aberto', 'calendario', 'exibido', 'liturgia');
    grade.querySelector('[tabindex="0"]').focus();
  };
  porId('fechar-calendario').onclick = () => painel.close();
  painel.onclick = event => {
    if (event.target !== painel) return;
    const r = painel.getBoundingClientRect();
    if (event.clientX < r.left || event.clientX > r.right || event.clientY < r.top || event.clientY > r.bottom) painel.close();
  };
  porId('ir-hoje').onclick = () => confirmar(dataLocal(), 'hoje');
  porId('mes-anterior').onclick = () => trocarMes(-1);
  porId('mes-seguinte').onclick = () => trocarMes(1);
  mes.onchange = () => trocarMes(0);
  ano.oninput = () => {
    grade.inert = !ano.validity.valid;
    if (ano.validity.valid) trocarMes(0);
  };
  ano.onchange = () => ano.reportValidity();
  grade.onkeydown = event => {
    const salto = { ArrowLeft: -1, ArrowRight: 1, ArrowDown: 7, ArrowUp: -7 }[event.key];
    if (!salto) return;
    event.preventDefault();
    const proxima = deslocarData(event.target.dataset.data, salto);
    if (proxima) mostrarMes(proxima, true);
  };

  return (data, ciclo) => {
    selecionada = data;
    const d = new Date(data);
    porId('data-local').dateTime = data;
    const descricao = dataCompleta.format(d);
    porId('data-local').textContent = descricao.replace('-feira', '');
    abrir.setAttribute('aria-label', 'Escolher data, ' + descricao);
    porId('ciclo').textContent = ciclo ? ' · Ano\u00a0' + ciclo : '';
    for (const [id, delta] of [['dia-anterior', -1], ['dia-seguinte', 1]]) {
      const vizinha = deslocarData(data, delta);
      const botao = porId(id);
      botao.disabled = !vizinha;
      botao.onclick = event => {
        // O gesto concluído é a única chamada programática de click() nas setas.
        registrar('navegacao', 'liturgia', delta < 0 ? 'anterior' : 'proximo', event.isTrusted ? 'barra' : 'gesto');
        escolher(vizinha);
      };
    }
  };
}
