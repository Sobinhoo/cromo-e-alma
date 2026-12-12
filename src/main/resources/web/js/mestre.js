import { el, limpar } from './dom.js';
import { acao, catalogo, toast } from './api.js';
import { assinar, obter } from './estado.js';
import { registrarAba } from './mesa.js';
import { renderMarkdown } from './markdown.js';
import { segmentos } from './relogios.js';

registrarAba('mestre', 'Mestre', montarPainel, true);

const CAMADAS = ['Visual', 'Áudio', 'Térmica'];

function secao(titulo, aberta, ...conteudo) {
  return el('details', { class: 'secao-mestre', open: aberta }, el('summary', {}, titulo), el('div', { class: 'secao-corpo' }, ...conteudo));
}

async function montarPainel(alvo) {
  const cat = await catalogo();
  const atualizadores = [];
  /** fn redesenha a caixa a cada estado novo. */
  const aoMudar = (fn, caixa = null) => atualizadores.push({ fn, caixa });

  alvo.append(
    secaoGrupo(aoMudar),
    secaoRelogios(aoMudar),
    secaoBestiario(cat, aoMudar),
    secaoGigs(cat, aoMudar),
    secaoShards(aoMudar),
    secaoBraindance(aoMudar));

  // Uma lista em que o mestre está digitando ou marcando algo espera ele sair dela para redesenhar.
  const pendentes = new Set();
  const ocupada = caixa => caixa && caixa.contains(document.activeElement) && document.activeElement.matches('input, textarea, select');
  assinar(v => {
    if (!v.eu || !v.eu.mestre) return;
    for (const a of atualizadores) {
      if (ocupada(a.caixa)) pendentes.add(a);
      else { pendentes.delete(a); a.fn(v); }
    }
  });
  alvo.addEventListener('focusout', () => setTimeout(() => {
    for (const a of [...pendentes]) if (!ocupada(a.caixa)) { pendentes.delete(a); a.fn(obter()); }
  }, 300));
}

// ------------------------------------------------------------ Grupo

function secaoGrupo(aoMudar) {
  const estrelas = el('div', { class: 'estrelas', role: 'radiogroup', 'aria-label': 'Calor' });
  const cred = el('input', { type: 'number', min: 0, max: 10, class: 'curto', 'aria-label': 'Street Cred do grupo' });
  let espera = null;
  cred.addEventListener('input', () => {
    clearTimeout(espera);
    espera = setTimeout(() => acao({ tipo: 'cred.definir', valor: Number(cred.value) }), 400);
  });
  aoMudar(v => {
    limpar(estrelas).append(...[0, 1, 2, 3, 4, 5].map(n => el('button', { type: 'button', role: 'radio',
      class: `estrela${n > 0 && n <= v.calor ? ' acesa' : ''}`, 'aria-checked': String(n === v.calor),
      title: n === 0 ? 'Calor 0: ninguém procura vocês' : `Calor ${n}`,
      onclick: () => acao({ tipo: 'calor.definir', valor: n }) }, n === 0 ? '0' : '★')));
    if (document.activeElement !== cred) cred.value = v.credGrupo;
  });
  return secao('Grupo', true,
    el('div', { class: 'linha-campo' }, el('span', {}, 'Calor (NCPD)'), estrelas),
    el('label', { class: 'linha-campo' }, el('span', {}, 'Street Cred do grupo'), cred),
    el('button', { class: 'botao fino', type: 'button', onclick: () => {
      if (window.confirm('Começar uma nova sessão? A Adrenalina e a RAM de todos voltam ao máximo.')) acao({ tipo: 'sessao.nova' });
    } }, 'Nova sessão'));
}

// ------------------------------------------------------------ Relógios

function secaoRelogios(aoMudar) {
  const nome = el('input', { placeholder: 'Nome (ex.: Alarme)', maxlength: 60 });
  const segs = el('input', { type: 'number', min: 2, max: 12, value: 6, class: 'curto', 'aria-label': 'Segmentos' });
  const oculto = el('input', { type: 'checkbox' });
  const lista = el('ul', { class: 'lista-mestre' });
  aoMudar(v => {
    limpar(lista).append(...v.relogios.map(r => el('li', {},
      el('div', { class: 'linha-titulo' }, el('strong', {}, r.nome), r.oculto ? el('span', { class: 'tag' }, 'escondido') : null),
      segmentos(r),
      el('div', { class: 'linha-acoes' },
        el('button', { class: 'botao fino', type: 'button', 'aria-label': `Voltar ${r.nome}`, onclick: () => acao({ tipo: 'relogio.avancar', relogioId: r.id, n: -1 }) }, '−1'),
        el('button', { class: 'botao fino', type: 'button', 'aria-label': `Avançar ${r.nome}`, onclick: () => acao({ tipo: 'relogio.avancar', relogioId: r.id, n: 1 }) }, '+1'),
        el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'relogio.ocultar', relogioId: r.id, oculto: !r.oculto }) }, r.oculto ? 'Mostrar' : 'Esconder'),
        el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'relogio.remover', relogioId: r.id }) }, 'Apagar')))));
    if (!v.relogios.length) lista.append(el('li', { class: 'vazio' }, 'Nenhum relógio.'));
  }, lista);
  return secao('Relógios', false,
    el('form', { class: 'form-inline', onsubmit: ev => {
      ev.preventDefault();
      acao({ tipo: 'relogio.criar', nome: nome.value || 'Relógio', segmentos: Number(segs.value), oculto: oculto.checked });
      nome.value = '';
    } }, nome, segs, el('label', { class: 'campo inline' }, oculto, el('span', {}, 'Escondido')), el('button', { class: 'botao fino', type: 'submit' }, 'Criar')),
    el('p', { class: 'dica' }, 'Relógios visíveis aparecem para todos no alto da coluna. Para rastro de netrunner, o jogador escolhe o relógio na aba Netrunning.'),
    lista);
}

// ------------------------------------------------------------ Bestiário e NPCs em cena

function secaoBestiario(cat, aoMudar) {
  const faccoes = [...new Set(cat.ameacas.map(a => a.faccao))];
  const niveis = [...new Set(cat.ameacas.map(a => a.nivel))];
  const fFaccao = el('select', { 'aria-label': 'Filtrar por facção' }, el('option', { value: '' }, 'Todas as facções'), faccoes.map(f => el('option', {}, f)));
  const fNivel = el('select', { 'aria-label': 'Filtrar por nível' }, el('option', { value: '' }, 'Todos os níveis'), niveis.map(n => el('option', {}, n)));
  const lista = el('ul', { class: 'lista-mestre bestiario' });
  const emCena = el('ul', { class: 'lista-mestre' });
  let aberto = null;

  const porNoMapa = (a, oculto) => {
    const canvas = document.querySelector('.mapa-canvas');
    const v = obter();
    const centro = canvas && canvas.mapa && canvas.mapa.centro();
    if (!v.mapaAtivo || !centro) { toast('Abra um mapa primeiro.'); return; }
    acao({ tipo: 'token.criar', mapaId: v.mapaAtivo, tipoToken: 'npc', refId: a.id, x: centro.x, y: centro.y, oculto });
  };

  const bloco = a => el('div', { class: 'bloco-ameaca' },
    el('p', { class: 'numeros-ameaca' },
      ...[['Reflexos', a.reflexos], ['Frieza', a.frieza], ['Ataque', a.ataque], ['Defesa', a.defesa], ['Dano', a.dano],
        ['Blindagem', a.blindagem], ['Caixas', a.caixasTotal]].map(([k, n]) => el('span', {}, el('small', {}, k), el('b', { class: 'num' }, n)))),
    a.implantes.length ? el('p', {}, el('strong', {}, 'Implantes: '), a.implantes.map(id => (cat.implantes.find(i => i.id === id) || { nome: id }).nome).join(', ')) : null,
    el('p', {}, a.taticas),
    el('div', { class: 'linha-acoes' },
      el('button', { class: 'botao fino primario', type: 'button', onclick: () => porNoMapa(a, false) }, 'Pôr no mapa'),
      el('button', { class: 'botao fino', type: 'button', onclick: () => porNoMapa(a, true) }, 'Pôr escondido')));

  const desenharLista = () => {
    const filtradas = cat.ameacas.filter(a => (!fFaccao.value || a.faccao === fFaccao.value) && (!fNivel.value || a.nivel === fNivel.value));
    limpar(lista).append(...filtradas.map(a => el('li', {},
      el('button', { type: 'button', class: 'linha-botao', 'aria-expanded': String(aberto === a.id),
        onclick: () => { aberto = aberto === a.id ? null : a.id; desenharLista(); } },
        el('span', {}, a.nome), el('small', {}, `${a.faccao}, ${a.nivel}`)),
      aberto === a.id ? bloco(a) : null)));
  };
  fFaccao.addEventListener('change', desenharLista);
  fNivel.addEventListener('change', desenharLista);
  desenharLista();

  aoMudar(v => {
    const linhas = v.npcs.map(n => {
      const t = v.tokens.find(x => x.tipo === 'npc' && x.refId === n.id);
      const a = cat.ameacas.find(x => x.id === n.ameacaId);
      const dano = el('input', { type: 'number', min: 0, max: 50, value: 0, class: 'curto', 'aria-label': `Dano em ${n.nome}` });
      const caixas = el('span', { class: 'caixas-npc', 'aria-label': `${n.ferimentos} de ${n.caixasTotal} caixas` });
      for (let i = 0; i < n.caixasTotal; i++) caixas.append(el('span', { class: `caixa${i < n.ferimentos ? ' marcada' : ''}` }));
      return el('li', { class: n.caido ? 'caido' : '' },
        el('div', { class: 'linha-titulo' }, el('strong', {}, n.nome), n.caido ? el('span', { class: 'tag perigo' }, 'caído') : null,
          t && t.oculto ? el('span', { class: 'tag' }, 'escondido') : null),
        caixas,
        el('form', { class: 'form-inline', onsubmit: ev => {
          ev.preventDefault();
          acao({ tipo: 'npc.dano', npcId: n.id, bruto: Number(dano.value) });
        } }, el('label', {}, 'Dano bruto ', dano), el('button', { class: 'botao fino perigo', type: 'submit' }, 'Aplicar'),
          el('small', {}, `blindagem ${n.blindagem}`)),
        el('div', { class: 'linha-acoes' },
          a ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'rolar', rotulo: `${n.nome}: ataque`, pool: a.ataque, dificuldade: 0 }) }, `Rolar ataque (${a.ataque} dados)`) : null,
          a ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'rolar', rotulo: `${n.nome}: defesa`, pool: a.defesa, dificuldade: 0 }) }, `Rolar defesa (${a.defesa})`) : null,
          t ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'token.ocultar', tokenId: t.id, oculto: !t.oculto }) }, t.oculto ? 'Mostrar' : 'Esconder') : null,
          t ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'token.remover', tokenId: t.id }) }, 'Tirar do mapa') : null));
    });
    limpar(emCena).append(...(linhas.length ? linhas : [el('li', { class: 'vazio' }, 'Nenhum NPC em cena.')]));
  }, emCena);

  return secao('Bestiário e NPCs', false,
    el('h3', {}, 'Em cena'), emCena,
    el('h3', {}, 'Bestiário'),
    el('div', { class: 'form-inline' }, fFaccao, fNivel),
    el('p', { class: 'dica' }, 'Clique numa ameaça para ver o bloco. "Pôr no mapa" coloca o token no meio da área visível.'),
    lista);
}

// ------------------------------------------------------------ Gigs

function secaoGigs(cat, aoMudar) {
  const distrito = el('select', { 'aria-label': 'Distrito' }, el('option', { value: '' }, 'Distrito sorteado'),
    cat.gigs.distritos.map(d => el('option', {}, d)));
  const cartao = el('div', { class: 'cartao-gig' });
  aoMudar(v => {
    const ultima = [...v.chat].reverse().find(m => m.tipo === 'gig');
    limpar(cartao).append(ultima ? el('p', {}, ultima.texto) : el('p', { class: 'vazio' }, 'Nenhuma gig gerada ainda.'));
  });
  return secao('Gigs', false,
    el('div', { class: 'form-inline' }, distrito,
      el('button', { class: 'botao fino primario', type: 'button', onclick: () => acao({ tipo: 'gig.gerar', distrito: distrito.value }) }, 'Gerar gig')),
    el('p', { class: 'dica' }, 'O pagamento cresce com a Street Cred do grupo. A gig fica no chat como mensagem secreta, só para você.'),
    cartao);
}

// ------------------------------------------------------------ Shards

function secaoShards(aoMudar) {
  const titulo = el('input', { placeholder: 'Título', maxlength: 80 });
  const texto = el('textarea', { rows: 5, maxlength: 20000, placeholder: 'Texto. Aceita **negrito**, *itálico*, listas com - e # títulos.' });
  const previa = el('div', { class: 'previa-shard markdown' });
  texto.addEventListener('input', () => limpar(previa).append(renderMarkdown(texto.value)));
  const lista = el('ul', { class: 'lista-mestre' });
  aoMudar(v => {
    const jogadores = v.jogadores.filter(j => !j.mestre);
    limpar(lista).append(...(v.shards.length ? v.shards.map(s => {
      const marcas = jogadores.map(j => {
        const cx = el('input', { type: 'checkbox', value: j.id, checked: s.destinatarios.includes(j.id), disabled: s.destinatarios.includes(j.id) });
        return { cx, rotulo: el('label', { class: 'campo inline' }, cx, el('span', {}, j.nome)) };
      });
      return el('li', {},
        el('div', { class: 'linha-titulo' }, el('strong', {}, s.titulo),
          el('small', {}, s.destinatarios.length ? `entregue a ${s.destinatarios.map(id => (v.jogadores.find(j => j.id === id) || { nome: '?' }).nome).join(', ')}` : 'não entregue')),
        el('div', { class: 'form-inline' }, ...marcas.map(m => m.rotulo)),
        el('div', { class: 'linha-acoes' },
          el('button', { class: 'botao fino primario', type: 'button', disabled: !jogadores.length, onclick: () => {
            const ids = marcas.filter(m => m.cx.checked && !m.cx.disabled).map(m => m.cx.value);
            if (!ids.length) { toast('Marque quem recebe o shard.'); return; }
            acao({ tipo: 'shard.entregar', shardId: s.id, jogadorIds: ids });
          } }, 'Entregar'),
          el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'shard.remover', shardId: s.id }) }, 'Apagar')));
    }) : [el('li', { class: 'vazio' }, 'Nenhum shard.')]));
  }, lista);
  return secao('Shards', false,
    el('form', { class: 'form-shard', onsubmit: async ev => {
      ev.preventDefault();
      if (!titulo.value.trim()) { toast('Dê um título ao shard.'); return; }
      if (await acao({ tipo: 'shard.criar', titulo: titulo.value, texto: texto.value })) {
        titulo.value = '';
        texto.value = '';
        limpar(previa);
      }
    } }, titulo, texto, previa, el('button', { class: 'botao fino', type: 'submit' }, 'Criar shard')),
    lista);
}

// ------------------------------------------------------------ Braindance

function secaoBraindance(aoMudar) {
  const titulo = el('input', { placeholder: 'Título da cena', maxlength: 80 });
  const descricao = el('textarea', { rows: 2, maxlength: 2000, placeholder: 'O que a gravação mostra à primeira vista' });
  const camadas = Object.fromEntries(CAMADAS.map(c => [c, el('textarea', { rows: 3, placeholder: 'Uma pista por linha. Comece com a dificuldade: 2 Marca de pneu no asfalto' })]));
  const lista = el('ul', { class: 'lista-mestre' });
  const lerPistas = txt => txt.split('\n').map(l => l.trim()).filter(Boolean).map(l => {
    const m = l.match(/^([1-4])\s+(.+)$/);
    return m ? { dificuldade: Number(m[1]), texto: m[2] } : { dificuldade: 1, texto: l };
  });
  aoMudar(v => {
    limpar(lista).append(...(v.cenas.length ? v.cenas.map(c => el('li', {},
      el('div', { class: 'linha-titulo' }, el('strong', {}, c.titulo)),
      el('ul', { class: 'lista-simples' }, CAMADAS.map(k => {
        const ps = (c.camadas[k] || []);
        const n = (c.reveladas || {})[k] || 0;
        return el('li', {}, `${k}: ${Math.min(n, ps.length)} de ${ps.length} pistas achadas`);
      })),
      el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'bd.remover', cenaId: c.id }) }, 'Apagar'))) : [el('li', { class: 'vazio' }, 'Nenhuma cena.')]));
  });
  return secao('Braindance', false,
    el('form', { class: 'form-shard', onsubmit: async ev => {
      ev.preventDefault();
      const dados = Object.fromEntries(CAMADAS.map(c => [c, lerPistas(camadas[c].value)]));
      if (!titulo.value.trim()) { toast('Dê um título à cena.'); return; }
      if (await acao({ tipo: 'bd.criar', titulo: titulo.value, descricao: descricao.value, camadas: dados })) {
        titulo.value = '';
        descricao.value = '';
        for (const t of Object.values(camadas)) t.value = '';
      }
    } }, titulo, descricao, ...CAMADAS.map(c => el('label', { class: 'campo' }, el('span', {}, `Camada ${c}`), camadas[c])),
      el('p', { class: 'dica' }, 'Cada acerto na rolagem de Investigação revela a próxima pista da camada, se a dificuldade dela for alcançada.'),
      el('button', { class: 'botao fino', type: 'submit' }, 'Criar cena')),
    lista);
}
