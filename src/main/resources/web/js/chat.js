import { el, limpar } from './dom.js';
import { acao } from './api.js';
import { assinar } from './estado.js';
import { renderRolagem } from './dados-ui.js';

/** Monta o chat dentro de `alvo`. `aoNovo(qtd)` avisa quantas mensagens chegaram (para a aba). */
export function montarChat(alvo, aoNovo = () => {}) {
  const lista = el('ol', { class: 'chat-lista', 'aria-live': 'polite', 'aria-label': 'Mensagens' });
  const entrada = el('textarea', { class: 'chat-entrada', rows: 2, maxlength: 2000,
    placeholder: 'Escreva e aperte Enter', 'aria-label': 'Mensagem' });
  const dica = el('p', { class: 'dica' },
    'Rolar: ', el('code', {}, '/r 7d6 dif 2 cromo 2'), ' (7 dados, dificuldade 2, 2 deles de cromo). ',
    'Rolagem secreta: ', el('code', {}, '/rs 3d6'), '.');
  const form = el('form', { class: 'chat-form' }, entrada,
    el('button', { class: 'botao', type: 'submit' }, 'Enviar'));
  limpar(alvo).append(lista, form, dica);

  const enviar = async () => {
    const texto = entrada.value.trim();
    if (!texto) return;
    entrada.disabled = true;
    const ok = await acao({ tipo: 'chat', texto });
    entrada.disabled = false;
    if (ok) entrada.value = '';
    entrada.focus();
  };
  form.addEventListener('submit', ev => { ev.preventDefault(); enviar(); });
  entrada.addEventListener('keydown', ev => {
    if (ev.key === 'Enter' && !ev.shiftKey) { ev.preventDefault(); enviar(); }
  });

  const vistos = new Set();
  let primeira = true;
  assinar(v => {
    const perto = lista.scrollHeight - lista.scrollTop - lista.clientHeight < 80;
    const ids = new Set(v.chat.map(m => m.id));
    for (const li of [...lista.children]) if (!ids.has(li.dataset.id)) li.remove();
    let novos = 0;
    for (const m of v.chat) {
      if (vistos.has(m.id)) continue;
      vistos.add(m.id);
      lista.append(renderMensagem(m, v, !primeira));
      if (!primeira) novos++;
    }
    primeira = false;
    if (novos) aoNovo(novos);
    if (perto || novos) lista.scrollTop = lista.scrollHeight;
  });
}

function renderMensagem(m, v, nova) {
  const meu = v.eu && m.autorId === v.eu.id;
  const hora = new Date(m.quando).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
  const cab = el('p', { class: 'chat-cab' },
    el('strong', {}, m.autorNome || '—'), ' ',
    m.secreta ? el('span', { class: 'tag tag-secreta' }, 'secreta') : null,
    el('time', { datetime: new Date(m.quando).toISOString() }, hora));
  let corpo;
  if (m.tipo === 'rolagem') corpo = renderRolagem(m, nova);
  else corpo = el('p', { class: 'chat-texto' }, m.texto);
  return el('li', { class: `chat-msg msg-${m.tipo}${meu ? ' meu' : ''}`, 'data-id': m.id },
    m.tipo === 'sistema' ? null : cab, corpo);
}
