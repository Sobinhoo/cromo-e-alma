// Teste do recortador de retratos: grade sintética 3x3 de cores lisas.
import { mkdtempSync, writeFileSync, readFileSync, readdirSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { deflateSync } from 'node:zlib';
import { lerPng, recortarGrade } from '../../../ferramentas/recortar-retratos.mjs';

let falhas = 0;
const conferir = (ok, msg) => { console.log(`${ok ? 'OK  ' : 'FALHA'}   ${msg}`); if (!ok) falhas++; };

// PNG RGB simples (filtro 0 em toda linha), escrito aqui para o teste não depender do script.
function crc32(buf) {
  let c = ~0;
  for (const b of buf) { c ^= b; for (let k = 0; k < 8; k++) c = (c >>> 1) ^ (0xedb88320 & -(c & 1)); }
  return ~c >>> 0;
}
function bloco(tipo, dados) {
  const t = Buffer.from(tipo, 'latin1');
  const tam = Buffer.alloc(4); tam.writeUInt32BE(dados.length);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(Buffer.concat([t, dados])));
  return Buffer.concat([tam, t, dados, crc]);
}
function pngRgb(larg, alt, corDe) {
  const cab = Buffer.alloc(13);
  cab.writeUInt32BE(larg, 0); cab.writeUInt32BE(alt, 4); cab[8] = 8; cab[9] = 2;
  const cru = Buffer.alloc(alt * (1 + larg * 3));
  for (let y = 0; y < alt; y++) {
    const o = y * (1 + larg * 3);
    for (let x = 0; x < larg; x++) cru.set(corDe(x, y), o + 1 + x * 3);
  }
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), bloco('IHDR', cab),
    bloco('IDAT', deflateSync(cru)), bloco('IEND', Buffer.alloc(0))]);
}

const cores = [[200, 30, 30], [30, 200, 30], [30, 30, 200], [200, 200, 30], [200, 30, 200],
  [30, 200, 200], [120, 60, 10], [10, 120, 60], [60, 10, 120]];
const pasta = mkdtempSync(join(tmpdir(), 'recorte-'));
try {
  const grade = join(pasta, 'grade.png');
  writeFileSync(grade, pngRgb(300, 300, (x, y) => cores[Math.floor(y / 100) * 3 + Math.floor(x / 100)]));
  const ids = cores.map((_, i) => `casa-${i}`);
  const saida = join(pasta, 'saida');
  recortarGrade(grade, saida, ids);
  const arquivos = readdirSync(saida).filter(f => f.endsWith('.png')).sort();
  conferir(arquivos.length === 9, `9 arquivos (achei ${arquivos.length})`);
  ids.forEach((id, i) => {
    const img = lerPng(readFileSync(join(saida, id + '.png')));
    conferir(img.largura === 128 && img.altura === 128, `${id} tem 128x128 (${img.largura}x${img.altura})`);
    const p = (64 * 128 + 64) * 4;
    const px = [...img.rgba.subarray(p, p + 4)];
    conferir(px.join() === [...cores[i], 255].join(), `${id}: centro com a cor da casa (${px})`);
  });
  const torta = join(pasta, 'torta.png');
  writeFileSync(torta, pngRgb(300, 200, () => [0, 0, 0]));
  let msg = '';
  try { recortarGrade(torta, join(pasta, 'x'), ids); } catch (e) { msg = e.message; }
  conferir(/quadrada/.test(msg), `imagem 300x200 dá erro claro ("${msg}")`);
} finally {
  rmSync(pasta, { recursive: true, force: true });
}
if (falhas) { console.error(`recortar: ${falhas} falha(s)`); process.exit(1); }
console.log('recortar: tudo certo');
