import { el } from './dom.js';

const chaveSessao = codigo => `cromo.sessao.${codigo}`;
let atual = { codigo: null, token: null };
let catalogoCache = null;

export function sessao(codigo) {
  try { return JSON.parse(localStorage.getItem(chaveSessao(codigo))) || null; } catch { return null; }
}

function salvarSessao(codigo, dados) {
  localStorage.setItem(chaveSessao(codigo), JSON.stringify(dados));
  localStorage.setItem('cromo.ultimaMesa', codigo);
  sessionStorage.setItem('cromo.aba', JSON.stringify({ codigo, ...dados }));
}

/** Sessão desta aba (sobrevive ao recarregar); permite dois jogadores no mesmo navegador. */
export function sessaoDaAba() {
  try { return JSON.parse(sessionStorage.getItem('cromo.aba')) || null; } catch { return null; }
}

export function ultimaMesa() {
  return localStorage.getItem('cromo.ultimaMesa');
}

export function sairDaMesa() {
  localStorage.removeItem('cromo.ultimaMesa');
  sessionStorage.removeItem('cromo.aba');
}

export function sessaoAtual() {
  return atual;
}

async function postar(url, corpo) {
  let r;
  try {
    r = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(corpo) });
  } catch {
    throw new Error('Sem conexão com o servidor. Ele está ligado?');
  }
  let dados = {};
  try { dados = await r.json(); } catch { /* corpo vazio */ }
  if (!r.ok) throw new Error(dados.erro || `Erro ${r.status}`);
  return dados;
}

let origemAmigos = location.origin;

/** Quem abriu pelo localhost não pode mandar "localhost" aos amigos: pergunta ao servidor o endereço do Radmin. */
export async function descobrirEnderecoAmigos() {
  if (!['localhost', '127.0.0.1', '[::1]'].includes(location.hostname)) return;
  try {
    const r = await fetch('/api/ping');
    const d = await r.json();
    if (d.endereco) origemAmigos = d.endereco;
  } catch { /* fica o endereço do navegador */ }
}

/** Link da mesa para os amigos. */
export function linkDaMesa(codigo) {
  return `${origemAmigos}/?mesa=${codigo}`;
}

/** Texto pronto para colar no grupo dos amigos. */
export function textoConvite(codigo) {
  return `Bora jogar Cromo & Alma? Entra aqui: ${linkDaMesa(codigo)}`;
}

/** Copia texto; se o navegador não deixar, usa o jeito antigo com um campo escondido. */
export async function copiar(texto) {
  try {
    await navigator.clipboard.writeText(texto);
    return true;
  } catch {
    const t = el('textarea', { readonly: true, style: 'position:fixed;opacity:0' });
    t.value = texto;
    document.body.append(t);
    t.select();
    let ok = false;
    try { ok = document.execCommand('copy'); } catch { ok = false; }
    t.remove();
    return ok;
  }
}

export async function criarMesa(nome, senha, nomeJogador) {
  const r = await postar('/api/mesas', { nome, senhaMestre: senha, nomeJogador });
  salvarSessao(r.codigo, { token: r.token, nome: nomeJogador });
  atual = { codigo: r.codigo, token: r.token };
  return r;
}

export async function entrarMesa(codigo, nome, senha) {
  codigo = codigo.trim().toUpperCase();
  const aba = sessaoDaAba();
  const anterior = aba && aba.codigo === codigo ? aba : sessao(codigo);
  const corpo = { nome: nome || (anterior && anterior.nome) || '' };
  // Só volta como a mesma pessoa se o nome bater (ou se não digitou nome).
  if (anterior && anterior.token && (!nome || nome.trim() === anterior.nome)) corpo.token = anterior.token;
  if (senha) corpo.senhaMestre = senha;
  const r = await postar(`/api/mesas/${encodeURIComponent(codigo)}/entrar`, corpo);
  salvarSessao(r.codigo, { token: r.token, nome: corpo.nome });
  atual = { codigo: r.codigo, token: r.token };
  return r;
}

/** Manda uma ação para a mesa. Devolve true se deu certo; se não, mostra o erro. */
export async function acao(obj) {
  try {
    await postar(`/api/mesas/${encodeURIComponent(atual.codigo)}/acao`, { token: atual.token, acao: obj });
    return true;
  } catch (e) {
    toast(e.message, 'erro');
    return false;
  }
}

/** Abre o tempo real. O navegador reconecta sozinho; se o servidor recusar, tentamos de novo em 3 s. */
export function conectar(codigo, token, aoEstado, aoConexao = () => {}) {
  let fonte = null;
  let parado = false;
  const abrir = () => {
    fonte = new EventSource(`/api/mesas/${encodeURIComponent(codigo)}/eventos?token=${encodeURIComponent(token)}`);
    fonte.onopen = () => aoConexao(true);
    fonte.onmessage = ev => {
      try { aoEstado(JSON.parse(ev.data)); } catch (e) { console.error('visão inválida', e); }
    };
    fonte.onerror = () => {
      aoConexao(false);
      if (fonte.readyState === EventSource.CLOSED && !parado) setTimeout(abrir, 3000);
    };
  };
  abrir();
  const pararPing = iniciarPing();
  return () => { parado = true; pararPing(); if (fonte) fonte.close(); };
}

/** Na nuvem grátis o servidor dorme sem pedidos; com a aba aberta, um ping a cada 5 min o mantém acordado. */
export function iniciarPing(intervalo = 300000) {
  const id = setInterval(() => {
    if (document.visibilityState !== 'hidden') fetch('/api/ping', { cache: 'no-store' }).catch(() => {});
  }, intervalo);
  return () => clearInterval(id);
}

export async function catalogo() {
  if (!catalogoCache) {
    const r = await fetch('/api/catalogo');
    catalogoCache = await r.json();
  }
  return catalogoCache;
}

export function toast(msg, tipo = 'info') {
  const caixa = document.getElementById('toasts');
  const t = el('div', { class: `toast toast-${tipo}`, role: tipo === 'erro' ? 'alert' : 'status' }, msg);
  caixa.append(t);
  setTimeout(() => t.remove(), tipo === 'erro' ? 5000 : 3000);
}
