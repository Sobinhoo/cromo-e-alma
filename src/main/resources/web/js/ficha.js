import { el, limpar } from './dom.js';
import { acao, catalogo, toast } from './api.js';
import { assinar, obter } from './estado.js';
import { registrarAba } from './mesa.js';
import { abrirAssistente } from './criacao.js';
import { renderMarkdown } from './markdown.js';

registrarAba('ficha', 'Ficha', montarAbaFicha);

// Espelho da regra do servidor, só para mostrar a dificuldade antes de rolar.
const FAIXAS = { curta: 1, media: 2, longa: 3, extrema: 4 };
const COBERTURAS = { nenhuma: 0, meia: 1, total: 2 };
const NOMES_FAIXA = { curta: 'Curta (até 6)', media: 'Média (até 15)', longa: 'Longa (até 30)', extrema: 'Extrema' };
const NIVEIS = ['Arranhado', 'Ferido', 'Grave', 'Crítico', 'Morrendo'];
const custoXp = (tipo, novo) => tipo === 'pericia' ? novo * 2 : tipo === 'atributo' ? novo * 5 : 4;

let subAba = 'principal';
/** fichaId -> { ice, relogioId } escolhidos na aba Netrunning. */
const escolhaNet = new Map();

function montarAbaFicha(alvo, avisar = () => {}) {
  avisarAba = avisar;
  const seletor = el('div', { class: 'ficha-seletor' });
  const corpo = el('div', { class: 'ficha' });
  alvo.append(seletor, corpo);
  let escolhida = null;
  let adiado = false;

  const desenhar = async v => {
    const cat = await catalogo();
    const eu = v.eu;
    if (!eu) return;
    const visiveis = eu.mestre ? v.fichas : v.fichas.filter(f => f.donoId === eu.id);
    if (!visiveis.some(f => f.id === escolhida)) {
      const minha = v.fichas.find(f => f.donoId === eu.id);
      escolhida = minha ? minha.id : (visiveis[0] && visiveis[0].id) || null;
    }
    limpar(seletor);
    if (eu.mestre) {
      const sel = el('select', { 'aria-label': 'Escolher ficha' },
        visiveis.map(f => el('option', { value: f.id, selected: f.id === escolhida }, `${f.nome || 'Sem nome'}${dono(v, f)}`)));
      sel.addEventListener('change', () => { escolhida = sel.value; desenhar(obter()); });
      seletor.append(sel, el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'ficha.criar' }) }, 'Nova ficha (NPC)'));
      const atual = v.fichas.find(x => x.id === escolhida);
      if (atual) seletor.append(passarFicha(v, atual));
    }
    const f = v.fichas.find(x => x.id === escolhida);
    limpar(corpo);
    if (!f) {
      corpo.append(el('div', { class: 'ficha-vazia' },
        el('p', {}, 'Você ainda não tem personagem.'),
        el('button', { class: 'botao primario', type: 'button', onclick: async () => {
          if (await acao({ tipo: 'ficha.criar' })) setTimeout(() => {
            const nova = obter().fichas.find(x => x.donoId === eu.id);
            if (nova) abrirAssistente(nova.id);
          }, 300);
        } }, 'Criar personagem')));
      return;
    }
    renderFicha(corpo, f, cat, eu.mestre || f.donoId === eu.id);
  };

  // Não redesenha enquanto alguém digita dentro da ficha; redesenha ao sair do campo.
  assinar(v => {
    conferirShards(v);
    const foco = document.activeElement;
    if (corpo.contains(foco) && foco.matches('input, textarea, select')) { adiado = true; return; }
    desenhar(v);
  });
  corpo.addEventListener('focusout', () => setTimeout(() => {
    if (adiado && !corpo.contains(document.activeElement)) { adiado = false; desenhar(obter()); }
  }, 450));
}

/** Mestre: passa a ficha para outro jogador (quem trocou de navegador entra como jogador novo). */
function passarFicha(v, f) {
  const temFicha = id => v.fichas.some(x => x.donoId === id && x.id !== f.id);
  const opcoes = v.jogadores.map(j => el('option', { value: j.id, selected: j.id === f.donoId, disabled: !j.mestre && temFicha(j.id) },
    j.mestre ? `${j.nome} (mestre: vira NPC)` : `${j.nome}${j.id === f.donoId ? ' (dono atual)' : temFicha(j.id) ? ' (já tem ficha)' : ''}`));
  const sel = el('select', { 'aria-label': 'Dono da ficha' }, opcoes);
  return el('label', { class: 'passar-ficha' }, 'Passar para ', sel,
    el('button', { class: 'botao fino', type: 'button', onclick: () => {
      if (sel.value !== f.donoId) acao({ tipo: 'ficha.transferir', fichaId: f.id, jogadorId: sel.value });
    } }, 'Passar'));
}

function dono(v, f) {
  const j = v.jogadores.find(x => x.id === f.donoId);
  return j && !j.mestre ? ` (${j.nome})` : '';
}

// ---------------------------------------------------------------- Retrato

let indiceRetratos = null;
/** Lista de retratos (web/img/retratos/indice.json), pedida uma vez. */
function carregarRetratos() {
  if (!indiceRetratos) {
    indiceRetratos = fetch('/img/retratos/indice.json').then(r => (r.ok ? r.json() : [])).catch(() => []);
  }
  return indiceRetratos;
}

/** O retrato que a ficha mostra: o escolhido, senão o do arquétipo (mesma regra do servidor). */
function retratoDaFicha(f, lista) {
  if (f.retrato && lista.some(r => r.id === f.retrato)) return f.retrato;
  const arq = 'arquetipo-' + (f.arquetipo || '');
  return lista.some(r => r.id === arq) ? arq : '';
}

function cabecaRetrato(f, editavel) {
  const img = el('img', { class: 'retrato-ficha', alt: '', width: 64, height: 64, hidden: true });
  const caixa = editavel
    ? el('button', { class: 'retrato-botao', type: 'button', title: 'Trocar o retrato', 'aria-label': 'Trocar o retrato',
        onclick: () => abrirGaleria(f) }, img, el('span', { class: 'retrato-vazio' }, 'Retrato'))
    : el('span', { class: 'retrato-botao' }, img);
  carregarRetratos().then(lista => {
    const id = retratoDaFicha(f, lista);
    if (!id) return;
    img.src = `/img/retratos/${id}.png`;
    img.hidden = false;
    caixa.querySelector('.retrato-vazio')?.remove();
  });
  return caixa;
}

async function abrirGaleria(f) {
  const lista = await carregarRetratos();
  const atual = retratoDaFicha(f, lista);
  const ordem = ['arquetipo', 'extra', 'faccao'];
  const titulos = { arquetipo: 'Arquétipos', extra: 'Gente da rua', faccao: 'Facções' };
  const dlg = el('dialog', { class: 'painel galeria', 'aria-label': 'Escolher retrato' });
  const fechar = () => { dlg.close(); dlg.remove(); };
  dlg.append(el('header', { class: 'linha-titulo' }, el('h2', {}, 'Escolher retrato'), el('span', { class: 'espaco' }),
    el('button', { class: 'botao fino', type: 'button', onclick: fechar }, 'Fechar')));
  for (const grupo of ordem) {
    const itens = lista.filter(r => r.grupo === grupo);
    if (!itens.length) continue;
    dlg.append(el('h3', {}, titulos[grupo]), el('div', { class: 'galeria-grade' }, itens.map(r =>
      el('button', { type: 'button', class: 'galeria-item', 'aria-pressed': String(r.id === atual), title: r.nome,
        onclick: () => { salvar(f.id, { retrato: r.id }); toast(`Retrato: ${r.nome}`); fechar(); } },
        el('img', { src: `/img/retratos/${r.id}.png`, alt: '', width: 64, height: 64, loading: 'lazy' }),
        el('span', {}, r.nome)))));
  }
  dlg.addEventListener('close', () => dlg.remove());
  document.body.append(dlg);
  dlg.showModal();
}

/** Salva campos da ficha 400 ms depois da última mudança. */
const salvadores = new Map();
function salvar(fichaId, parcial) {
  let s = salvadores.get(fichaId);
  if (!s) { s = { pend: {}, t: null }; salvadores.set(fichaId, s); }
  for (const [k, val] of Object.entries(parcial)) {
    if (val && typeof val === 'object' && !Array.isArray(val)) s.pend[k] = { ...(s.pend[k] || {}), ...val };
    else s.pend[k] = val;
  }
  clearTimeout(s.t);
  s.t = setTimeout(() => {
    const ficha = s.pend;
    s.pend = {};
    acao({ tipo: 'ficha.atualizar', fichaId, ficha });
  }, 400);
}

export function renderFicha(container, f, cat, editavel) {
  const d = f.derivados;
  const abas = [
    ['principal', 'Principal', () => principal(f, d, cat, editavel)],
    ['ciberware', 'Ciberware', () => ciberware(f, d, cat, editavel)],
    ['equipamento', 'Equipamento', () => equipamento(f, d, cat, editavel)],
    ['net', 'Netrunning', () => netrunning(f, d, cat, editavel)],
    ['ancoras', 'Âncoras', () => ancoras(f, d, editavel)],
    ['notas', 'Notas', () => notas(f, editavel)],
    ['arquivos', 'Shards e BD', () => arquivos(f, editavel)],
  ];
  const corpo = el('div', { class: 'ficha-corpo' });
  const barra = el('div', { class: 'sub-abas', role: 'tablist' }, abas.map(([id, rotulo]) =>
    el('button', { type: 'button', role: 'tab', class: 'sub-aba', 'aria-selected': String(id === subAba),
      onclick: () => { subAba = id; renderFicha(container, f, cat, editavel); } }, rotulo,
      id === 'arquivos' && naoLidos().length ? el('span', { class: 'contador pisca' }, String(naoLidos().length)) : null)));
  const cabeca = el('header', { class: 'ficha-cabeca' },
    cabecaRetrato(f, editavel),
    editavel ? el('input', { class: 'ficha-nome', value: f.nome, maxlength: 60, 'aria-label': 'Nome do personagem',
      oninput: e => salvar(f.id, { nome: e.target.value }) }) : el('h2', { class: 'ficha-nome' }, f.nome),
    el('p', { class: 'ficha-sub' }, [
      cat.origens.find(o => o.id === f.origem)?.nome, cat.arquetipos.find(a => a.id === f.arquetipo)?.nome,
      d.nivelNome, d.faixaNome].filter(Boolean).join(' / ')));
  const avisos = [];
  if (f.morto) avisos.push(el('p', { class: 'alerta morto' }, '☠ Este personagem morreu.'));
  else if (f.turnosMorrendo > 0) avisos.push(el('p', { class: 'alerta' }, `⚠ Morrendo há ${f.turnosMorrendo} turno(s). Role Morrendo a cada turno ou alguém precisa estabilizar.`));
  if (d.errosCriacao.length && editavel) {
    avisos.push(el('div', { class: 'alerta criacao' },
      el('p', {}, 'Ficha incompleta: ', d.errosCriacao[0], d.errosCriacao.length > 1 ? ` (e mais ${d.errosCriacao.length - 1})` : ''),
      el('button', { class: 'botao fino', type: 'button', onclick: () => abrirAssistente(f.id) }, 'Abrir assistente de criação')));
  }
  limpar(container).append(cabeca, ...avisos, barra, corpo);
  const atual = abas.find(a => a[0] === subAba) || abas[0];
  if (atual[0] === 'arquivos') marcarLidos();
  corpo.append(atual[2]());
}

// ---------------------------------------------------------------- Shards e braindance

let avisarAba = () => {};
const avisados = new Set();
const chaveLidos = () => `cromo.shards-lidos.${obter().codigo}`;
function lidos() {
  try { return new Set(JSON.parse(localStorage.getItem(chaveLidos())) || []); } catch { return new Set(); }
}
function naoLidos() {
  const v = obter();
  if (!v || !v.eu || v.eu.mestre) return [];
  const l = lidos();
  return v.shards.filter(s => !l.has(s.id));
}
function marcarLidos() {
  const v = obter();
  if (!v || !v.eu || v.eu.mestre) return;
  localStorage.setItem(chaveLidos(), JSON.stringify(v.shards.map(s => s.id)));
}

/** Avisa uma vez por shard novo: contador piscando na aba Ficha e um aviso na tela. */
function conferirShards(v) {
  if (!v.eu || v.eu.mestre) return;
  const novos = naoLidos().filter(s => !avisados.has(s.id));
  for (const s of novos) avisados.add(s.id);
  if (novos.length) {
    avisarAba(novos.length);
    toast(novos.length === 1 ? `📨 Shard recebido: ${novos[0].titulo}` : `📨 ${novos.length} shards recebidos`);
  }
}

function arquivos(f, ed) {
  const v = obter();
  const l = new Set(naoLidos().map(s => s.id));
  const shards = [...v.shards].sort((a, b) => b.quando - a.quando);
  return el('div', { class: 'arquivos' },
    el('section', {}, el('h3', {}, v.eu.mestre ? 'Shards da mesa' : 'Shards recebidos'),
      shards.length ? shards.map(s => el('details', { class: `shard${l.has(s.id) ? ' novo' : ''}`, open: l.has(s.id) },
        el('summary', {}, s.titulo, l.has(s.id) ? el('span', { class: 'tag' }, 'novo') : null),
        el('div', { class: 'markdown' }, renderMarkdown(s.texto, { deslocarTitulos: 2 }))))
        : el('p', { class: 'vazio' }, 'Nenhum shard ainda. Quando o mestre entregar um, ele aparece aqui.')),
    el('section', {}, el('h3', {}, 'Braindance'),
      el('p', { class: 'dica' }, 'Cada camada é uma rolagem de Investigação. Os acertos revelam as pistas daquela camada, da mais fácil para a mais difícil.'),
      v.cenas.length ? v.cenas.map(c => el('article', { class: 'cena-bd' },
        el('h4', {}, c.titulo),
        c.descricao ? el('p', {}, c.descricao) : null,
        ['Visual', 'Áudio', 'Térmica'].map(k => {
          // O mestre recebe todas as pistas; aqui só aparecem as já achadas.
          const ps = (c.camadas[k] || []).slice(0, (c.reveladas || {})[k] || 0);
          return el('div', { class: 'camada-bd' },
            el('div', { class: 'linha-titulo' }, el('strong', {}, k),
              ed ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'bd.rolar', fichaId: f.id, cenaId: c.id, camada: k }) }, `Rolar ${k}`) : null),
            ps.length ? el('ul', { class: 'lista-simples' }, ps.map(p => el('li', {}, p.texto))) : el('p', { class: 'vazio' }, 'Nada achado ainda.'));
        })))
        : el('p', { class: 'vazio' }, 'Nenhuma gravação de braindance na mesa.')));
}

// ---------------------------------------------------------------- Trauma Team

let ultimoLocal = 'Watson';
/** Onde a equipe está decide se a Trauma Team vem (Dogtown e Badlands: não vem). */
function chamarTrauma(f, cat) {
  const local = el('select', { 'aria-label': 'Onde vocês estão' },
    cat.gigs.distritos.map(d => el('option', { selected: d === ultimoLocal }, d)));
  local.addEventListener('change', () => { ultimoLocal = local.value; });
  return el('div', { class: 'form-inline' },
    el('span', {}, 'Onde vocês estão:'), local,
    el('button', { class: 'botao fino perigo', type: 'button',
      onclick: () => acao({ tipo: 'trauma.chamar', fichaId: f.id, local: local.value }) }, 'Chamar a Trauma Team'));
}

// ---------------------------------------------------------------- Principal

function principal(f, d, cat, ed) {
  const frag = el('div', { class: 'secoes' });
  const atributos = Object.entries(cat.atributos);
  const grade = el('div', { class: 'atributos' });
  for (const [id, nome] of atributos) {
    const v = f.atributos[id];
    const pericias = Object.entries(cat.pericias).filter(([, p]) => p.atributo === id);
    grade.append(el('section', { class: 'atributo' },
      el('h3', {}, el('span', {}, nome), el('span', { class: 'valor num' }, v),
        ed && v < 6 ? botaoXp(f, 'atributo', id, v + 1) : null),
      el('ul', { class: 'pericias' }, pericias.map(([pid, p]) => {
        const nivel = f.pericias[pid] || 0;
        const cromo = d.cromo[pid] || 0;
        return el('li', {},
          el('span', { class: 'p-nome' }, p.nome),
          el('span', { class: 'p-nivel num', title: 'Nível da perícia' }, nivel),
          el('span', { class: 'p-pool num', title: 'Dados que você rola' }, d.pools[pid],
            cromo ? el('span', { class: 'p-cromo', title: `${Math.min(cromo, d.pools[pid])} dado(s) de cromo` }, `+${cromo}◆`) : null),
          ed && nivel < 5 ? botaoXp(f, 'pericia', pid, nivel + 1) : el('span'),
          ed ? botaoRolar(dif => acao({ tipo: 'rolar.pericia', fichaId: f.id, pericia: pid, dificuldade: dif }), p.nome) : null);
      }))));
  }
  frag.append(grade);

  // Ferimentos
  const trilha = el('div', { class: 'trilha-ferimentos', 'aria-label': `Ferimentos: ${f.ferimentos} de ${d.totalCaixas}` });
  NIVEIS.forEach((nome, i) => {
    const linha = el('div', { class: `nivel n${i}` }, el('span', { class: 'n-nome' }, nome,
      i >= 1 && i <= 4 ? el('small', {}, ` −${Math.min(i, 3)}`) : null));
    for (let c = 0; c < d.caixasPorNivel; c++) {
      const idx = i * d.caixasPorNivel + c;
      linha.append(el('span', { class: `caixa${idx < f.ferimentos ? ' marcada' : ''}` }));
    }
    trilha.append(linha);
  });
  const controlesDano = ed ? el('div', { class: 'linha-acoes' },
    formDano(f),
    el('button', { class: 'botao fino', type: 'button', disabled: f.ferimentos <= 0,
      onclick: () => salvar(f.id, { ferimentos: Math.max(0, f.ferimentos - 1) }) }, 'Curar 1'),
    f.turnosMorrendo > 0 && !f.morto ? el('button', { class: 'botao fino perigo', type: 'button',
      onclick: () => acao({ tipo: 'morrendo.testar', fichaId: f.id }) }, 'Rolar Morrendo') : null,
    f.turnosMorrendo > 0 && !f.morto ? el('button', { class: 'botao fino', type: 'button',
      onclick: () => acao({ tipo: 'estabilizar', fichaId: f.id }) }, 'Estabilizar') : null) : null;
  frag.append(el('section', { class: 'bloco' },
    el('h3', {}, 'Ferimentos ', el('small', {}, `${d.nivelNome}${d.penalidade ? `, −${d.penalidade} em todos os testes` : ''}`)),
    trilha, controlesDano,
    el('label', { class: 'campo inline' }, el('span', {}, 'Plano da Trauma Team'),
      el('select', { disabled: !ed, onchange: e => salvar(f.id, { planoTrauma: e.target.value }) },
        ['', 'Prata', 'Ouro', 'Platina'].map(p => el('option', { value: p, selected: f.planoTrauma === p }, p || 'Nenhum')))),
    ed && f.planoTrauma ? chamarTrauma(f, cat) : null));

  // Ruído
  const ruido = el('div', { class: 'trilha-ruido', 'aria-label': `Ruído ${d.ruidoEfetivo} de 10, base ${d.ruidoBase}` });
  for (let i = 1; i <= 10; i++) {
    const cls = ['caixa'];
    if (i <= d.ruidoEfetivo) cls.push('marcada');
    if (i <= d.ruidoBase) cls.push('base');
    if (i >= 4) cls.push(i >= 10 ? 'f-surto' : i >= 7 ? 'f-dist' : 'f-est');
    ruido.append(el('span', { class: cls.join(' '), title: String(i) }));
  }
  frag.append(el('section', { class: 'bloco' },
    el('h3', {}, 'Ruído ', el('small', {}, `${d.faixaNome}. Base ${d.ruidoBase} (implantes, cicatrizes e âncoras perdidas)`)),
    ruido,
    ed ? el('div', { class: 'linha-acoes' },
      el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'ruido', fichaId: f.id, n: 1 }) }, '+1 Ruído'),
      el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'ruido', fichaId: f.id, n: -1 }) }, '−1 Ruído'),
      d.ruidoEfetivo >= 10 ? formSurto(f) : null) : null));

  // Recursos
  const pontos = el('span', { class: 'pontos', 'aria-label': `Adrenalina ${d.adrenalinaMax - f.adrenalinaGasta} de ${d.adrenalinaMax}` });
  for (let i = 0; i < d.adrenalinaMax; i++) pontos.append(el('span', { class: `ponto${i < d.adrenalinaMax - f.adrenalinaGasta ? ' cheio' : ''}` }));
  frag.append(el('section', { class: 'bloco recursos' },
    el('h3', {}, 'Adrenalina ', pontos),
    ed ? el('div', { class: 'linha-acoes' },
      el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'adrenalina', fichaId: f.id, uso: 'rerolar' }) }, 'Rerrolar os dados que falharam'),
      el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'adrenalina', fichaId: f.id, uso: 'reduzir' }) }, 'Reduzir o último dano em 2')) : null,
    el('div', { class: 'numeros' },
      numero(f, 'cred', 'Street Cred', ed, 0, 10), numero(f, 'eddies', 'Eddies (€$)', ed, 0, 99999999),
      numero(f, 'xp', 'XP', ed, 0, 9999),
      el('label', { class: 'campo' }, el('span', {}, 'Estilo de vida'),
        el('select', { disabled: !ed, onchange: e => salvar(f.id, { estiloVida: e.target.value }) },
          ['Rua', 'Cápsula', 'Kibble', 'Conapt', 'Corporativo', 'Cobertura'].map(x => el('option', { selected: f.estiloVida === x }, x)))))));

  // Talentos
  frag.append(el('section', { class: 'bloco' }, el('h3', {}, 'Talentos'),
    f.talentos.length ? el('ul', { class: 'lista-simples' }, f.talentos.map(id => {
      const t = cat.talentos.find(x => x.id === id);
      return el('li', {}, el('strong', {}, t ? t.nome : id), t ? ` (${t.tier}): ${t.efeito}` : '');
    })) : el('p', { class: 'vazio' }, 'Nenhum talento.'),
    ed ? formTalento(f, cat) : null));
  frag.append(blocoReputacao(f, cat));
  return frag;
}

// Facções que fazem sentido para reputação (ciberpsicopatas e drones não guardam rancor).
const SEM_REPUTACAO = ['Ciberpsicopatas', 'Drones e Mechs'];

/** Reputação de -3 a +3 por facção. Todo mundo vê; só o mestre muda. */
function blocoReputacao(f, cat) {
  const mestre = obter().eu && obter().eu.mestre;
  const faccoes = [...new Set(cat.ameacas.map(a => a.faccao))].filter(x => !SEM_REPUTACAO.includes(x));
  const mudar = (faccao, delta) => {
    const r = { ...f.reputacao };
    r[faccao] = Math.max(-3, Math.min(3, (r[faccao] || 0) + delta));
    acao({ tipo: 'ficha.atualizar', fichaId: f.id, ficha: { reputacao: r } });
  };
  const sinal = n => (n > 0 ? '+' + n : String(n));
  const linhas = Object.entries(f.reputacao || {}).map(([fac, n]) => el('li', { class: n > 0 ? 'rep-boa' : 'rep-ruim' },
    el('span', {}, fac), el('b', { class: 'num' }, sinal(n)),
    mestre ? el('span', { class: 'linha-acoes' },
      el('button', { class: 'botao fino', type: 'button', 'aria-label': 'Piorar com ' + fac, onclick: () => mudar(fac, -1) }, '−'),
      el('button', { class: 'botao fino', type: 'button', 'aria-label': 'Melhorar com ' + fac, onclick: () => mudar(fac, 1) }, '+')) : null));
  const escolha = el('select', { 'aria-label': 'Facção' }, faccoes.map(x => el('option', {}, x)));
  return el('section', { class: 'bloco' }, el('h3', {}, 'Reputação ', el('small', {}, 'de −3 a +3')),
    linhas.length ? el('ul', { class: 'lista-reputacao' }, linhas) : el('p', { class: 'vazio' }, 'Nenhuma facção conhece este personagem ainda.'),
    mestre ? el('div', { class: 'form-inline' }, escolha,
      el('button', { class: 'botao fino', type: 'button', onclick: () => mudar(escolha.value, -1) }, '−1'),
      el('button', { class: 'botao fino', type: 'button', onclick: () => mudar(escolha.value, 1) }, '+1')) : null);
}

function botaoXp(f, tipo, alvo, novo) {
  const custo = custoXp(tipo, novo);
  return el('button', { class: 'xp', type: 'button', disabled: f.xp < custo,
    title: `Subir para ${novo} por ${custo} XP`, 'aria-label': `Subir para ${novo} por ${custo} XP`,
    onclick: () => acao({ tipo: 'xp.comprar', fichaId: f.id, tipo, alvo }) }, '+');
}

/** Botão 🎲 que abre a escolha de dificuldade. */
function botaoRolar(rolar, rotulo) {
  const b = el('button', { class: 'rolar', type: 'button', title: `Rolar ${rotulo}`, 'aria-label': `Rolar ${rotulo}`, 'aria-haspopup': 'true' }, '🎲');
  b.addEventListener('click', ev => { ev.stopPropagation(); abrirPopover(b, rolar); });
  return b;
}

let popover = null;
function fecharPopover() {
  if (popover) { popover.remove(); popover = null; }
}
document.addEventListener('click', ev => { if (popover && !popover.contains(ev.target)) fecharPopover(); });
document.addEventListener('keydown', ev => { if (ev.key === 'Escape') fecharPopover(); });

function abrirPopover(ancora, rolar) {
  fecharPopover();
  const r = ancora.getBoundingClientRect();
  popover = el('div', { class: 'popover', role: 'dialog', 'aria-label': 'Dificuldade' },
    el('p', {}, 'Dificuldade'),
    el('div', { class: 'linha-acoes' }, [0, 1, 2, 3, 4].map(n => el('button', { class: 'botao fino', type: 'button',
      onclick: () => { fecharPopover(); rolar(n); } }, n === 0 ? 'livre' : String(n)))));
  document.body.append(popover);
  const largura = popover.offsetWidth;
  popover.style.left = `${Math.max(8, Math.min(window.innerWidth - largura - 8, r.right - largura))}px`;
  popover.style.top = `${r.bottom + 4}px`;
  popover.querySelector('button').focus();
}

function formDano(f) {
  const bruto = el('input', { type: 'number', min: 0, max: 100, value: 0, class: 'curto', 'aria-label': 'Dano bruto' });
  const ign = el('input', { type: 'number', min: 0, max: 20, value: 0, class: 'curto', 'aria-label': 'Ignora blindagem' });
  return el('form', { class: 'form-inline', onsubmit: ev => {
    ev.preventDefault();
    acao({ tipo: 'dano', fichaId: f.id, bruto: Number(bruto.value), ignoraBlindagem: Number(ign.value) });
  } }, el('label', {}, 'Dano ', bruto), el('label', {}, 'ignora ', ign), el('button', { class: 'botao fino perigo', type: 'submit' }, 'Receber'));
}

function formSurto(f) {
  const cic = el('input', { placeholder: 'Cicatriz (ex.: medo de espelhos)', maxlength: 80, 'aria-label': 'Cicatriz do surto' });
  return el('form', { class: 'form-inline', onsubmit: ev => {
    ev.preventDefault();
    acao({ tipo: 'surto.resolver', fichaId: f.id, cicatriz: cic.value });
  } }, cic, el('button', { class: 'botao fino', type: 'submit' }, 'Resolver surto'));
}

function formTalento(f, cat) {
  const sel = el('select', { 'aria-label': 'Talento para comprar' },
    cat.talentos.filter(t => !f.talentos.includes(t.id)).map(t =>
      el('option', { value: t.id }, `${t.nome} (${cat.atributos[t.atributo]}, ${t.tier})`)));
  return el('form', { class: 'form-inline', onsubmit: ev => {
    ev.preventDefault();
    acao({ tipo: 'xp.comprar', fichaId: f.id, tipo: 'talento', alvo: sel.value });
  } }, sel, el('button', { class: 'botao fino', type: 'submit', disabled: f.xp < 4 }, 'Comprar (4 XP)'));
}

function numero(f, campo, rotulo, ed, min, max) {
  return el('label', { class: 'campo' }, el('span', {}, rotulo),
    el('input', { type: 'number', min, max, value: f[campo], disabled: !ed,
      oninput: e => salvar(f.id, { [campo]: Number(e.target.value) }) }));
}

// ---------------------------------------------------------------- Ciberware

function ciberware(f, d, cat, ed) {
  const frag = el('div', { class: 'secoes' });
  const pct = Math.min(100, Math.round(100 * d.capacidadeUsada / Math.max(1, d.capacidadeMax)));
  frag.append(el('section', { class: 'bloco' },
    el('h3', {}, 'Capacidade ', el('small', {}, `${d.capacidadeUsada} de ${d.capacidadeMax}. Cada 10 pontos usados = +1 Ruído base`)),
    el('div', { class: 'barra', role: 'meter', 'aria-valuemin': 0, 'aria-valuemax': d.capacidadeMax, 'aria-valuenow': d.capacidadeUsada },
      el('span', { style: { width: `${pct}%` } }))));
  const corpo = el('div', { class: 'corpo-partes' });
  for (const [parte, espacos] of Object.entries(cat.espacos)) {
    const instalados = f.implantes.map(id => cat.implantes.find(i => i.id === id)).filter(i => i && i.parte === parte);
    const slots = el('span', { class: 'slots', 'aria-label': `${instalados.length} de ${espacos} espaços` });
    for (let i = 0; i < espacos; i++) slots.append(el('span', { class: `slot${i < instalados.length ? ' ocupado' : ''}` }));
    const disponiveis = cat.implantes.filter(i => i.parte === parte && !f.implantes.includes(i.id));
    const sel = el('select', { 'aria-label': `Implante para ${parte}` },
      disponiveis.map(i => el('option', { value: i.id }, `${i.nome} (cap. ${i.capacidade}, €$${i.preco})`)));
    corpo.append(el('section', { class: 'parte' },
      el('h3', {}, parte, ' ', slots),
      el('ul', { class: 'lista-simples' }, instalados.map(i => el('li', {},
        el('strong', { class: i.cromo ? 'tem-cromo' : '' }, i.nome), ` (cap. ${i.capacidade}${i.cromo ? `, ${i.cromo}◆ cromo` : ''}${i.ruidoUso ? `, +${i.ruidoUso} Ruído ao usar` : ''}): ${i.efeito} `,
        ed ? el('button', { class: 'botao fino', type: 'button',
          onclick: () => acao({ tipo: 'ficha.implante', fichaId: f.id, implanteId: i.id, instalar: false }) }, 'Remover') : null))),
      ed && disponiveis.length && instalados.length < espacos ? el('form', { class: 'form-inline', onsubmit: ev => {
        ev.preventDefault();
        acao({ tipo: 'ficha.implante', fichaId: f.id, implanteId: sel.value, instalar: true });
      } }, sel, el('button', { class: 'botao fino', type: 'submit' }, 'Instalar')) : null));
  }
  frag.append(corpo);
  return frag;
}

// ---------------------------------------------------------------- Equipamento

function equipamento(f, d, cat, ed) {
  const frag = el('div', { class: 'secoes' });
  const faixa = el('select', { 'aria-label': 'Distância' }, Object.keys(FAIXAS).map(k => el('option', { value: k }, NOMES_FAIXA[k])));
  const cob = el('select', { 'aria-label': 'Cobertura do alvo' }, Object.keys(COBERTURAS).map(k =>
    el('option', { value: k }, k === 'nenhuma' ? 'Sem cobertura' : k === 'meia' ? 'Meia cobertura' : 'Cobertura total')));
  const difTxt = el('strong', { class: 'num' });
  const esquiva = el('input', { type: 'number', min: 0, max: 12, value: 0, class: 'curto', 'aria-label': 'Acertos de Esquiva do alvo' });
  const dif = () => FAIXAS[faixa.value] + COBERTURAS[cob.value];
  const atualizar = () => { difTxt.textContent = String(dif()); };
  faixa.addEventListener('change', atualizar);
  cob.addEventListener('change', atualizar);
  atualizar();

  const linhas = Object.keys(d.poolsArmas).map(id => {
    const a = cat.armas.find(x => x.id === id);
    if (!a) return null;
    const dano = `${a.dano}${a.somaCorpo ? ` + ${Math.floor(f.atributos.CORPO / 2)} (Corpo)` : ''} + margem`;
    const doImplante = !f.armas.includes(id) && id !== 'punhos';
    return el('tr', {},
      el('th', { scope: 'row' }, a.nome, a.nota ? el('small', { class: 'nota' }, a.nota) : null),
      el('td', { class: 'num' }, d.poolsArmas[id], d.cromoArmas[id] ? el('span', { class: 'p-cromo' }, ` ${d.cromoArmas[id]}◆`) : null),
      el('td', {}, dano, a.ignoraBlindagem ? el('small', {}, ` ignora ${a.ignoraBlindagem}`) : null),
      el('td', {}, ed ? el('button', { class: 'botao fino', type: 'button',
        onclick: () => acao({ tipo: 'rolar.arma', fichaId: f.id, armaId: id, dificuldade: a.alcance === 'corpo' ? Number(esquiva.value) : dif() }) }, 'Atacar') : null,
        ed && !doImplante && id !== 'punhos' ? el('button', { class: 'botao fino', type: 'button', title: 'Tirar da ficha',
          onclick: () => salvar(f.id, { armas: f.armas.filter(x => x !== id) }) }, '✕') : null));
  });
  frag.append(el('section', { class: 'bloco' },
    el('h3', {}, 'Armas'),
    ed ? el('div', { class: 'form-inline' }, faixa, cob, el('span', {}, 'Dificuldade à distância ', difTxt)) : null,
    ed ? el('div', { class: 'form-inline' }, el('label', {}, 'Corpo a corpo: acertos de Esquiva do alvo ', esquiva)) : null,
    el('p', { class: 'dica' }, 'À distância, a dificuldade vem da distância e da cobertura. Corpo a corpo é resistido: o alvo rola Reflexos + Esquiva e os acertos dele viram a dificuldade. No acerto, o chat mostra o dano bruto para aplicar.'),
    el('table', { class: 'tabela' }, el('thead', {}, el('tr', {}, el('th', {}, 'Arma'), el('th', {}, 'Dados'), el('th', {}, 'Dano'), el('th', {}, ''))),
      el('tbody', {}, linhas))));

  if (ed) {
    const deImplante = new Set(cat.implantes.map(i => i.arma).filter(Boolean));
    const sel = el('select', { 'aria-label': 'Arma para adicionar' },
      cat.armas.filter(a => !deImplante.has(a.id) && a.id !== 'punhos' && !f.armas.includes(a.id))
        .map(a => el('option', { value: a.id }, `${a.nome} (dano ${a.dano}, €$${a.preco})`)));
    frag.lastChild.append(el('form', { class: 'form-inline', onsubmit: ev => {
      ev.preventDefault();
      salvar(f.id, { armas: [...f.armas, sel.value] });
    } }, sel, el('button', { class: 'botao fino', type: 'submit' }, 'Adicionar arma')));
  }

  const marc = el('div', { class: 'trilha-ruido integridade', 'aria-label': `Integridade ${d.integridadeMax - f.integridadeMarcada} de ${d.integridadeMax}` });
  for (let i = 0; i < d.integridadeMax; i++) marc.append(el('span', { class: `caixa${i < f.integridadeMarcada ? ' marcada' : ''}` }));
  frag.append(el('section', { class: 'bloco' },
    el('h3', {}, 'Armadura ', el('small', {}, `Blindagem atual ${d.blindagemAtual} (${d.blindagemArmadura} da armadura${d.blindagemImplantes ? ` + ${d.blindagemImplantes} de implantes` : ''})`)),
    el('select', { disabled: !ed, 'aria-label': 'Armadura', onchange: e => salvar(f.id, { armadura: e.target.value, integridadeMarcada: 0 }) },
      el('option', { value: '' }, 'Sem armadura'),
      cat.armaduras.map(a => el('option', { value: a.id, selected: f.armadura === a.id }, `${a.nome} (blindagem ${a.blindagem})`))),
    d.integridadeMax ? el('p', { class: 'dica' }, 'Integridade: cada ataque que a armadura segura marca 1. Cheia, a armadura para de proteger.') : null,
    marc,
    ed && f.integridadeMarcada > 0 ? el('button', { class: 'botao fino', type: 'button', onclick: () => salvar(f.id, { integridadeMarcada: 0 }) }, 'Consertar armadura') : null));
  return frag;
}

// ---------------------------------------------------------------- Netrunning

function netrunning(f, d, cat, ed) {
  const frag = el('div', { class: 'secoes' });
  if (!d.ramMax) {
    frag.append(el('p', { class: 'vazio' }, 'Sem cyberdeck. Instale um na aba Ciberware (Sistema Operacional) para usar quickhacks.'));
    return frag;
  }
  const v = obter();
  // ICE e relógio ficam lembrados por ficha: a ficha redesenha a cada mudança da mesa.
  const lembrado = escolhaNet.get(f.id) || { ice: 1, relogioId: '' };
  const ice = el('input', { type: 'number', min: 0, max: 4, value: lembrado.ice, class: 'curto', 'aria-label': 'ICE do alvo' });
  const relogio = el('select', { 'aria-label': 'Relógio de rastro' }, el('option', { value: '' }, 'Sem relógio'),
    (v.relogios || []).map(r => el('option', { value: r.id, selected: r.id === lembrado.relogioId }, `${r.nome} (${r.preenchidos}/${r.segmentos})`)));
  const lembrar = () => escolhaNet.set(f.id, { ice: Number(ice.value) || 0, relogioId: relogio.value });
  ice.addEventListener('input', lembrar);
  relogio.addEventListener('change', lembrar);
  const pedido = extra => ({ fichaId: f.id, ice: Number(ice.value), ...(relogio.value ? { relogioId: relogio.value } : {}), ...extra });
  const pontos = el('span', { class: 'pontos' });
  for (let i = 0; i < d.ramMax; i++) pontos.append(el('span', { class: `ponto ram${i < f.ramAtual ? ' cheio' : ''}` }));
  frag.append(el('section', { class: 'bloco' },
    el('h3', {}, 'RAM ', pontos, el('small', { class: 'num' }, ` ${f.ramAtual}/${d.ramMax}`)),
    el('p', { class: 'dica' }, `Pool de Netrunning: ${d.pools.NETRUNNING} dados${d.cromo.NETRUNNING ? ` (${d.cromo.NETRUNNING} de cromo)` : ''}. Espaços de quickhack no deck: ${d.espacosHack}. A RAM volta 2 por turno.`),
    ed ? el('div', { class: 'form-inline' }, el('label', {}, 'ICE ', ice), relogio,
      el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'brecha', ...pedido({}) }) }, 'Brecha'),
      f.reducaoBrecha ? el('span', { class: 'tag' }, `Brecha: −${f.reducaoBrecha} RAM`) : null) : null));
  const carregados = d.quickhacksCarregados || [];
  const cheio = carregados.length >= d.espacosHack;
  const trocar = (id, ligar) => acao({ tipo: 'ficha.atualizar', fichaId: f.id,
    ficha: { quickhacks: ligar ? [...carregados, id] : carregados.filter(x => x !== id) } });
  frag.append(el('p', { class: 'dica' }, `No deck: ${carregados.length} de ${d.espacosHack} quickhacks. Só os que estão no deck podem ser executados.`));
  const grupos = {};
  for (const q of cat.quickhacks) (grupos[q.categoria] = grupos[q.categoria] || []).push(q);
  for (const [categoria, lista] of Object.entries(grupos)) {
    frag.append(el('section', { class: 'bloco' }, el('h3', {}, categoria),
      el('ul', { class: 'lista-simples' }, lista.map(q => {
        const custo = Math.max(1, q.ram - f.reducaoBrecha);
        const noDeck = carregados.includes(q.id);
        return el('li', { class: noDeck ? 'no-deck' : 'fora-do-deck' }, el('strong', {}, q.nome), ` (${custo} RAM, rastro +${q.rastro}): ${q.efeito} `,
          ed ? el('label', { class: 'campo inline' }, el('input', { type: 'checkbox', checked: noDeck, disabled: !noDeck && cheio,
            onchange: e => trocar(q.id, e.target.checked) }), el('span', {}, 'No deck')) : null,
          ed ? el('button', { class: 'botao fino', type: 'button', disabled: !noDeck || f.ramAtual < custo,
            title: noDeck ? '' : 'Carregue no deck primeiro',
            onclick: () => acao({ tipo: 'hack', ...pedido({ quickhackId: q.id }) }) }, 'Executar') : null);
      }))));
  }
  return frag;
}

// ---------------------------------------------------------------- Âncoras

function ancoras(f, d, ed) {
  const frag = el('div', { class: 'secoes' });
  frag.append(el('p', { class: 'dica' }, 'Visitar uma âncora limpa 2 de Ruído por ponto de laço. Lembrar (em qualquer lugar) limpa 3, mas gasta 1 de laço. Laço 0: a âncora se perde e vira Ruído base.'));
  f.ancoras.forEach((a, i) => {
    const laco = el('span', { class: 'pontos', 'aria-label': `Laço ${a.laco} de 3` });
    for (let k = 0; k < 3; k++) laco.append(el('span', { class: `ponto${k < a.laco ? ' cheio rosa' : ''}` }));
    frag.append(el('section', { class: `bloco ancora${a.laco <= 0 ? ' perdida' : ''}` },
      ed ? el('input', { value: a.nome, maxlength: 60, 'aria-label': `Âncora ${i + 1}`,
        oninput: e => salvar(f.id, { ancoras: f.ancoras.map((x, k) => k === i ? { ...x, nome: e.target.value } : x) }) })
        : el('h3', {}, a.nome),
      el('p', {}, 'Laço ', laco, a.laco <= 0 ? ' (perdida)' : ''),
      ed && a.laco > 0 ? el('div', { class: 'linha-acoes' },
        el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'ancora.visitar', fichaId: f.id, indice: i }) }, 'Visitar'),
        el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'ancora.lembrar', fichaId: f.id, indice: i }) }, 'Lembrar')) : null));
  });
  if (ed && f.ancoras.length < 5) {
    frag.append(el('button', { class: 'botao fino', type: 'button',
      onclick: () => salvar(f.id, { ancoras: [...f.ancoras, { nome: 'Nova âncora', laco: 2 }] }) }, 'Adicionar âncora'));
  }
  frag.append(el('section', { class: 'bloco' }, el('h3', {}, 'Cicatrizes'),
    f.cicatrizes.length ? el('ul', { class: 'lista-simples' }, f.cicatrizes.map(c => el('li', {}, c))) : el('p', { class: 'vazio' }, 'Nenhuma, por enquanto.')));
  return frag;
}

function notas(f, ed) {
  return el('label', { class: 'campo notas' }, el('span', {}, 'Notas (história, contatos, dívidas)'),
    el('textarea', { rows: 16, maxlength: 20000, disabled: !ed, oninput: e => salvar(f.id, { notas: e.target.value }) }, f.notas));
}
