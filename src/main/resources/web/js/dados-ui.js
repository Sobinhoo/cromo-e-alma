import { el } from './dom.js';

/** Desenha uma rolagem do Pool de Rua. `nova` liga a animação de chegada. */
export function renderRolagem(msg, nova = false) {
  const r = msg.rolagem || {};
  const normais = r.normais || [];
  const cromo = r.cromo || [];
  const dados = el('div', { class: 'dados', 'aria-label': descrever(r) });
  for (const d of normais) {
    const acerto = r.desesperada ? d === 6 : d >= 5;
    dados.append(el('span', { class: `dado${acerto ? ' acerto' : ''}`, title: acerto ? 'acerto' : 'falha' }, d));
  }
  for (const d of cromo) {
    const cls = d === 6 ? ' acerto duplo' : d === 5 ? ' acerto' : d === 1 ? ' ruido' : '';
    const titulo = d === 6 ? 'cromo: vale 2 acertos' : d === 5 ? 'cromo: acerto' : d === 1 ? 'cromo: +1 Ruído' : 'cromo';
    dados.append(el('span', { class: `dado cromo${cls}`, title: titulo }, d));
  }

  const resumo = el('p', { class: 'resumo' });
  const acertos = r.acertos ?? 0;
  const txtAcertos = `${acertos} ${acertos === 1 ? 'acerto' : 'acertos'}`;
  if ((r.dificuldade ?? 0) > 0) {
    resumo.append(
      el('span', { class: 'num' }, txtAcertos), ` vs dif ${r.dificuldade} → margem `,
      el('span', { class: 'num' }, r.margem),
      el('span', { class: r.sucesso ? 'sucesso' : 'falhou' }, r.sucesso ? ' ✔' : ' ✘'));
  } else {
    resumo.append(el('span', { class: 'num' }, txtAcertos));
  }
  const extras = el('p', { class: 'extras' });
  if (r.desesperada) extras.append(el('span', { class: 'tag' }, 'rolagem desesperada: só o 6 acerta'));
  if (r.complicacao) extras.append(el('span', { class: 'tag tag-alerta' }, 'complicação'));
  if (r.ruidoGerado > 0) extras.append(el('span', { class: 'tag tag-ruido' }, `+${r.ruidoGerado} Ruído`));

  return el('div', { class: `rolagem${nova ? ' glitch' : ''}${r.sucesso ? ' ok' : ''}` },
    el('p', { class: 'rotulo' }, r.rotulo || msg.texto || 'Rolagem'),
    dados, resumo, extras.childNodes.length ? extras : null);
}

function descrever(r) {
  const n = (r.normais || []).join(', ');
  const c = (r.cromo || []).join(', ');
  return `Dados: ${n || 'nenhum'}${c ? `; cromo: ${c}` : ''}. ${r.acertos} acertos.`;
}
