import { el, limpar } from './dom.js';
import { acao } from './api.js';
import { assinar } from './estado.js';
import { registrarPainel } from './mesa.js';
import { corFerimento, estadoToken } from './mapa.js';

registrarPainel('iniciativa', montarIniciativa);

function montarIniciativa(alvo) {
  const titulo = el('h2', {}, 'Iniciativa');
  const rodada = el('p', { class: 'rodada' });
  const lista = el('ol', { class: 'lista-iniciativa' });
  const vazio = el('p', { class: 'vazio' });
  const botoes = el('div', { class: 'linha-acoes' });
  alvo.append(titulo, rodada, lista, vazio, botoes);

  assinar(v => {
    const ini = v.iniciativa;
    const mestre = v.eu && v.eu.mestre;
    const emCombate = ini.ordem.length > 0;
    rodada.hidden = !emCombate;
    rodada.textContent = `Rodada ${ini.rodada}`;
    vazio.hidden = emCombate;
    vazio.textContent = mestre ? 'Sem combate. Ponha os tokens no mapa e clique em Montar.' : 'Sem combate agora.';

    let minhaVez = false;
    limpar(lista).append(...ini.ordem.map((id, i) => {
      const t = v.tokens.find(x => x.id === id);
      if (!t) return el('li', { class: i === ini.indice ? 'atual' : '' }, el('span', { class: 'i-nome' }, '???'));
      const est = estadoToken(v, t);
      if (i === ini.indice && t.tipo === 'pc') {
        const f = v.fichas.find(x => x.id === t.refId);
        minhaVez = !!f && f.donoId === v.eu.id;
      }
      const marcas = [];
      if (est.caido) marcas.push(t.tipo === 'pc' ? 'morto' : 'caído');
      else if (est.morrendo) marcas.push('morrendo');
      if (t.oculto) marcas.push('escondido');
      return el('li', { class: `${i === ini.indice ? 'atual' : ''}${est.caido ? ' caido' : ''}`,
        'aria-current': i === ini.indice ? 'true' : null },
        el('span', { class: 'i-cor', style: { background: t.cor } }),
        el('span', { class: 'i-nome' }, est.nome, marcas.length ? el('small', {}, ` (${marcas.join(', ')})`) : null),
        el('span', { class: 'i-ferimento', title: `${Math.round(est.fracao * 100)}% ferido` },
          el('span', { style: { width: `${Math.round(Math.min(1, est.fracao) * 100)}%`, background: corFerimento(est.fracao) } })));
    }));

    limpar(botoes).append(...[
      mestre ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'iniciativa.montar' }) },
        emCombate ? 'Remontar' : 'Montar') : null,
      emCombate && (mestre || minhaVez) ? el('button', { class: 'botao fino primario', type: 'button',
        onclick: () => acao({ tipo: 'iniciativa.avancar' }) }, minhaVez && !mestre ? 'Terminar minha vez' : 'Avançar') : null,
      emCombate && mestre ? el('button', { class: 'botao fino', type: 'button', onclick: () => acao({ tipo: 'iniciativa.limpar' }) }, 'Limpar') : null].filter(Boolean));
  });
}
