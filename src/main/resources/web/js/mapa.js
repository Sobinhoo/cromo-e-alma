import { el, limpar } from './dom.js';
import { acao, catalogo, toast } from './api.js';
import { assinar } from './estado.js';
import { registrarPainel } from './mesa.js';
import { montarEditor } from './editor-mapa.js';
import { CASA, COD, cor, alfa, FONTE } from './grade.js';

export { CASA, COD };

registrarPainel('mapa', alvo => montarMapa(alvo));

/** Tons de piso: concreto de rua, levemente variados. */
const TONS_PISO = ['#24272b', '#26292d', '#222529', '#27292c', '#232628', '#25272a', '#212427', '#282a2e', '#232528', '#26282b'];
const semMovimento = matchMedia('(prefers-reduced-motion: reduce)');

/** Mesmas faixas do servidor (Combate.faixaPorDistancia). */
export function faixaPorDistancia(casas) {
  if (casas <= 6) return { id: 'curta', nome: 'curta', dif: 1 };
  if (casas <= 15) return { id: 'media', nome: 'média', dif: 2 };
  if (casas <= 30) return { id: 'longa', nome: 'longa', dif: 3 };
  return { id: 'extrema', nome: 'extrema', dif: 4 };
}

/** Verde (inteiro) até vermelho (caído). */
export function corFerimento(fracao) {
  const f = Math.max(0, Math.min(1, fracao));
  return `hsl(${Math.round(140 * (1 - f))} 90% 55%)`;
}

/** Ferimentos e estado de um token: {fracao, caido, nome}. */
export function estadoToken(v, t) {
  if (t.tipo === 'pc') {
    const f = v.fichas.find(x => x.id === t.refId);
    if (!f) return { fracao: 0, caido: false, nome: t.nome };
    return { fracao: f.ferimentos / Math.max(1, f.derivados.totalCaixas), caido: f.morto, morrendo: f.turnosMorrendo > 0, nome: f.nome };
  }
  const n = v.npcs.find(x => x.id === t.refId);
  if (!n) return { fracao: 0, caido: false, nome: t.nome };
  // Para os jogadores o servidor não manda os números do NPC: só se ele caiu.
  const fracao = n.caixasTotal ? n.ferimentos / n.caixasTotal : (n.caido ? 1 : 0);
  return { fracao, caido: n.caido, nome: n.nome, nivel: n.nivel || '' };
}

/** Traços do selo de nível no token do NPC. */
export function tracosNivel(nivel) {
  return { Tenente: 1, Elite: 2, 'Chefão': 3 }[nivel] || 0;
}

/** Retratos já pedidos ao servidor (id → imagem). A imagem só desenha depois de carregar. */
const retratos = new Map();
const aoCarregarRetrato = new Set();
function retrato(id) {
  if (!id || !/^[a-z0-9-]{1,40}$/.test(id)) return null;
  let img = retratos.get(id);
  if (!img) {
    img = new Image();
    img.onload = () => { for (const f of aoCarregarRetrato) f(); };
    img.src = `/img/retratos/${id}.png`;
    retratos.set(id, img);
  }
  return img.complete && img.naturalWidth ? img : null;
}

const cache = new WeakMap();
/** Células, pisos e névoa chegam como texto (um caractere por casa). */
export function decodificar(m) {
  let d = cache.get(m);
  if (d) return d;
  const n = m.largura * m.altura;
  d = { cel: new Uint8Array(n), piso: new Uint8Array(n), rev: new Uint8Array(n) };
  for (let i = 0; i < n; i++) {
    d.cel[i] = (m.celulas.charCodeAt(i) - 48) || 0;
    d.piso[i] = (m.pisos.charCodeAt(i) - 48) || 0;
    d.rev[i] = m.revelado.charCodeAt(i) === 49 ? 1 : 0;
  }
  cache.set(m, d);
  return d;
}

/** Linha de visão e cobertura entre duas casas (Bresenham). */
export function linhaDeTiro(m, d, x0, y0, x1, y1) {
  const casas = [];
  let x = x0, y = y0;
  const dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
  let erro = dx + dy;
  while (!(x === x1 && y === y1)) {
    const e2 = 2 * erro;
    if (e2 >= dy) { erro += dy; x += sx; }
    if (e2 <= dx) { erro += dx; y += sy; }
    casas.push([x, y]);
  }
  const cod = (cx, cy) => d.cel[cy * m.largura + cx];
  let bloqueada = false;
  for (const [cx, cy] of casas.slice(0, -1)) {
    const c = cod(cx, cy);
    if (c === COD.PAREDE || c === COD.PORTA) bloqueada = true;
  }
  // Cobertura: a casa do alvo ou a que fica logo antes dela na linha.
  let cobertura = 'nenhuma';
  const perto = [casas[casas.length - 1], casas[casas.length - 2]].filter(Boolean);
  for (const [cx, cy] of perto) {
    const c = cod(cx, cy);
    if (c === COD.TOTAL) cobertura = 'total';
    else if (c === COD.MEIA && cobertura === 'nenhuma') cobertura = 'meia';
  }
  return { casas: Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)), bloqueada, cobertura };
}

export function montarMapa(alvo) {
  const barra = el('div', { class: 'mapa-barra' });
  const canvas = el('canvas', { class: 'mapa-canvas', tabindex: 0, 'aria-label': 'Mapa da cena' });
  const vazio = el('p', { class: 'mapa-vazio' });
  const camadaPopover = el('div', { class: 'mapa-camada' });
  const tela = el('div', { class: 'mapa-tela' }, canvas, vazio, camadaPopover);
  alvo.append(el('div', { class: 'mapa-area' }, barra, tela));

  const g = canvas.getContext('2d');
  const vista = { ox: 0, oy: 0, z: 1 };
  let v = null;
  let mapa = null;
  let dec = null;
  let mapaCentrado = null;
  let ferramenta = null;
  let colocando = null;
  let arrasto = null;
  let regua = null;
  let tamanho = null;
  let previa = null; // {tokenId, x, y} enquanto o servidor não responde
  let espaco = false;
  let pedidoQuadro = 0;
  let editorMontado = false;
  let barraJogador = null;

  const api = {
    definirFerramenta(f) { ferramenta = f; colocando = null; canvas.classList.toggle('pintando', !!f); redesenhar(); },
    colocar(pedido) { colocando = pedido; canvas.classList.add('pintando'); },
    mapaAtual: () => mapa,
    decodificado: () => dec,
    redesenhar: () => redesenhar(),
  };

  aoCarregarRetrato.add(() => redesenhar());
  function redesenhar() {
    if (!pedidoQuadro) pedidoQuadro = requestAnimationFrame(quadro);
  }

  function quadro(t) {
    pedidoQuadro = 0;
    desenhar(t || performance.now());
    // A vez de alguém pulsa (a não ser que a pessoa prefira menos movimento).
    if (v && v.iniciativa.ordem.length && !semMovimento.matches && document.body.contains(canvas)) redesenhar();
  }

  function casaEm(ev) {
    const r = canvas.getBoundingClientRect();
    const s = CASA * vista.z;
    return { x: Math.floor((ev.clientX - r.left - vista.ox) / s), y: Math.floor((ev.clientY - r.top - vista.oy) / s) };
  }

  const dentro = (x, y) => mapa && x >= 0 && y >= 0 && x < mapa.largura && y < mapa.altura;
  const ehMestre = () => v && v.eu && v.eu.mestre;
  const visivel = (x, y) => ehMestre() || (dentro(x, y) && dec.rev[y * mapa.largura + x] === 1);

  function meu(t) {
    if (ehMestre()) return true;
    if (t.tipo !== 'pc') return false;
    const f = v.fichas.find(x => x.id === t.refId);
    return !!f && f.donoId === v.eu.id;
  }

  function tokensDoMapa() {
    if (!mapa) return [];
    return v.tokens.filter(t => t.mapaId === mapa.id).map(t => previa && previa.tokenId === t.id ? { ...t, x: previa.x, y: previa.y } : t);
  }

  function tokenEm(x, y) {
    return tokensDoMapa().reverse().find(t => t.x === x && t.y === y && (visivel(x, y) || meu(t)));
  }

  function centralizar() {
    const w = canvas.clientWidth, h = canvas.clientHeight;
    if (!w || !h) return;
    vista.z = Math.max(0.4, Math.min(1.5, Math.min(w / (mapa.largura * CASA), h / (mapa.altura * CASA)) * 0.95));
    vista.ox = (w - mapa.largura * CASA * vista.z) / 2;
    vista.oy = (h - mapa.altura * CASA * vista.z) / 2;
    mapaCentrado = mapa.id;
    tamanho = { width: w, height: h };
  }

  // ------------------------------------------------------------ desenho

  function desenhar(t) {
    const dpr = window.devicePixelRatio || 1;
    const w = canvas.clientWidth, h = canvas.clientHeight;
    if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }
    g.setTransform(dpr, 0, 0, dpr, 0, 0);
    g.fillStyle = '#0f1012';
    g.fillRect(0, 0, w, h);
    if (!mapa) return;
    if (mapaCentrado !== mapa.id) centralizar();
    const L = mapa.largura, A = mapa.altura;
    const s = CASA * vista.z;
    const x0 = Math.max(0, Math.floor(-vista.ox / s)), x1 = Math.min(L - 1, Math.floor((w - vista.ox) / s));
    const y0 = Math.max(0, Math.floor(-vista.oy / s)), y1 = Math.min(A - 1, Math.floor((h - vista.oy) / s));
    const mestre = ehMestre();

    g.save();
    g.translate(vista.ox, vista.oy);
    g.scale(vista.z, vista.z);

    if (mestre) {
      g.strokeStyle = alfa('fuligem', .25);
      g.lineWidth = 1 / vista.z;
      g.strokeRect(0, 0, L * CASA, A * CASA);
    }
    for (let y = y0; y <= y1; y++) {
      for (let x = x0; x <= x1; x++) {
        const i = y * L + x;
        if (!mestre && !dec.rev[i]) continue;
        desenharCasa(x, y, dec.cel[i], dec.piso[i]);
      }
    }
    // Paredes: borda de giz só onde encosta em algo que não é parede.
    g.lineCap = 'square';
    for (const [largura, cor] of [[5, 'rgba(0, 0, 0, .35)'], [2, alfa('giz', .7)]]) {
      g.strokeStyle = cor;
      g.lineWidth = largura;
      g.beginPath();
      for (let y = y0; y <= y1; y++) {
        for (let x = x0; x <= x1; x++) {
          const i = y * L + x;
          if (dec.cel[i] !== COD.PAREDE || (!mestre && !dec.rev[i])) continue;
          const naoParede = (nx, ny) => nx < 0 || ny < 0 || nx >= L || ny >= A || dec.cel[ny * L + nx] !== COD.PAREDE;
          const px = x * CASA, py = y * CASA;
          if (naoParede(x, y - 1)) { g.moveTo(px, py); g.lineTo(px + CASA, py); }
          if (naoParede(x, y + 1)) { g.moveTo(px, py + CASA); g.lineTo(px + CASA, py + CASA); }
          if (naoParede(x - 1, y)) { g.moveTo(px, py); g.lineTo(px, py + CASA); }
          if (naoParede(x + 1, y)) { g.moveTo(px + CASA, py); g.lineTo(px + CASA, py + CASA); }
        }
      }
      g.stroke();
    }
    // Névoa do ponto de vista do mestre: o que os jogadores não veem fica escurecido.
    if (mestre) {
      g.fillStyle = 'rgba(0, 0, 0, .5)';
      for (let y = y0; y <= y1; y++) {
        for (let x = x0; x <= x1; x++) {
          if (!dec.rev[y * L + x]) g.fillRect(x * CASA, y * CASA, CASA, CASA);
        }
      }
    }
    g.font = `700 11px ${FONTE}`;
    g.textAlign = 'center';
    g.textBaseline = 'middle';
    for (const r of mapa.rotulos) {
      if (!visivel(r.x, r.y)) continue;
      const tx = (r.x + 0.5) * CASA, ty = (r.y + 0.5) * CASA;
      const largura = g.measureText(r.texto).width + 8;
      g.fillStyle = alfa('concreto', .85);
      g.fillRect(tx - largura / 2, ty - 8, largura, 16);
      g.fillStyle = cor('sodio');
      g.fillText(r.texto, tx, ty);
    }
    if (ferramenta && ferramenta.desenhar) ferramenta.desenhar(g);
    desenharTokens(t);
    g.restore();
    if (regua) desenharRegua();
  }

  function desenharCasa(x, y, c, piso) {
    const px = x * CASA, py = y * CASA;
    if (c === COD.VAZIO) return;
    g.fillStyle = c === COD.PAREDE ? '#3a3e45' : TONS_PISO[piso] || TONS_PISO[0];
    g.fillRect(px, py, CASA, CASA);
    if (c !== COD.PAREDE) {
      g.strokeStyle = 'rgba(0, 0, 0, .22)';
      g.lineWidth = 1;
      g.strokeRect(px + 0.5, py + 0.5, CASA - 1, CASA - 1);
    }
    if (c === COD.MEIA) {
      g.save();
      g.setLineDash([4, 3]);
      g.strokeStyle = alfa('giz', .75);
      g.lineWidth = 2;
      g.strokeRect(px + 6, py + 6, CASA - 12, CASA - 12);
      g.restore();
    } else if (c === COD.TOTAL) {
      g.fillStyle = alfa('giz', .18);
      g.fillRect(px + 5, py + 5, CASA - 10, CASA - 10);
      g.strokeStyle = alfa('giz', .85);
      g.lineWidth = 2;
      g.strokeRect(px + 5, py + 5, CASA - 10, CASA - 10);
    } else if (c === COD.PORTA || c === COD.ABERTA) {
      const L = mapa.largura;
      const parede = (nx, ny) => dentro(nx, ny) && dec.cel[ny * L + nx] === COD.PAREDE;
      const horizontal = parede(x - 1, y) || parede(x + 1, y);
      g.fillStyle = cor('sodio');
      g.strokeStyle = cor('sodio');
      g.lineWidth = 2;
      if (c === COD.PORTA) {
        if (horizontal) g.fillRect(px + 2, py + CASA / 2 - 4, CASA - 4, 8);
        else g.fillRect(px + CASA / 2 - 4, py + 2, 8, CASA - 4);
      } else {
        // Porta aberta: a folha girada encostada num canto.
        g.beginPath();
        if (horizontal) { g.moveTo(px + 3, py + CASA / 2); g.lineTo(px + 3, py + 3); }
        else { g.moveTo(px + CASA / 2, py + 3); g.lineTo(px + CASA - 3, py + 3); }
        g.stroke();
        g.globalAlpha = 0.35;
        if (horizontal) g.strokeRect(px + 2, py + CASA / 2 - 4, CASA - 4, 8);
        else g.strokeRect(px + CASA / 2 - 4, py + 2, 8, CASA - 4);
        g.globalAlpha = 1;
      }
    } else if (c === COD.PERIGO) {
      g.save();
      g.beginPath();
      g.rect(px, py, CASA, CASA);
      g.clip();
      g.strokeStyle = alfa('sangue', .5);
      g.lineWidth = 4;
      g.beginPath();
      for (let k = -CASA; k < CASA * 2; k += 10) { g.moveTo(px + k, py); g.lineTo(px + k + CASA, py + CASA); }
      g.stroke();
      g.restore();
    }
  }

  function desenharTokens(t) {
    const daVez = v.iniciativa.ordem.length ? v.iniciativa.ordem[v.iniciativa.indice] : null;
    const raio = CASA * 0.4;
    g.font = `700 14px ${FONTE}`;
    for (const tk of tokensDoMapa()) {
      if (!visivel(tk.x, tk.y) && !meu(tk)) continue;
      const cx = (tk.x + 0.5) * CASA, cy = (tk.y + 0.5) * CASA;
      const est = estadoToken(v, tk);
      g.globalAlpha = est.caido ? 0.55 : tk.oculto ? 0.4 : 1;
      if (tk.id === daVez) {
        const pulso = semMovimento.matches ? 0 : Math.sin(t / 220) * 2;
        g.strokeStyle = cor('sodio');
        g.lineWidth = 2;
        g.beginPath();
        g.arc(cx, cy, CASA * 0.5 + pulso, 0, Math.PI * 2);
        g.stroke();
      }
      g.fillStyle = cor('reboco');
      g.beginPath();
      g.arc(cx, cy, raio, 0, Math.PI * 2);
      g.fill();
      g.save();
      if (tk.oculto) g.setLineDash([3, 3]);
      g.strokeStyle = tk.cor;
      g.lineWidth = 2.5;
      g.stroke();
      g.restore();
      // Anel de ferimento.
      g.strokeStyle = 'rgba(255, 255, 255, .08)';
      g.lineWidth = 3;
      g.beginPath();
      g.arc(cx, cy, raio + 3, 0, Math.PI * 2);
      g.stroke();
      if (est.fracao > 0) {
        g.strokeStyle = corFerimento(est.fracao);
        g.beginPath();
        g.arc(cx, cy, raio + 3, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * Math.min(1, est.fracao));
        g.stroke();
      }
      const img = retrato(tk.retrato);
      if (img) {
        g.save();
        g.beginPath();
        g.arc(cx, cy, raio - 1, 0, Math.PI * 2);
        g.clip();
        g.imageSmoothingEnabled = false;
        if (est.caido) g.filter = 'grayscale(1)';
        g.drawImage(img, cx - raio, cy - raio, raio * 2, raio * 2);
        g.restore();
      } else {
        g.fillStyle = tk.cor;
        g.fillText((est.nome || '?').trim().charAt(0).toUpperCase() || '?', cx, cy + 1);
      }
      const tracos = tracosNivel(est.nivel);
      if (tracos) {
        // Selo de nível: placa de reboco no canto inferior direito com 1 a 3 traços de sódio.
        const sx = cx + raio * 0.55, sy = cy + raio * 0.55, larg = 4 + tracos * 3;
        g.fillStyle = cor('reboco');
        g.fillRect(sx - 1, sy - 1, larg, 8);
        g.fillStyle = cor('sodio');
        for (let i = 0; i < tracos; i++) g.fillRect(sx + 1 + i * 3, sy + 1, 2, 4);
      }
      if (est.caido) {
        g.strokeStyle = cor('sangue');
        g.lineWidth = 2.5;
        g.beginPath();
        g.moveTo(cx - raio * 0.6, cy - raio * 0.6); g.lineTo(cx + raio * 0.6, cy + raio * 0.6);
        g.moveTo(cx + raio * 0.6, cy - raio * 0.6); g.lineTo(cx - raio * 0.6, cy + raio * 0.6);
        g.stroke();
      }
      g.globalAlpha = 1;
    }
  }

  function desenharRegua() {
    const s = CASA * vista.z;
    const ax = vista.ox + (regua.x0 + 0.5) * s, ay = vista.oy + (regua.y0 + 0.5) * s;
    const bx = vista.ox + (regua.x1 + 0.5) * s, by = vista.oy + (regua.y1 + 0.5) * s;
    g.save();
    g.setLineDash([6, 4]);
    g.strokeStyle = cor('sodio');
    g.lineWidth = 2;
    g.beginPath();
    g.moveTo(ax, ay);
    g.lineTo(bx, by);
    g.stroke();
    g.setLineDash([]);
    g.fillStyle = cor('sodio');
    g.beginPath();
    g.arc(bx, by, 4, 0, Math.PI * 2);
    g.fill();
    const texto = textoRegua();
    g.font = `700 13px ${FONTE}`;
    const largura = g.measureText(texto).width + 14;
    const lx = Math.min(canvas.clientWidth - largura - 4, bx + 12), ly = Math.max(4, by - 30);
    g.fillStyle = alfa('concreto', .94);
    g.fillRect(lx, ly, largura, 22);
    g.strokeStyle = cor('sodio');
    g.lineWidth = 1;
    g.strokeRect(lx + 0.5, ly + 0.5, largura - 1, 21);
    g.fillStyle = cor('giz');
    g.textAlign = 'left';
    g.textBaseline = 'middle';
    g.fillText(texto, lx + 7, ly + 11);
    g.restore();
  }

  function medir() {
    const l = linhaDeTiro(mapa, dec, regua.x0, regua.y0, regua.x1, regua.y1);
    return { ...l, faixa: faixaPorDistancia(l.casas) };
  }

  function textoRegua() {
    const m = medir();
    const partes = [`${m.casas} ${m.casas === 1 ? 'casa' : 'casas'}`, m.faixa.nome];
    if (m.cobertura !== 'nenhuma') partes.push(`${m.cobertura} cobertura`);
    if (m.bloqueada) partes.push('sem linha de visão');
    return partes.join(' · ');
  }
  api.textoRegua = () => (regua ? textoRegua() : '');

  // ------------------------------------------------------------ ataque sugerido pela régua

  async function sugerirAtaque(alvoToken) {
    limpar(camadaPopover);
    const minha = v.fichas.find(f => f.donoId === v.eu.id);
    if (!minha || ehMestre() || alvoToken.tipo !== 'npc') return;
    const m = medir();
    if (m.bloqueada) return;
    const cat = await catalogo();
    const dif = m.faixa.dif + (m.cobertura === 'total' ? 2 : m.cobertura === 'meia' ? 1 : 0);
    const armas = Object.keys(minha.derivados.poolsArmas).map(id => cat.armas.find(a => a.id === id))
      .filter(a => a && a.alcance !== 'corpo');
    if (!armas.length) return;
    const s = CASA * vista.z;
    const caixa = el('div', { class: 'popover ataque', role: 'dialog', 'aria-label': 'Atacar',
      style: { left: `${vista.ox + (regua.x1 + 1) * s + 6}px`, top: `${vista.oy + regua.y1 * s}px` } },
      el('p', {}, estadoToken(v, alvoToken).nome),
      ...armas.map(a => el('button', { class: 'botao fino', type: 'button', onclick: () => {
        limpar(camadaPopover);
        acao({ tipo: 'rolar.arma', fichaId: minha.id, armaId: a.id, dificuldade: dif });
      } }, `Atacar com ${a.nome} (dif ${dif})`)),
      el('button', { class: 'botao fino', type: 'button', onclick: () => limpar(camadaPopover) }, 'Cancelar'));
    camadaPopover.append(caixa);
    // Se não couber à direita do alvo, abre à esquerda; nunca sai da área do mapa.
    const esquerda = vista.ox + regua.x1 * s - caixa.offsetWidth - 6;
    if (caixa.offsetLeft + caixa.offsetWidth > tela.clientWidth - 4) caixa.style.left = `${Math.max(4, esquerda)}px`;
    caixa.style.top = `${Math.max(4, Math.min(tela.clientHeight - caixa.offsetHeight - 4, caixa.offsetTop))}px`;
    caixa.querySelector('button').focus();
  }

  // ------------------------------------------------------------ entrada

  canvas.addEventListener('contextmenu', ev => ev.preventDefault());
  canvas.addEventListener('pointerdown', ev => {
    if (!mapa) return;
    canvas.focus();
    limpar(camadaPopover);
    const c = casaEm(ev);
    try { canvas.setPointerCapture(ev.pointerId); } catch { /* evento sintético */ }
    if (ev.button === 1 || (ev.button === 0 && espaco)) {
      arrasto = { tipo: 'pan', sx: ev.clientX, sy: ev.clientY, ox: vista.ox, oy: vista.oy };
      ev.preventDefault();
      return;
    }
    if (ev.button === 2) {
      regua = { x0: c.x, y0: c.y, x1: c.x, y1: c.y };
      arrasto = { tipo: 'regua' };
      redesenhar();
      return;
    }
    if (ev.button !== 0) return;
    regua = null;
    if (colocando && dentro(c.x, c.y)) {
      const pedido = colocando;
      if (!pedido.repetir) { colocando = null; canvas.classList.toggle('pintando', !!ferramenta); }
      acao({ tipo: 'token.criar', mapaId: mapa.id, x: c.x, y: c.y, ...pedido.dados });
      return;
    }
    const tk = dentro(c.x, c.y) ? tokenEm(c.x, c.y) : null;
    if (tk && meu(tk) && (!ferramenta || ferramenta.moverTokens)) {
      arrasto = { tipo: 'token', token: tk, x: tk.x, y: tk.y };
      return;
    }
    if (ferramenta) {
      arrasto = { tipo: 'ferramenta' };
      ferramenta.inicio(c.x, c.y);
      redesenhar();
      return;
    }
    arrasto = { tipo: 'pan', sx: ev.clientX, sy: ev.clientY, ox: vista.ox, oy: vista.oy };
  });

  canvas.addEventListener('pointermove', ev => {
    if (!arrasto) return;
    const c = casaEm(ev);
    if (arrasto.tipo === 'pan') {
      vista.ox = arrasto.ox + ev.clientX - arrasto.sx;
      vista.oy = arrasto.oy + ev.clientY - arrasto.sy;
    } else if (arrasto.tipo === 'regua') {
      regua.x1 = Math.max(0, Math.min(mapa.largura - 1, c.x));
      regua.y1 = Math.max(0, Math.min(mapa.altura - 1, c.y));
    } else if (arrasto.tipo === 'token') {
      if (dentro(c.x, c.y)) previa = { tokenId: arrasto.token.id, x: c.x, y: c.y };
    } else if (arrasto.tipo === 'ferramenta') {
      ferramenta.mover(c.x, c.y);
    }
    redesenhar();
  });

  const soltar = async () => {
    const a = arrasto;
    arrasto = null;
    if (!a) return;
    if (a.tipo === 'ferramenta' && ferramenta) ferramenta.fim();
    if (a.tipo === 'regua') {
      const alvoToken = tokenEm(regua.x1, regua.y1);
      if (alvoToken && (regua.x0 !== regua.x1 || regua.y0 !== regua.y1)) sugerirAtaque(alvoToken);
    }
    if (a.tipo === 'token' && previa && (previa.x !== a.x || previa.y !== a.y)) {
      const p = previa;
      const ok = await acao({ tipo: 'token.mover', tokenId: a.token.id, x: p.x, y: p.y });
      if (!ok && previa === p) { previa = null; redesenhar(); }
      return;
    }
    if (a.tipo === 'token') previa = null;
    redesenhar();
  };
  canvas.addEventListener('pointerup', soltar);
  canvas.addEventListener('pointercancel', soltar);

  canvas.addEventListener('dblclick', ev => {
    const c = casaEm(ev);
    if (!dentro(c.x, c.y) || ferramenta) return;
    const cod = dec.cel[c.y * mapa.largura + c.x];
    if (cod === COD.PORTA || cod === COD.ABERTA) acao({ tipo: 'porta.alternar', mapaId: mapa.id, x: c.x, y: c.y });
  });

  canvas.addEventListener('wheel', ev => {
    if (!mapa) return;
    ev.preventDefault();
    const r = canvas.getBoundingClientRect();
    const mx = ev.clientX - r.left, my = ev.clientY - r.top;
    const z = Math.max(0.3, Math.min(3, vista.z * (ev.deltaY < 0 ? 1.15 : 1 / 1.15)));
    vista.ox = mx - (mx - vista.ox) * (z / vista.z);
    vista.oy = my - (my - vista.oy) * (z / vista.z);
    vista.z = z;
    redesenhar();
  }, { passive: false });

  canvas.addEventListener('keydown', ev => {
    if (ev.key === ' ') { espaco = true; ev.preventDefault(); }
    if (ev.key === 'Escape') { regua = null; colocando = null; limpar(camadaPopover); canvas.classList.toggle('pintando', !!ferramenta); redesenhar(); }
    if ((ev.ctrlKey || ev.metaKey) && ev.key.toLowerCase() === 'z' && ehMestre() && mapa) {
      ev.preventDefault();
      acao({ tipo: 'mapa.desfazer', mapaId: mapa.id });
    }
  });
  canvas.addEventListener('keyup', ev => { if (ev.key === ' ') espaco = false; });
  // Quando a área muda de tamanho, o mapa mantém o mesmo centro em vez de pular.
  new ResizeObserver(() => {
    const r = canvas.getBoundingClientRect();
    if (tamanho && mapaCentrado) {
      vista.ox += (r.width - tamanho.width) / 2;
      vista.oy += (r.height - tamanho.height) / 2;
    }
    tamanho = { width: r.width, height: r.height };
    redesenhar();
  }).observe(tela);
  /** Centro de uma casa em coordenadas da janela (ajuda a testar). */
  api.casaNaTela = (x, y) => {
    if (mapa && mapaCentrado !== mapa.id) centralizar();
    const r = canvas.getBoundingClientRect();
    const s = CASA * vista.z;
    return { x: r.left + vista.ox + (x + 0.5) * s, y: r.top + vista.oy + (y + 0.5) * s };
  };
  /** Casa no meio da área visível (onde o bestiário põe NPCs). */
  api.centro = () => {
    if (!mapa) return null;
    if (mapaCentrado !== mapa.id) centralizar();
    const s = CASA * vista.z;
    const x = Math.floor((canvas.clientWidth / 2 - vista.ox) / s), y = Math.floor((canvas.clientHeight / 2 - vista.oy) / s);
    return { x: Math.max(0, Math.min(mapa.largura - 1, x)), y: Math.max(0, Math.min(mapa.altura - 1, y)) };
  };
  canvas.mapa = api;

  // ------------------------------------------------------------ estado

  assinar(nova => {
    v = nova;
    mapa = v.mapas.find(m => m.id === v.mapaAtivo) || null;
    dec = mapa ? decodificar(mapa) : null;
    if (previa && !arrasto) {
      const t = v.tokens.find(x => x.id === previa.tokenId);
      if (!t || (t.x === previa.x && t.y === previa.y)) previa = null;
    }
    if (ehMestre() && !editorMontado) {
      editorMontado = true;
      montarEditor(barra, api);
    }
    if (!ehMestre()) desenharBarraJogador();
    vazio.hidden = !!mapa;
    vazio.textContent = ehMestre() ? 'Nenhum mapa aberto. Crie um ou abra um exemplo na barra acima.' : 'O mestre ainda não abriu um mapa.';
    redesenhar();
  });

  function desenharBarraJogador() {
    if (!barraJogador) {
      barraJogador = el('div', { class: 'mapa-dicas' });
      barra.append(barraJogador);
    }
    const minha = v.fichas.find(f => f.donoId === v.eu.id);
    const temToken = mapa && minha && v.tokens.some(t => t.mapaId === mapa.id && t.refId === minha.id);
    limpar(barraJogador).append(...[
      mapa && minha && !temToken ? el('button', { class: 'botao fino primario', type: 'button', onclick: () => {
        api.colocar({ dados: { tipoToken: 'pc', refId: minha.id } });
        toast('Clique numa casa do mapa para pôr seu personagem.');
      } }, 'Pôr meu personagem no mapa') : null,
      el('span', { class: 'dica' }, 'Arraste seu token para andar. Botão direito e arraste: régua. Dois cliques numa porta: abrir ou fechar.')].filter(Boolean));
  }

  return api;
}
