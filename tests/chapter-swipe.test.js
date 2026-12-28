import assert from 'node:assert/strict';
import test from 'node:test';
import { shouldTurn, swipeDirection } from '../src/scripts/chapter-swipe.js';

test('um toque ou uma rolagem diagonal não iniciam a troca de capítulo', () => {
  assert.equal(swipeDirection(-6, 8), null);
  assert.equal(swipeDirection(0, 22), 'scroll');
  assert.equal(swipeDirection(-24, -21), 'scroll');
  assert.equal(swipeDirection(26, 20), 'scroll');
});

test('o arrasto horizontal segue o sentido da leitura', () => {
  assert.equal(swipeDirection(-50, 12), 'next');
  assert.equal(swipeDirection(50, -14), 'prev');
});

test('a distância necessária acompanha a tela e permite desistir do gesto', () => {
  assert.equal(shouldTurn(120, 390, 0), true);
  assert.equal(shouldTurn(120, 768, 0), false);
  assert.equal(shouldTurn(50, 390, -1.2), false);
  assert.equal(shouldTurn(-130, 390, 1), false);
});

test('um gesto curto e rápido avança, mas um toque impreciso não', () => {
  assert.equal(shouldTurn(70, 390, 0.8), true);
  assert.equal(shouldTurn(70, 390, 0.1), false);
  assert.equal(shouldTurn(20, 390, 1.5), false);
});

test('a virada de capítulo ou dia cancela ao inverter ou recuar e parar', () => {
  assert.equal(shouldTurn(150, 390, 0, 205), true);
  assert.equal(shouldTurn(150, 390, 0, 206), false);
  assert.equal(shouldTurn(150, 390, -1.2, 180), false);
});
