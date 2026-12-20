import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { existsSync, mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

const script = fileURLToPath(new URL('../scripts/assetlinks.mjs', import.meta.url));

function generate(t, value) {
  const cwd = mkdtempSync(join(tmpdir(), 'biblia-assetlinks-'));
  t.after(() => rmSync(cwd, { recursive: true, force: true }));
  const result = spawnSync(process.execPath, [script], {
    cwd, encoding: 'utf8', env: { ...process.env, ANDROID_APP_CERT_SHA256: value },
  });
  const file = join(cwd, 'dist', '.well-known', 'assetlinks.json');
  return { ...result, statements: existsSync(file) ? JSON.parse(readFileSync(file, 'utf8')) : null };
}

test('Pages associa o pacote Android aos certificados de distribuição informados', t => {
  const first = Array(32).fill('AB').join(':');
  const second = Array(32).fill('CD').join(':');
  const result = generate(t, first + ', ' + 'ab'.repeat(32) + '\r\n' + second.toLowerCase());
  assert.equal(result.status, 0, result.stderr);
  assert.deepEqual(result.statements, [{
    relation: ['delegate_permission/common.handle_all_urls'],
    target: {
      namespace: 'android_app',
      package_name: 'com.bibliatraduzida',
      sha256_cert_fingerprints: [first, second],
    },
  }]);
});

test('sem certificado o site continua publicável sem autorizar um APK de teste', t => {
  const result = generate(t, '');
  assert.equal(result.status, 0);
  assert.match(result.stderr, /ANDROID_APP_CERT_SHA256 ausente/);
  assert.equal(result.statements, null);
});

test('uma impressão inválida interrompe a publicação antes de gerar a associação', t => {
  const result = generate(t, 'ab'.repeat(32) + ',01:02');
  assert.equal(result.status, 1);
  assert.match(result.stderr, /32 bytes/);
  assert.equal(result.statements, null);
});
