import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import test from 'node:test';

const read = path => readFileSync(new URL(path, import.meta.url), 'utf8');
const theme = JSON.parse(read('../shared/tema.json'));
const css = read('../src/styles/global.css').replace(/\/\*[\s\S]*?\*\//g, '');
const rules = [...css.matchAll(/([^{}]+)\{([^{}]*)\}/g)];

// Compara as declarações de identidade. O resultado na tela exige conferência visual.
function property(selector, name) {
  const declarations = rules.filter(([, key]) => key.trim() === selector)
    .flatMap(([, , block]) => block.split(';'));
  const entry = declarations.findLast(line => line.split(':')[0].trim() === name);
  assert.ok(entry, 'Declaração ausente em ' + selector + ' para ' + name);
  return entry.slice(entry.indexOf(':') + 1).trim();
}

test('o corpo do leitor usa a família tipográfica compartilhada', () => {
  const font = property(':root', '--font-text').split(',')[0].trim().replace(/['"]/g, '');
  assert.equal(font, theme.font);
  assert.equal(property('body', 'font-family'), 'var(--font-text)');
});

test('o site abre claro e só escurece por escolha do leitor', () => {
  const src = new URL('../src/', import.meta.url);
  const sources = readdirSync(src, { recursive: true }).filter(name => /\.(astro|css|js)$/.test(name));
  assert.ok(sources.length);
  for (const name of sources) {
    const text = readFileSync(new URL(name.replaceAll('\\', '/'), src), 'utf8');
    assert.ok(!text.includes('prefers-color-scheme'), name + ' consulta o tema do aparelho');
  }
});

for (const mode of ['light', 'dark']) {
  test('a paleta do leitor corresponde à referência compartilhada em ' + mode, () => {
    const dark = mode === 'dark';
    const { 'verse-marked': marked, correction, ...palette } = theme[mode];
    for (const [name, color] of Object.entries(palette)) {
      assert.equal(property(dark ? 'body.dark-mode' : ':root', '--' + name).toLowerCase(), color, name);
    }
    const verse = (dark ? 'body.dark-mode ' : '') + '.verse.verse-marked';
    const note = dark ? 'body.dark-mode :is(.fn-correction, .fn-direct-toggle)' : '.fn-correction, .fn-direct-toggle';
    assert.equal(property(verse, 'background-color').toLowerCase(), marked);
    assert.equal(property(note, 'color').toLowerCase(), correction);
  });
}
