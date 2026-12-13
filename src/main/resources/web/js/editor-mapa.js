import { el, limpar } from './dom.js';
import { acao, catalogo, toast } from './api.js';
import { assinar } from './estado.js';
import { decodificar } from './mapa.js';
import { CASA, COD } from './grade.js';

const PINCEIS = [
  { id: 'mover', rotulo: 'Mover', dica: 'Arrastar tokens e o mapa' },
  { id: 'piso', rotulo: 'Piso', cod: COD.PISO, cor: 'rgba(104, 207, 136, .35)' },
  { id: 'parede', rotulo: 'Parede', cod: COD.PAREDE, cor: 'rgba(230, 225, 214, .55)' },
  { id: 'meia', rotulo: 'Meia', dica: 'Meia cobertura (+1 na dificuldade)', cod: COD.MEIA, cor: 'rgba(230, 225, 214, .3)' },
  { id: 'total', rotulo: 'Total', dica: 'Cobertura total (+2 na dificuldade)', cod: COD.TOTAL, cor: 'rgba(230, 225, 214, .45)' },
  { id: 'porta', rotulo: 'Porta', cod: COD.PORTA, cor: 'rgba(240, 173, 46, .55)' },
  { id: 'perigo', rotulo: 'Perigo', cod: COD.PERIGO, cor: 'rgba(224, 72, 58, .45)' },
  { id: 'borracha', rotulo: 'Borracha', cod: COD.VAZIO, cor: 'rgba(140, 144, 152, .5)' },
  { id: 'rotulo', rotulo: 'Rótulo', dica: 'Clique numa casa para escrever (vazio apaga)' },
  { id: 'revelar', rotulo: 'Revelar', nevoa: true, cor: 'rgba(255, 255, 255, .25)', dica: 'Pinta o que os jogadores veem' },
  { id: 'esconder', rotulo: 'Esconder', nevoa: true, cor: 'rgba(0, 0, 0, .7)', dica: 'Volta a névoa' },
];

/** Barra de ferramentas do mestre em cima do mapa. */
export function montarEditor(barra, mapa) {
  let pincel = 'mover';
  let tamanho = 1;
  let pendente = null; // casas enviadas que o servidor ainda não devolveu
  const botoes = {};

  const ferramentaPintura = def => {
    const casas = new Map();
    let ultimo = null;
    const adicionar = (x, y) => {
      const m = mapa.mapaAtual();
      const r = tamanho === 3 ? 1 : 0;
      for (let dy = -r; dy <= r; dy++) {
        for (let dx = -r; dx <= r; dx++) {
          const cx = x + dx, cy = y + dy;
          if (cx >= 0 && cy >= 0 && cx < m.largura && cy < m.altura) casas.set(`${cx},${cy}`, [cx, cy]);
        }
      }
    };
    return {
      inicio(x, y) { casas.clear(); ultimo = [x, y]; adicionar(x, y); },
      // Liga o ponto anterior ao atual: um mouse rápido pula casas entre um evento e outro.
      mover(x, y) {
        const [x0, y0] = ultimo || [x, y];
        const passos = Math.max(Math.abs(x - x0), Math.abs(y - y0));
        for (let k = 1; k <= passos; k++) adicionar(Math.round(x0 + (x - x0) * k / passos), Math.round(y0 + (y - y0) * k / passos));
        ultimo = [x, y];
      },
      fim() {
        const m = mapa.mapaAtual();
        const lista = [...casas.values()];
        casas.clear();
        if (!lista.length) return;
        pendente = { cor: def.cor, lista };
        if (def.nevoa) {
          acao({ tipo: 'nevoa.pintar', mapaId: m.id, revelar: def.id === 'revelar', celulas: lista });
        } else {
          // O piso ganha uma variação de tom para não ficar chapado.
          acao({ tipo: 'mapa.pintar', mapaId: m.id, celulas: lista.map(([x, y]) =>
            def.cod === COD.PISO ? [x, y, def.cod, (x * 7 + y * 13) % 4] : [x, y, def.cod]) });
        }
      },
      desenhar(g) {
        g.fillStyle = def.cor;
        for (const [x, y] of casas.values()) g.fillRect(x * CASA, y * CASA, CASA, CASA);
        if (pendente) {
          g.fillStyle = pendente.cor;
          for (const [x, y] of pendente.lista) g.fillRect(x * CASA, y * CASA, CASA, CASA);
        }
      },
    };
  };

  const ferramentaRotulo = {
    inicio(x, y) {
      const m = mapa.mapaAtual();
      const atual = m.rotulos.find(r => r.x === x && r.y === y);
      const texto = window.prompt('Texto do rótulo (vazio apaga):', atual ? atual.texto : '');
      if (texto !== null) acao({ tipo: 'mapa.rotulo', mapaId: m.id, x, y, texto });
    },
    mover() {},
    fim() {},
  };

  function escolher(id) {
    pincel = id;
    for (const [k, b] of Object.entries(botoes)) b.setAttribute('aria-pressed', String(k === id));
    const def = PINCEIS.find(p => p.id === id);
    if (id === 'mover') mapa.definirFerramenta(null);
    else if (id === 'rotulo') mapa.definirFerramenta(ferramentaRotulo);
    else mapa.definirFerramenta(ferramentaPintura(def));
  }

  const grupoPinceis = el('div', { class: 'grupo-ferramentas', role: 'toolbar', 'aria-label': 'Ferramentas do mapa' },
    PINCEIS.map(p => {
      const b = el('button', { type: 'button', class: `ferramenta f-${p.id}`, 'aria-pressed': String(p.id === pincel),
        title: p.dica || p.rotulo, onclick: () => escolher(p.id) }, p.rotulo);
      botoes[p.id] = b;
      return b;
    }));
  const botaoTamanho = el('button', { type: 'button', class: 'ferramenta', title: 'Tamanho do pincel',
    onclick: () => { tamanho = tamanho === 1 ? 3 : 1; botaoTamanho.textContent = tamanho === 1 ? 'Pincel 1' : 'Pincel 3×3'; } }, 'Pincel 1');
  const comMapa = fn => () => { const m = mapa.mapaAtual(); if (m) fn(m); else toast('Abra um mapa primeiro.'); };
  const todas = m => { const l = []; for (let y = 0; y < m.altura; y++) for (let x = 0; x < m.largura; x++) l.push([x, y]); return l; };
  const acoesRapidas = el('div', { class: 'grupo-ferramentas' },
    botaoTamanho,
    el('button', { type: 'button', class: 'ferramenta', title: 'Desfazer a última pintura (Ctrl+Z)',
      onclick: comMapa(m => acao({ tipo: 'mapa.desfazer', mapaId: m.id })) }, 'Desfazer'),
    el('button', { type: 'button', class: 'ferramenta', title: 'Põe piso em todas as casas vazias',
      onclick: comMapa(m => {
        const d = decodificar(m);
        const vazias = todas(m).filter(([x, y]) => d.cel[y * m.largura + x] === COD.VAZIO).map(([x, y]) => [x, y, COD.PISO, (x * 7 + y * 13) % 4]);
        if (vazias.length) acao({ tipo: 'mapa.pintar', mapaId: m.id, celulas: vazias });
      }) }, 'Piso no vazio'),
    el('button', { type: 'button', class: 'ferramenta', onclick: comMapa(m => acao({ tipo: 'nevoa.pintar', mapaId: m.id, revelar: true, celulas: todas(m) })) }, 'Revelar tudo'),
    el('button', { type: 'button', class: 'ferramenta', onclick: comMapa(m => acao({ tipo: 'nevoa.pintar', mapaId: m.id, revelar: false, celulas: todas(m) })) }, 'Esconder tudo'));

  // Mapas: escolher o ativo, criar um novo ou abrir um exemplo.
  const seletor = el('select', { 'aria-label': 'Mapa que todos veem' });
  seletor.addEventListener('change', () => { if (seletor.value) acao({ tipo: 'mapa.ativar', mapaId: seletor.value }); });
  const nome = el('input', { placeholder: 'Nome', maxlength: 60, value: 'Beco' });
  const largura = el('input', { type: 'number', min: 10, max: 80, value: 30, class: 'curto', 'aria-label': 'Largura' });
  const altura = el('input', { type: 'number', min: 10, max: 80, value: 20, class: 'curto', 'aria-label': 'Altura' });
  const exemplos = el('div', { class: 'linha-acoes' });
  const menuMapas = el('details', { class: 'menu-mapas' }, el('summary', { class: 'ferramenta' }, 'Mapas'),
    el('div', { class: 'menu-corpo painel' },
      el('form', { class: 'form-inline', onsubmit: ev => {
        ev.preventDefault();
        acao({ tipo: 'mapa.criar', nome: nome.value, largura: Number(largura.value), altura: Number(altura.value) });
        menuMapas.open = false;
      } }, nome, largura, el('span', {}, '×'), altura, el('button', { class: 'botao fino', type: 'submit' }, 'Criar mapa')),
      el('p', { class: 'dica' }, 'Ou comece de um exemplo:'), exemplos,
      el('button', { class: 'botao fino perigo', type: 'button', onclick: comMapa(m => {
        if (window.confirm(`Apagar o mapa "${m.nome}" e os tokens dele?`)) acao({ tipo: 'mapa.remover', mapaId: m.id });
      }) }, 'Apagar o mapa aberto')));
  catalogo().then(cat => {
    exemplos.append(...cat.mapasExemplo.map((ex, i) => el('button', { class: 'botao fino', type: 'button',
      onclick: () => { acao({ tipo: 'mapa.exemplo', indice: i }); menuMapas.open = false; } }, typeof ex === 'string' ? ex : ex.nome)));
  });

  // Tokens: pôr fichas e ameaças no mapa.
  const seletorFicha = el('select', { 'aria-label': 'Ficha para pôr no mapa' });
  const seletorAmeaca = el('select', { 'aria-label': 'Ameaça para pôr no mapa' });
  const ocultoNpc = el('input', { type: 'checkbox' });
  catalogo().then(cat => {
    const grupos = {};
    for (const a of cat.ameacas) (grupos[a.faccao] = grupos[a.faccao] || []).push(a);
    seletorAmeaca.append(...Object.entries(grupos).map(([faccao, lista]) =>
      el('optgroup', { label: faccao }, lista.map(a => el('option', { value: a.id }, `${a.nome} (${a.nivel})`)))));
  });
  const menuTokens = el('details', { class: 'menu-mapas' }, el('summary', { class: 'ferramenta' }, 'Tokens'),
    el('div', { class: 'menu-corpo painel' },
      el('div', { class: 'form-inline' }, seletorFicha, el('button', { class: 'botao fino', type: 'button', onclick: comMapa(() => {
        if (!seletorFicha.value) return;
        mapa.colocar({ dados: { tipoToken: 'pc', refId: seletorFicha.value } });
        menuTokens.open = false;
        toast('Clique numa casa para pôr o personagem.');
      }) }, 'Pôr personagem')),
      el('div', { class: 'form-inline' }, seletorAmeaca, el('button', { class: 'botao fino', type: 'button', onclick: comMapa(() => {
        mapa.colocar({ repetir: true, dados: { tipoToken: 'npc', refId: seletorAmeaca.value, oculto: ocultoNpc.checked } });
        menuTokens.open = false;
        toast('Clique nas casas para pôr inimigos. Esc para parar.');
      }) }, 'Pôr inimigos')),
      el('label', { class: 'campo inline' }, ocultoNpc, el('span', {}, 'Entram escondidos (só você vê)')),
      el('p', { class: 'dica' }, 'Arraste com a ferramenta Mover. Para tirar ou esconder um token, use o painel do mestre.')));

  limpar(barra).append(grupoPinceis, acoesRapidas, el('span', { class: 'espaco' }), menuTokens, menuMapas, seletor);

  assinar(v => {
    pendente = null;
    limpar(seletor).append(
      el('option', { value: '' }, v.mapas.length ? 'Mapa aberto…' : 'Nenhum mapa'),
      ...v.mapas.map(m => el('option', { value: m.id, selected: m.id === v.mapaAtivo }, m.nome)));
    const m = mapa.mapaAtual();
    const naoPostas = v.fichas.filter(f => !m || !v.tokens.some(t => t.mapaId === m.id && t.refId === f.id));
    limpar(seletorFicha).append(...naoPostas.map(f => el('option', { value: f.id }, f.nome || 'Sem nome')));
    mapa.redesenhar();
  });
}
