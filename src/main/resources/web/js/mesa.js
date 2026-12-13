import { el, limpar } from './dom.js';
import { conectar, sessaoAtual, sairDaMesa, toast, textoConvite, copiar } from './api.js';
import { definir, assinar } from './estado.js';
import { montarChat } from './chat.js';

let desconectar = null;

/** Abas do painel direito. Outras partes do cliente se registram aqui. */
const abas = [];
export function registrarAba(id, rotulo, montar, soMestre = false) {
  abas.push({ id, rotulo, montar, soMestre });
}

/** Abre uma aba do painel direito (o livro usa para seguir links). */
let selecionarAba = null;
export function mostrarAba(id) {
  if (selecionarAba) selecionarAba(id);
}

/** Painéis das colunas da esquerda ("iniciativa") e do centro ("mapa"). */
const paineisColuna = {};
export function registrarPainel(coluna, montar) {
  paineisColuna[coluna] = montar;
}

export function abrirMesa(raiz, entrada) {
  if (desconectar) desconectar();
  document.body.classList.add('na-mesa');
  limpar(raiz);
  const { codigo, token } = sessaoAtual();

  const status = el('span', { class: 'conexao', title: 'Conexão em tempo real' }, 'conectando…');
  const nomeMesa = el('span', { class: 'mesa-nome' }, '');
  const grupo = el('span', { class: 'grupo' });
  const botaoCodigo = el('button', { class: 'botao fino codigo', type: 'button', title: 'Copiar o link da mesa' }, codigo);
  botaoCodigo.addEventListener('click', async () => {
    const link = `${location.origin}/?mesa=${codigo}`;
    try { await navigator.clipboard.writeText(link); toast('Link da mesa copiado.'); }
    catch { toast(`Código: ${codigo}`); }
  });
  const botaoSair = el('button', { class: 'botao fino', type: 'button' }, 'Sair da mesa');
  botaoSair.addEventListener('click', () => {
    sairDaMesa();
    if (desconectar) desconectar();
    location.href = '/';
  });
  const botaoConvidar = el('button', { class: 'botao fino primario', type: 'button', hidden: true,
    title: 'Copia um convite com o link da mesa para colar no grupo' }, 'Convidar');
  botaoConvidar.addEventListener('click', async () => {
    toast(await copiar(textoConvite(codigo)) ? 'Convite copiado' : `Código da mesa: ${codigo}`);
  });
  const quem = el('span', { class: 'quem' });

  const topo = el('header', { class: 'mesa-topo' },
    el('span', { class: 'logo pequeno', 'data-texto': 'C&A' }, 'C&A'), nomeMesa, botaoCodigo, botaoConvidar, grupo,
    el('span', { class: 'espaco' }), quem, status, botaoSair);

  const esquerda = el('aside', { class: 'col-esquerda painel', id: 'col-iniciativa', 'aria-label': 'Iniciativa' },
    el('h2', {}, 'Iniciativa'), el('p', { class: 'vazio' }, 'Sem combate agora.'));
  const centro = el('section', { class: 'col-centro painel faixa-sodio', id: 'col-mapa', 'aria-label': 'Mapa' },
    el('p', { class: 'vazio' }, 'Nenhum mapa aberto.'));

  const listaAbas = el('div', { class: 'abas', role: 'tablist' });
  const conteudo = el('div', { class: 'abas-conteudo' });
  const faixa = el('div', { class: 'faixa-topo' });
  const direita = el('section', { class: 'col-direita painel' }, faixa, listaAbas, conteudo);

  // No celular (abaixo de 760 px) só uma coluna aparece por vez; esta barra escolhe qual.
  const mesaEl = el('div', { class: 'mesa', 'data-vista': 'painel' });
  const vistas = el('nav', { class: 'vistas', 'aria-label': 'O que mostrar' });
  for (const [id, rotulo] of [['painel', 'Ficha e chat'], ['mapa', 'Mapa'], ['iniciativa', 'Iniciativa']]) {
    const b = el('button', { class: 'botao fino', type: 'button', 'aria-pressed': String(id === 'painel') }, rotulo);
    b.addEventListener('click', () => {
      mesaEl.dataset.vista = id;
      for (const outro of vistas.children) outro.setAttribute('aria-pressed', String(outro === b));
      window.dispatchEvent(new Event('resize'));
    });
    vistas.append(b);
  }
  mesaEl.append(topo, vistas, esquerda, centro, direita);
  raiz.append(mesaEl);
  if (paineisColuna.iniciativa) paineisColuna.iniciativa(limpar(esquerda));
  if (paineisColuna.mapa) paineisColuna.mapa(limpar(centro));
  if (paineisColuna.relogios) paineisColuna.relogios(faixa);

  const todas = [
    ...abas.filter(a => a.id === 'ficha'),
    { id: 'chat', rotulo: 'Chat', montar: (alvo, avisar) => montarChat(alvo, avisar) },
    ...abas.filter(a => a.id !== 'ficha'),
  ];
  if (!todas.some(a => a.id === 'ficha')) todas.unshift({ id: 'ficha', rotulo: 'Ficha', montar: alvo => alvo.append(el('p', { class: 'vazio' }, 'A ficha chega em breve.')) });
  const botoes = {};
  const paineis = {};
  let ativa = null;
  const selecionar = id => {
    ativa = id;
    for (const [k, b] of Object.entries(botoes)) {
      b.setAttribute('aria-selected', String(k === id));
      b.tabIndex = k === id ? 0 : -1;
      paineis[k].hidden = k !== id;
    }
    const cont = botoes[id].querySelector('.contador');
    cont.textContent = '';
    cont.classList.remove('pisca');
  };
  const avisarNovo = (id, n) => {
    if (ativa === id) return;
    const c = botoes[id].querySelector('.contador');
    c.textContent = String((parseInt(c.textContent || '0', 10) || 0) + n);
    c.classList.add('pisca');
  };
  for (const a of todas) {
    const b = el('button', { class: 'aba', role: 'tab', type: 'button', id: `aba-${a.id}`,
      'aria-controls': `painel-${a.id}`, hidden: a.soMestre }, a.rotulo, el('span', { class: 'contador' }));
    b.addEventListener('click', () => selecionar(a.id));
    b.addEventListener('keydown', ev => {
      if (ev.key !== 'ArrowRight' && ev.key !== 'ArrowLeft') return;
      const visiveis = [...listaAbas.children].filter(x => !x.hidden);
      const i = visiveis.indexOf(b) + (ev.key === 'ArrowRight' ? 1 : -1);
      const alvo = visiveis[(i + visiveis.length) % visiveis.length];
      alvo.click(); alvo.focus();
    });
    const p = el('div', { class: 'aba-painel', role: 'tabpanel', id: `painel-${a.id}`, 'aria-labelledby': `aba-${a.id}` });
    botoes[a.id] = b;
    paineis[a.id] = p;
    listaAbas.append(b);
    conteudo.append(p);
    a.montar(p, n => avisarNovo(a.id, n));
  }
  selecionarAba = id => { if (botoes[id]) selecionar(id); };
  selecionar(entrada && entrada.mestre ? 'chat' : 'ficha');

  assinar(v => {
    document.title = `${v.nome} · Cromo & Alma`;
    nomeMesa.textContent = v.nome;
    quem.textContent = v.eu ? `${v.eu.nome}${v.eu.mestre ? ' (mestre)' : ''}` : '';
    limpar(grupo).append(
      el('span', { class: 'medidor', title: 'Calor: interesse da NCPD (0 a 5)' }, 'Calor ', el('b', { class: 'num' }, v.calor)),
      el('span', { class: 'medidor', title: 'Street Cred do grupo (0 a 10)' }, 'Cred ', el('b', { class: 'num' }, v.credGrupo)));
    for (const a of todas) if (a.soMestre) botoes[a.id].hidden = !(v.eu && v.eu.mestre);
    botaoConvidar.hidden = !(v.eu && v.eu.mestre);
  });

  desconectar = conectar(codigo, token, definir, ok => {
    status.textContent = ok ? 'ao vivo' : 'reconectando…';
    status.classList.toggle('ok', ok);
  });
}
