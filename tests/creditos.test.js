import test from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';

const pagina = readFileSync(new URL('../src/pages/creditos.astro', import.meta.url), 'utf8');

test('os créditos do site identificam os dois pares de evangelistas de São Lourenço', () => {
  const conteudo = pagina.split('<main>')[1].split('</main>')[0];
  assert.doesNotMatch(conteudo, /Android|Kotlin|Jetpack|WorkManager/i);
  const janela = conteudo.split('aria-labelledby="evangelistas"')[1].split('</section>')[0];
  assert.match(janela, /Emil Frei Art Glass Co\./);
  assert.match(janela, /Saint_Lawrence_Church_.*Matthew_and_St\._Mark\.jpg/);
  assert.match(janela, /Saint_Lawrence_Church_.*Luke_and_St\._John\.jpg/);
  assert.match(janela, /Nheyob/);
  assert.match(janela, /CC0/);
});

test('cada imagem dos vitrais tem uma seção com fonte e indicação de uso', () => {
  const secoes = new Map([...pagina.matchAll(/<section aria-labelledby="([^"]+)">([\s\S]*?)<\/section>/g)]
    .map(([, id, texto]) => [id, texto]));
  const imagens = readdirSync(new URL('../src/vitrais/', import.meta.url));
  for (const nome of imagens.filter(n => /\.(webp|png|jpe?g|avif|svg)$/i.test(n))) {
    if (nome === 'pergaminho.svg') {
      assert.match(secoes.get('icones'), /textura de pergaminho/);
      continue;
    }
    const id = nome.replace(/\.[^.]+$/, '').replace(/^carta-.+$/, 'catolicas').replace(/^evangelistas-.+$/, 'evangelistas')
      .replace(/^friso-samuel$/, 'historicos').replace(/^atos$/, 'atos-dos-apostolos');
    const texto = secoes.get(id);
    assert.ok(texto, 'Falta identificar a fonte de ' + nome);
    assert.match(texto, /href="https:\/\/(commons\.wikimedia\.org\/wiki\/File:|www\.clevelandart\.org\/art\/)/, nome);
    assert.match(texto, /rel="license"|domínio público/i, nome);
  }
});

test('os créditos incluem os volumes de origem e os avisos de licença', () => {
  const volumes = JSON.parse(readFileSync(new URL('../src/data/volumes.json', import.meta.url)));
  const links = Object.values(volumes).flat().map(v => v.url);
  assert.equal(new Set(links).size, 35);
  for (const url of links) assert.equal(new URL(url).hostname, 'drive.google.com');
  for (const aviso of ['literata', 'david', 'ambo', 'apache', 'astro']) {
    assert.ok(pagina.includes('<pre>{' + aviso + '}</pre>'), aviso);
  }
});
