// Teste do conversor de Markdown do livro. Roda com: node src/test/js/markdown.test.mjs
import assert from 'node:assert/strict';
import { render, ancora } from '../../main/resources/web/js/markdown.js';

let falhas = 0;
function teste(nome, fn) {
  try { fn(); console.log('OK     ' + nome); } catch (e) { falhas++; console.log('FALHA  ' + nome + ': ' + e.message); }
}

teste('título com âncora e botão de rolar', () => {
  const h = render('# Olá\n[[rolar 3d6 dif 1]]');
  assert.ok(h.includes('id="ola"'), h);
  assert.ok(h.includes('data-cmd="3d6 dif 1"'), h);
  assert.ok(h.includes('class="rolar"'), h);
});

teste('HTML do texto é escapado', () => {
  const h = render('<script>alert(1)</script> e "aspas" & <b>');
  assert.ok(!h.includes('<script>'), h);
  assert.ok(!h.includes('<b>'), h);
  assert.ok(h.includes('&lt;script&gt;'), h);
});

teste('tabela de 2 colunas', () => {
  const h = render('| A | B |\n|---|:-:|\n| 1 | 2 |');
  assert.ok(h.includes('<table'), h);
  assert.equal((h.match(/<th[ >]/g) || []).length, 2, h);
  assert.equal((h.match(/<td[ >]/g) || []).length, 2, h);
});

teste('negrito, itálico, código, listas, citação e linha', () => {
  const h = render('Texto **forte** e *leve* com `x`.\n\n- um\n- dois\n\n1. a\n2. b\n\n> cita\n\n---');
  for (const t of ['<strong>forte</strong>', '<em>leve</em>', '<code>x</code>', '<ul>', '<ol>', '<blockquote>', '<hr>']) {
    assert.ok(h.includes(t), t + ' em ' + h);
  }
});

teste('links internos e externos; javascript: vira #', () => {
  const h = render('[Combate](#10-combate/dano) [site](https://exemplo.org) [mau](javascript:alert(1))');
  assert.ok(h.includes('href="#livro/10-combate/dano"'), h);
  assert.ok(h.includes('href="https://exemplo.org"') && h.includes('rel="noopener noreferrer"'), h);
  assert.ok(!h.includes('javascript:'), h);
});

teste('spoiler e quadro', () => {
  const h = render(':::spoiler O que aconteceu em 2023\nA bomba.\n:::\n\n:::quadro\nRegra de ouro.\n:::');
  assert.ok(/<details class="spoiler"><summary>O que aconteceu em 2023<\/summary>[\s\S]*A bomba\.[\s\S]*<\/details>/.test(h), h);
  assert.ok(/<aside class="quadro">[\s\S]*Regra de ouro\.[\s\S]*<\/aside>/.test(h), h);
});

teste('âncora sem acento', () => {
  assert.equal(ancora('Corporações & Gangues!'), 'corporacoes-gangues');
});

teste('atributo de rolar não fura aspas', () => {
  const h = render('[[rolar 2d6 "><img src=x>]]');
  assert.ok(!h.includes('<img'), h);
});

if (falhas) { console.log(falhas + ' falha(s)'); process.exit(1); }
console.log('markdown: tudo certo');
