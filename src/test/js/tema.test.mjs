// Confere a paleta "cartaz de rua" e as fontes empacotadas (spec v2, G5).
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const raiz = join(dirname(fileURLToPath(import.meta.url)), '../../main/resources/web');
const css = readFileSync(join(raiz, 'css/estilo.css'), 'utf8');
let falhas = 0;
const conferir = (ok, msg) => { console.log(`${ok ? 'OK  ' : 'FALHA'}   ${msg}`); if (!ok) falhas++; };

const paleta = {
  concreto: '#15171a', reboco: '#1f2227', junta: '#353941', giz: '#e6e1d6', fuligem: '#8c9098',
  sodio: '#f0ad2e', cromo: '#3ccfe0', ruido: '#e8368f', sangue: '#e0483a', farmacia: '#68cf88',
};
for (const [nome, hex] of Object.entries(paleta)) {
  conferir(new RegExp(`--${nome}:\\s*${hex}\\b`, 'i').test(css), `--${nome} = ${hex}`);
}
{
  // Uma chave a menos aninha o resto da folha dentro de uma regra (CSS aninhado) e quebra o layout.
  let saldo = 0, negativo = false;
  for (const c of css.replace(/\/\*[\s\S]*?\*\//g, '')) { if (c === '{') saldo++; if (c === '}' && --saldo < 0) negativo = true; }
  conferir(saldo === 0 && !negativo, `chaves do CSS equilibradas (saldo ${saldo})`);
}
const fontes = [...css.matchAll(/url\(["']?\/fontes\/([^"')]+)["']?\)/g)].map(m => m[1]);
conferir(fontes.length >= 3, `@font-face aponta para 3 arquivos em /fontes/ (achei ${fontes.length})`);
for (const f of fontes) {
  let existe = true;
  try { readFileSync(join(raiz, 'fontes', f)); } catch { existe = false; }
  conferir(existe, `arquivo de fonte existe: ${f}`);
}
for (const arq of ['css/estilo.css', 'js/mapa.js', 'js/editor-mapa.js']) {
  const t = readFileSync(join(raiz, arq), 'utf8').toLowerCase();
  for (const velho of ['#19f0ff', '#ff2bd6', '#0c1120']) conferir(!t.includes(velho), `${arq} sem a cor antiga ${velho}`);
}
if (falhas) { console.error(`tema: ${falhas} falha(s)`); process.exit(1); }
console.log('tema: tudo certo');
