import assert from 'node:assert/strict';
import test from 'node:test';
import { anchorTo, dockSide, readPlace } from '../src/scripts/floating-tools.js';

const area = { left: 0, top: 72, right: 1265, bottom: 792 };
const box = (left, top) => ({ left, top, right: left + 164, bottom: top + 277 });

test('o painel guarda a distância até as bordas mais próximas', () => {
  assert.deepEqual(anchorTo(area, box(1077, 499)), { side: 'right', x: 24, edge: 'bottom', y: 16 });
  assert.deepEqual(anchorTo(area, box(40, 100)), { side: 'left', x: 40, edge: 'top', y: 28 });
});

test('o painel não passa da barra nem do fim da janela', () => {
  assert.equal(anchorTo(area, box(500, 10)).y, 0);
  assert.equal(anchorTo(area, box(500, 700)).y, 0);
});

test('encostar na lateral move o painel e insistir o recolhe', () => {
  assert.equal(dockSide(area, box(1101, 300), 1200, false), null);
  assert.equal(dockSide(area, box(1150, 300), 1200, false), null);
  assert.equal(dockSide(area, box(1170, 300), 1200, false), 'right');
  assert.equal(dockSide(area, box(-70, 300), 60, false), 'left');
});

test('o ponteiro na borda recolhe mesmo quando segura a ponta do painel', () => {
  assert.equal(dockSide(area, box(1105, 300), 1260, false), 'right');
  assert.equal(dockSide(area, box(-2, 300), 4, false), 'left');
});

test('a aba tolera um desvio lateral antes de reabrir o painel', () => {
  assert.equal(dockSide(area, box(1130, 300), 1212, true), 'right');
  assert.equal(dockSide(area, box(1130, 300), 1212, false), null);
  assert.equal(dockSide(area, box(1110, 300), 1192, true), null);
});

test('um registro ausente ou inválido volta ao lugar de origem', () => {
  const place = { side: 'left', x: 40, edge: 'top', y: 0, min: true };
  assert.deepEqual(readPlace(JSON.stringify(place)), place);
  for (const raw of [null, '{', '{}', '[]', JSON.stringify({ ...place, side: 'meio' }),
    JSON.stringify({ ...place, x: -5 }), JSON.stringify({ ...place, y: '8' })]) {
    assert.equal(readPlace(raw), null, String(raw));
  }
});
