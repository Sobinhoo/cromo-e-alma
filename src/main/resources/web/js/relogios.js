import { el, limpar } from './dom.js';
import { assinar } from './estado.js';
import { registrarPainel } from './mesa.js';

registrarPainel('relogios', montarFaixa);

/** Desenha um relógio como fileira de segmentos. */
export function segmentos(r) {
  const fila = el('span', { class: 'segmentos', role: 'meter', 'aria-valuemin': 0, 'aria-valuemax': r.segmentos,
    'aria-valuenow': r.preenchidos, 'aria-label': `${r.nome}: ${r.preenchidos} de ${r.segmentos}` });
  for (let i = 0; i < r.segmentos; i++) fila.append(el('span', { class: `seg${i < r.preenchidos ? ' cheio' : ''}` }));
  return fila;
}

/** Faixa no alto da coluna direita com os relógios que a pessoa pode ver. */
function montarFaixa(alvo) {
  assinar(v => {
    limpar(alvo).append(...v.relogios.map(r => el('div', { class: `relogio${r.oculto ? ' oculto' : ''}${r.preenchidos >= r.segmentos ? ' completo' : ''}` },
      el('span', { class: 'r-nome' }, r.nome, r.oculto ? el('small', {}, ' (só você vê)') : null,
        r.contagemPorTurno > 0 ? el('small', {}, ` (${r.contagemPorTurno} ${r.contagemPorTurno === 1 ? 'turno' : 'turnos'})`) : null),
      segmentos(r))));
    alvo.hidden = v.relogios.length === 0;
  });
}
