import { mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';

const fontes = new URL('../../shared/liturgia/fontes/', import.meta.url);
const saida = new URL('../../material/liturgia-1950/', import.meta.url);

export function amostrasBrasileiras() {
  return readdirSync(fontes).filter(nome => /^br-\d{4}\.json$/.test(nome))
    .sort().map(nome => nome.slice(0, -5));
}

export function lerFonte(nome) {
  return JSON.parse(readFileSync(new URL(nome + '.json', fontes), 'utf8'));
}

export const fonteDiocese = data => 'https://diocesedeuberlandia.org.br/liturgia/' + data + '/';

// Os arquivos de trabalho são opcionais. Uma linha por dia facilita a comparação.
export function gravar(nome, dados) {
  mkdirSync(saida, { recursive: true });
  let texto = dados;
  if (Array.isArray(dados)) texto = '[\n' + dados.map(d => JSON.stringify(d)).join(',\n') + '\n]\n';
  else if (typeof dados !== 'string') texto = JSON.stringify(dados, null, 2) + '\n';
  writeFileSync(new URL(nome, saida), texto);
  console.log('material/liturgia-1950/' + nome);
}
