// Recorta uma grade 3x3 de retratos (PNG) em 9 arquivos 128x128.
// Uso: node ferramentas/recortar-retratos.mjs <grade.png> <pastaSaida> <id1,...,id9>
// Sem dependências: decodifica e grava PNG com o zlib do próprio Node.
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { inflateSync, deflateSync } from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ASSINATURA = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
const LADO = 128;
const MARGEM = 0.04;

/** Lê um PNG RGB ou RGBA de 8 bits sem entrelaçamento. Devolve {largura, altura, rgba}. */
export function lerPng(buf) {
  if (!buf.subarray(0, 8).equals(ASSINATURA)) throw new Error('O arquivo não é um PNG.');
  let pos = 8, largura = 0, altura = 0, profundidade = 0, tipo = 0, entrelacado = 0;
  const partes = [];
  while (pos < buf.length) {
    const tam = buf.readUInt32BE(pos);
    const nome = buf.toString('latin1', pos + 4, pos + 8);
    const dados = buf.subarray(pos + 8, pos + 8 + tam);
    if (nome === 'IHDR') {
      largura = dados.readUInt32BE(0); altura = dados.readUInt32BE(4);
      profundidade = dados[8]; tipo = dados[9]; entrelacado = dados[12];
    } else if (nome === 'IDAT') partes.push(dados);
    else if (nome === 'IEND') break;
    pos += 12 + tam;
  }
  if (profundidade !== 8 || (tipo !== 2 && tipo !== 6) || entrelacado !== 0) {
    throw new Error(`Formato de PNG sem suporte (profundidade ${profundidade}, tipo ${tipo}, entrelaçado ${entrelacado}). Use RGB ou RGBA de 8 bits sem entrelaçamento.`);
  }
  const bpp = tipo === 6 ? 4 : 3;
  const linha = largura * bpp;
  const cru = inflateSync(Buffer.concat(partes));
  const px = Buffer.alloc(altura * linha);
  for (let y = 0; y < altura; y++) {
    const filtro = cru[y * (linha + 1)];
    const ent = cru.subarray(y * (linha + 1) + 1, (y + 1) * (linha + 1));
    const sai = px.subarray(y * linha, (y + 1) * linha);
    const cima = y > 0 ? px.subarray((y - 1) * linha, y * linha) : null;
    for (let i = 0; i < linha; i++) {
      const a = i >= bpp ? sai[i - bpp] : 0;
      const b = cima ? cima[i] : 0;
      const c = cima && i >= bpp ? cima[i - bpp] : 0;
      let v;
      switch (filtro) {
        case 0: v = 0; break;
        case 1: v = a; break;
        case 2: v = b; break;
        case 3: v = (a + b) >> 1; break;
        case 4: { const p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
          v = pa <= pb && pa <= pc ? a : pb <= pc ? b : c; break; }
        default: throw new Error(`Filtro de PNG desconhecido: ${filtro}`);
      }
      sai[i] = (ent[i] + v) & 255;
    }
  }
  const rgba = Buffer.alloc(largura * altura * 4);
  for (let i = 0, j = 0; i < px.length; i += bpp, j += 4) {
    rgba[j] = px[i]; rgba[j + 1] = px[i + 1]; rgba[j + 2] = px[i + 2]; rgba[j + 3] = bpp === 4 ? px[i + 3] : 255;
  }
  return { largura, altura, rgba };
}

const TABELA_CRC = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
function crc32(buf) {
  let c = 0xffffffff;
  for (const b of buf) c = TABELA_CRC[(c ^ b) & 255] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function bloco(nome, dados) {
  const n = Buffer.from(nome, 'latin1');
  const tam = Buffer.alloc(4); tam.writeUInt32BE(dados.length);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(Buffer.concat([n, dados])));
  return Buffer.concat([tam, n, dados, crc]);
}

/** Grava um PNG RGBA de 8 bits (filtro 0 em toda linha). */
export function gravarPng({ largura, altura, rgba }) {
  const cab = Buffer.alloc(13);
  cab.writeUInt32BE(largura, 0); cab.writeUInt32BE(altura, 4); cab[8] = 8; cab[9] = 6;
  const cru = Buffer.alloc(altura * (1 + largura * 4));
  for (let y = 0; y < altura; y++) rgba.copy(cru, y * (1 + largura * 4) + 1, y * largura * 4, (y + 1) * largura * 4);
  return Buffer.concat([ASSINATURA, bloco('IHDR', cab), bloco('IDAT', deflateSync(cru, { level: 9 })), bloco('IEND', Buffer.alloc(0))]);
}

/** Corta a grade 3x3 e grava <id>.png (128x128) para cada um dos 9 ids, na ordem de leitura. */
export function recortarGrade(arquivo, pastaSaida, ids) {
  if (ids.length !== 9) throw new Error(`São 9 ids, um por casa da grade (vieram ${ids.length}).`);
  const img = lerPng(readFileSync(arquivo));
  if (Math.abs(img.largura - img.altura) / Math.max(img.largura, img.altura) > 0.02) {
    throw new Error(`A grade precisa ser quadrada; esta tem ${img.largura}x${img.altura}.`);
  }
  mkdirSync(pastaSaida, { recursive: true });
  const casaL = img.largura / 3, casaA = img.altura / 3;
  ids.forEach((id, i) => {
    const x0 = (i % 3) * casaL + casaL * MARGEM, y0 = Math.floor(i / 3) * casaA + casaA * MARGEM;
    const larg = casaL * (1 - 2 * MARGEM), alt = casaA * (1 - 2 * MARGEM);
    const rgba = Buffer.alloc(LADO * LADO * 4);
    for (let y = 0; y < LADO; y++) {
      const sy = Math.min(img.altura - 1, Math.floor(y0 + (y + 0.5) * alt / LADO));
      for (let x = 0; x < LADO; x++) {
        const sx = Math.min(img.largura - 1, Math.floor(x0 + (x + 0.5) * larg / LADO));
        img.rgba.copy(rgba, (y * LADO + x) * 4, (sy * img.largura + sx) * 4, (sy * img.largura + sx) * 4 + 4);
      }
    }
    writeFileSync(join(pastaSaida, id + '.png'), gravarPng({ largura: LADO, altura: LADO, rgba }));
  });
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const [arquivo, pasta, lista] = process.argv.slice(2);
  if (!arquivo || !pasta || !lista) {
    console.error('Uso: node ferramentas/recortar-retratos.mjs <grade.png> <pastaSaida> <id1,...,id9>');
    process.exit(2);
  }
  try {
    recortarGrade(arquivo, pasta, lista.split(',').map(s => s.trim()));
    console.log(`9 retratos gravados em ${pasta}`);
  } catch (e) {
    console.error(e.message);
    process.exit(1);
  }
}
