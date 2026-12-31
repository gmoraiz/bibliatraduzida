import { test } from 'node:test';
import assert from 'node:assert/strict';
import { marcos, nomeSecao } from '../src/scripts/uso-liturgia.js';

test('somente categorias fixas de liturgia saem do leitor', () => {
  assert.deepEqual(['1ª leitura', 'Salmo responsorial', '2ª leitura', 'Evangelho', 'Cântico',
    'Epístola', 'título privado'].map(nomeSecao), [
    'primeira_leitura', 'salmo', 'segunda_leitura', 'evangelho', 'cantico', 'epistola', 'outra_leitura',
  ]);
});

test('saltar ao fim não marca a metade e o cabeçalho fixo não conta como texto', () => {
  const linhas = [0, 100, 200, 300, 400].map(top => ({ top, bottom: top + 100 }));
  assert.deepEqual(marcos(linhas, 450, 600), ['exibida', 'fim_visivel']);
  assert.deepEqual(marcos(linhas, 0, 290), ['exibida']);
  assert.deepEqual(marcos(linhas, 0, 300), ['exibida', 'metade_visivel']);
  assert.deepEqual(marcos(linhas, 490, 600), []);
  assert.deepEqual(marcos([], 0, 600), []);
  assert.deepEqual(marcos(linhas, 0, 600), ['exibida', 'metade_visivel', 'fim_visivel']);
});
