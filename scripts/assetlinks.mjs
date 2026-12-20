import { mkdirSync, writeFileSync } from 'node:fs';

// O certificado de assinatura do app distribuído é público. A chave privada
// e o certificado usado para enviar o AAB não participam desta etapa.
const input = process.env.ANDROID_APP_CERT_SHA256;
if (!input) {
  console.warn('::warning::ANDROID_APP_CERT_SHA256 ausente. Publicação sem Android App Links.');
} else {
  const fingerprints = input.trim().split(/,|\r?\n/).map(value => {
    const hex = value.trim().toUpperCase();
    if (!/^(?:[0-9A-F]{64}|(?:[0-9A-F]{2}:){31}[0-9A-F]{2})$/.test(hex)) {
      throw new Error('ANDROID_APP_CERT_SHA256 deve conter 32 bytes hexadecimais por certificado.');
    }
    return hex.match(/[0-9A-F]{2}/g).join(':');
  });

  const statements = [{
    relation: ['delegate_permission/common.handle_all_urls'],
    target: {
      namespace: 'android_app',
      package_name: 'com.bibliatraduzida',
      sha256_cert_fingerprints: [...new Set(fingerprints)],
    },
  }];
  mkdirSync('dist/.well-known', { recursive: true });
  writeFileSync('dist/.well-known/assetlinks.json', JSON.stringify(statements, null, 2) + '\n');
}
