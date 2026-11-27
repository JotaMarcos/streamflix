// Barreira corrigida: blocos de código com rolagem que o teclado não alcançava (axe: scrollable-region-focusable).
// WCAG 2.2, critério 2.1.1 Teclado (nível A): tudo o que rola precisa receber foco para ser lido sem mouse.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';

const APP = new URL('../../main/angular/src/app/', import.meta.url);

function templates(dir) {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const path = join(dir, entry.name);
    if (entry.isDirectory()) return templates(path);
    return entry.name.endsWith('.html') ? [path] : [];
  });
}

// Blocos com a classe "code" têm altura máxima e overflow: auto, então podem rolar. O "code-wrap" quebra as linhas e
// guarda só o comando curto de subir os serviços: nunca rola, e uma parada de Tab ali só atrapalharia.
const scrollableCodeBlocks = templates(APP.pathname.replace(/^\/([A-Za-z]:)/, '$1')).flatMap((file) =>
  [...readFileSync(file, 'utf8').matchAll(/<pre\b[^>]*>/g)]
    .map((match) => ({ file: file.split(/[\\/]/).slice(-2).join('/'), tag: match[0] }))
    .filter(({ tag }) => /class="[^"]*\bcode\b/.test(tag) && !/\bcode-wrap\b/.test(tag)),
);

test('os templates têm blocos de código com rolagem (o teste não passa vazio)', () => {
  assert.ok(scrollableCodeBlocks.length >= 6, `achados: ${scrollableCodeBlocks.length}`);
});

test('todo bloco de código com rolagem recebe foco pelo teclado (tabindex="0")', () => {
  const missing = scrollableCodeBlocks.filter(({ tag }) => !/\btabindex="0"/.test(tag));
  assert.deepEqual(missing, [], 'sem foco, quem usa só o teclado não consegue rolar e ler o conteúdo');
});

test('todo bloco de código com rolagem tem nome acessível em linguagem simples (role="region" e aria-label)', () => {
  const unnamed = scrollableCodeBlocks.filter(
    ({ tag }) => !/\brole="region"/.test(tag) || !/\baria-label="[^"]{3,}"/.test(tag),
  );
  assert.deepEqual(unnamed, [], 'o leitor de tela precisa anunciar o que o bloco contém quando ele recebe foco');
});

test('o foco fica visível (WCAG 2.4.7): o CSS desenha contorno em :focus-visible', () => {
  const css = readFileSync(new URL('../../main/angular/src/styles.css', import.meta.url), 'utf8');
  assert.match(css, /:focus-visible\s*\{[^}]*outline:\s*2px solid/);
});
