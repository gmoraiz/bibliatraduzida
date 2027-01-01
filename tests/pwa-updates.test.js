import test from 'node:test';
import assert from 'node:assert/strict';
import { setImmediate } from 'node:timers/promises';
import { watchPwaUpdates } from '../src/scripts/pwa.js';

const version = 'a'.repeat(24);
const installed = 'b'.repeat(24);
const options = { scope: '/', updateViaCache: 'none' };

function browser(release, active = true) {
  const window = new EventTarget();
  const requests = [], registrations = [];
  const registration = { update() { registrations.push('update'); } };
  window.document = new EventTarget();
  window.navigator = {
    onLine: true,
    serviceWorker: {
      getRegistration: async () => active ? registration : undefined,
      register: (...args) => registrations.push(args),
    },
  };
  window.fetch = async (...args) => {
    requests.push(args);
    return Response.json(release);
  };
  return { window, requests, registrations, registration };
}

test('a primeira instalação e o acesso que ignorou o serviço antigo pedem o JS da publicação', async () => {
  for (const active of [false, true]) {
    const { window, requests, registrations } = browser({ version }, active);
    watchPwaUpdates(window);
    await setImmediate();
    assert.deepEqual(requests, [['/pwa-versao.json', { cache: 'no-store' }]]);
    assert.deepEqual(registrations, [['/service-worker.js?rev=' + version, options]]);
  }
});

test('um capítulo reaberto ou reconectado verifica mudanças sem repetir uma consulta em andamento', async () => {
  const release = { version: installed, installed };
  const { window, registrations, requests, registration } = browser(release);
  window.navigator.onLine = false;
  watchPwaUpdates(window);
  await setImmediate();
  assert.deepEqual(requests, []);
  window.navigator.onLine = true;
  window.dispatchEvent(new Event('online'));
  window.document.dispatchEvent(new Event('visibilitychange'));
  await setImmediate();
  assert.equal(requests.length, 1);
  assert.deepEqual(registrations, []);
  release.version = version;
  window.document.hidden = true;
  window.document.dispatchEvent(new Event('visibilitychange'));
  window.dispatchEvent(new Event('pageshow'));
  await setImmediate();
  assert.equal(requests.length, 1);
  window.document.hidden = false;
  window.dispatchEvent(Object.assign(new Event('pageshow'), { persisted: true }));
  await setImmediate();
  assert.deepEqual(registrations, [['/service-worker.js?rev=' + version, options]]);
  registration.installing = {};
  window.document.dispatchEvent(new Event('visibilitychange'));
  await setImmediate();
  assert.equal(requests.length, 2);
});

test('sem uma versão válida, preserva o registro existente ou usa o endereço original', async () => {
  const first = browser({ version: '../invalida' }, false);
  watchPwaUpdates(first.window);
  const old = browser({});
  old.window.fetch = async () => new Response('', { status: 404 });
  watchPwaUpdates(old.window);
  await setImmediate();
  assert.deepEqual(first.registrations, [['/service-worker.js', options]]);
  assert.deepEqual(old.registrations, ['update']);
});
