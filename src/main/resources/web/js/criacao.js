import { el, limpar } from './dom.js';
import { acao, catalogo } from './api.js';
import { assinar, obter } from './estado.js';

const PASSOS = ['Origem', 'Arquétipo', 'Atributos', 'Perícias', 'Âncoras', 'Talento', 'Equipamento'];

/** Assistente passo a passo. Cada mudança vai para o servidor, que devolve os erros de criação. */
export async function abrirAssistente(fichaId) {
  const cat = await catalogo();
  let passo = 0;
  let local = null; // cópia local de atributos/perícias enquanto o jogador clica
  let envio = null;

  const corpo = el('div', { class: 'assistente-corpo' });
  const erros = el('ul', { class: 'assistente-erros', 'aria-live': 'polite' });
  const trilha = el('ol', { class: 'assistente-passos' });
  const voltar = el('button', { class: 'botao', type: 'button' }, 'Voltar');
  const proximo = el('button', { class: 'botao', type: 'button' }, 'Próximo');
  const concluir = el('button', { class: 'botao primario', type: 'button' }, 'Concluir');
  const fechar = el('button', { class: 'botao fino fechar', type: 'button', 'aria-label': 'Fechar o assistente' }, '✕');
  const dialogo = el('dialog', { class: 'assistente painel', 'aria-label': 'Criar personagem' },
    el('header', {}, el('h2', {}, 'Criar personagem'), fechar), trilha, corpo, erros,
    el('footer', { class: 'linha-acoes' }, voltar, proximo, concluir));
  document.body.append(dialogo);

  const ficha = () => obter().fichas.find(f => f.id === fichaId);
  const enviarLocal = campo => {
    clearTimeout(envio);
    envio = setTimeout(() => acao({ tipo: 'ficha.atualizar', fichaId, ficha: { [campo]: { ...local } } }), 250);
  };

  const irPara = n => {
    passo = Math.max(0, Math.min(PASSOS.length - 1, n));
    local = null;
    desenhar();
  };
  voltar.addEventListener('click', () => irPara(passo - 1));
  proximo.addEventListener('click', () => irPara(passo + 1));
  fechar.addEventListener('click', () => dialogo.close());
  concluir.addEventListener('click', () => dialogo.close());

  function desenhar() {
    const f = ficha();
    if (!f) { dialogo.close(); return; }
    limpar(trilha).append(...PASSOS.map((p, i) => el('li', { class: i === passo ? 'atual' : i < passo ? 'feito' : '' },
      el('button', { type: 'button', class: 'link', onclick: () => irPara(i), 'aria-current': i === passo ? 'step' : null }, p))));
    limpar(corpo).append(PASSOS_RENDER[passo](f));
    atualizarErros(f);
    voltar.disabled = passo === 0;
    proximo.hidden = passo === PASSOS.length - 1;
    proximo.textContent = passo === 1 ? 'Pular' : 'Próximo';
  }

  function atualizarErros(f) {
    const lista = f.derivados.errosCriacao;
    limpar(erros).append(...lista.map(e => el('li', {}, e)));
    if (!lista.length) erros.append(el('li', { class: 'ok' }, 'Tudo certo. Pode concluir.'));
    concluir.disabled = lista.length > 0;
  }

  const cartao = (selecionado, titulo, onclick, ...conteudo) => el('button', {
    type: 'button', class: `cartao${selecionado ? ' selecionado' : ''}`, 'aria-pressed': String(selecionado), onclick },
    el('strong', {}, titulo), ...conteudo);

  const PASSOS_RENDER = [
    // Origem
    f => el('div', {},
      el('label', { class: 'campo' }, el('span', {}, 'Nome do personagem'),
        el('input', { value: f.nome, maxlength: 60, oninput: e => {
          clearTimeout(envio);
          envio = setTimeout(() => acao({ tipo: 'ficha.atualizar', fichaId, ficha: { nome: e.target.value } }), 400);
        } })),
      el('p', { class: 'dica' }, 'De onde você veio? A origem dá +1 dado em duas perícias, um contato e uma dívida.'),
      el('div', { class: 'cartoes' }, cat.origens.map(o => cartao(f.origem === o.id, o.nome,
        () => acao({ tipo: 'ficha.atualizar', fichaId, ficha: { origem: o.id } }),
        el('span', {}, o.descricao),
        el('small', {}, `+1 em ${o.pericias.map(p => cat.pericias[p].nome).join(' e ')}`),
        el('small', {}, `Contato: ${o.contato}`), el('small', {}, `Dívida: ${o.divida}`))))),
    // Arquétipo
    f => el('div', {},
      el('p', { class: 'dica' }, 'Um arquétipo preenche atributos, perícias, talento e equipamento de uma vez. Você pode ajustar tudo depois, ou pular e montar do zero.'),
      el('div', { class: 'cartoes' }, cat.arquetipos.map(a => cartao(f.arquetipo === a.id, a.nome,
        () => acao({ tipo: 'ficha.arquetipo', fichaId, arquetipoId: a.id }),
        el('span', {}, a.descricao),
        el('small', {}, Object.entries(a.atributos).map(([k, v]) => `${cat.atributos[k]} ${v}`).join(', ')))))),
    // Atributos
    f => {
      local = local || { ...f.atributos };
      const gasto = () => Object.values(local).reduce((s, v) => s + v - 1, 0);
      const resta = el('p', { class: 'contador-grande' });
      const lista = el('ul', { class: 'distribuir' });
      const redesenhar = () => {
        resta.textContent = `Restam ${9 - gasto()} de 9 pontos`;
        limpar(lista).append(...Object.entries(cat.atributos).map(([id, nome]) => linhaDistribuir(nome, local[id], 1, 4,
          9 - gasto() > 0, n => { local[id] = n; redesenhar(); enviarLocal('atributos'); })));
      };
      redesenhar();
      return el('div', {}, el('p', { class: 'dica' }, 'Todo atributo começa em 1 e vai até 4 na criação. Corpo dá vida e capacidade para implantes; Frieza dá Adrenalina e segura o Ruído.'), resta, lista);
    },
    // Perícias
    f => {
      local = local || { ...f.pericias };
      const gasto = () => Object.values(local).reduce((s, v) => s + v, 0);
      const resta = el('p', { class: 'contador-grande' });
      const grupos = el('div', { class: 'grupos-pericias' });
      const redesenhar = () => {
        resta.textContent = `Restam ${14 - gasto()} de 14 pontos`;
        limpar(grupos).append(...Object.entries(cat.atributos).map(([aid, anome]) => el('section', {},
          el('h3', {}, anome),
          el('ul', { class: 'distribuir' }, Object.entries(cat.pericias).filter(([, p]) => p.atributo === aid).map(([pid, p]) =>
            linhaDistribuir(p.nome, local[pid] || 0, 0, 3, 14 - gasto() > 0,
              n => { local[pid] = n; redesenhar(); enviarLocal('pericias'); }))))));
      };
      redesenhar();
      return el('div', {}, el('p', { class: 'dica' }, 'Perícias vão de 0 a 3 na criação. O pool de uma rolagem é atributo + perícia.'), resta, grupos);
    },
    // Âncoras
    f => {
      const ancoras = [0, 1, 2].map(i => (f.ancoras[i] && f.ancoras[i].nome) || '');
      const salvar = () => {
        clearTimeout(envio);
        envio = setTimeout(() => acao({ tipo: 'ficha.atualizar', fichaId,
          ficha: { ancoras: ancoras.map((nome, i) => ({ nome, laco: (f.ancoras[i] && f.ancoras[i].laco) || 2 })) } }), 400);
      };
      return el('div', {},
        el('p', { class: 'dica' }, 'Âncoras são o que mantém você humano: uma pessoa, um lugar, uma memória. Elas limpam o Ruído que o cromo traz. Dê três.'),
        ...[0, 1, 2].map(i => el('label', { class: 'campo' }, el('span', {}, `Âncora ${i + 1}`),
          el('input', { value: ancoras[i], maxlength: 60, placeholder: ['Minha irmã, Lupe', 'O bar do Paco', 'A primeira guitarra'][i],
            oninput: e => { ancoras[i] = e.target.value; salvar(); } }))));
    },
    // Talento
    f => el('div', {},
      el('p', { class: 'dica' }, 'Escolha 1 talento Pivete. Talentos de tier maior se compram depois com XP.'),
      el('div', { class: 'cartoes' }, cat.talentos.filter(t => t.tier === 'Pivete').map(t => cartao(f.talentos.includes(t.id), t.nome,
        () => acao({ tipo: 'ficha.atualizar', fichaId, ficha: { talentos: [t.id] } }),
        el('small', {}, cat.atributos[t.atributo]), el('span', {}, t.efeito))))),
    // Equipamento
    f => {
      const origem = cat.origens.find(o => o.id === f.origem);
      const nome = id => (cat.armas.find(x => x.id === id) || cat.armaduras.find(x => x.id === id) || cat.implantes.find(x => x.id === id) || { nome: id }).nome;
      const temItem = id => f.armas.includes(id) || f.armadura === id || f.implantes.includes(id);
      const pegar = id => {
        if (cat.armas.some(a => a.id === id)) acao({ tipo: 'ficha.atualizar', fichaId, ficha: { armas: [...f.armas, id] } });
        else if (cat.armaduras.some(a => a.id === id)) acao({ tipo: 'ficha.atualizar', fichaId, ficha: { armadura: id } });
        else acao({ tipo: 'ficha.implante', fichaId, implanteId: id, instalar: true });
      };
      return el('div', {},
        el('p', { class: 'dica' }, 'O que você leva para a rua. Dá para trocar tudo depois nas abas Equipamento e Ciberware.'),
        el('ul', { class: 'lista-simples' },
          el('li', {}, 'Armas: ', f.armas.length ? f.armas.map(nome).join(', ') : 'só os punhos'),
          el('li', {}, 'Armadura: ', f.armadura ? nome(f.armadura) : 'nenhuma'),
          el('li', {}, 'Implantes: ', f.implantes.length ? f.implantes.map(nome).join(', ') : 'nenhum')),
        origem ? el('section', { class: 'bloco' }, el('h3', {}, `Da origem ${origem.nome}`),
          el('div', { class: 'linha-acoes' }, origem.equipamento.map(id => el('button', { class: 'botao fino', type: 'button',
            disabled: temItem(id), onclick: () => pegar(id) }, temItem(id) ? `${nome(id)} ✔` : `Pegar ${nome(id)}`)))) : null);
    },
  ];

  const desassinar = assinar(() => {
    if (!dialogo.open) return;
    const f = ficha();
    if (!f) return;
    // Nos passos de distribuir, só atualiza os erros (a cópia local manda).
    if (local) atualizarErros(f);
    else if (!corpo.contains(document.activeElement) || !document.activeElement.matches('input')) desenhar();
    else atualizarErros(f);
  });
  dialogo.addEventListener('close', () => { desassinar(); dialogo.remove(); });
  dialogo.showModal();
  desenhar();
}

function linhaDistribuir(nome, valor, min, max, podeSubir, mudar) {
  return el('li', {},
    el('span', { class: 'p-nome' }, nome),
    el('button', { class: 'botao fino', type: 'button', disabled: valor <= min, 'aria-label': `Diminuir ${nome}`, onclick: () => mudar(valor - 1) }, '−'),
    el('span', { class: 'valor num', 'aria-live': 'polite' }, valor),
    el('button', { class: 'botao fino', type: 'button', disabled: valor >= max || !podeSubir, 'aria-label': `Aumentar ${nome}`, onclick: () => mudar(valor + 1) }, '+'));
}
