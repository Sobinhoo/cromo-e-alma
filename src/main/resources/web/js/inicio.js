import { el, limpar } from './dom.js';
import { criarMesa, entrarMesa, toast } from './api.js';
import { abrirMesa } from './mesa.js';

export function mostrarInicio(raiz, codigoSugerido = '') {
  limpar(raiz);
  document.body.classList.remove('na-mesa');

  const campo = (rotulo, attrs) => el('label', { class: 'campo' }, el('span', {}, rotulo), el('input', attrs));

  const fCriar = el('form', { class: 'painel inicio-bloco', 'aria-labelledby': 't-criar' },
    el('h2', { id: 't-criar' }, 'Criar uma mesa'),
    el('p', { class: 'dica' }, 'Você vira o mestre. Depois, passe o código da mesa para os seus amigos.'),
    campo('Nome da mesa', { name: 'nome', required: true, maxlength: 60, placeholder: 'Noites de Watson' }),
    campo('Seu nome', { name: 'nomeJogador', required: true, maxlength: 40, autocomplete: 'nickname' }),
    campo('Senha de mestre', { name: 'senha', type: 'password', required: true, autocomplete: 'new-password' }),
    el('p', { class: 'dica' }, 'Guarde a senha: é com ela que você volta como mestre em outro computador.'),
    el('button', { class: 'botao primario', type: 'submit' }, 'Criar mesa'));

  const fEntrar = el('form', { class: 'painel inicio-bloco', 'aria-labelledby': 't-entrar' },
    el('h2', { id: 't-entrar' }, 'Entrar numa mesa'),
    el('p', { class: 'dica' }, 'Use o código de 6 letras que o mestre te passou.'),
    campo('Código da mesa', { name: 'codigo', required: true, maxlength: 6, value: codigoSugerido,
      class: 'codigo', autocapitalize: 'characters', spellcheck: 'false' }),
    campo('Seu nome', { name: 'nome', required: true, maxlength: 40, autocomplete: 'nickname' }),
    campo('Senha de mestre (só se você for o mestre)', { name: 'senha', type: 'password', autocomplete: 'current-password' }),
    el('button', { class: 'botao', type: 'submit' }, 'Entrar'));

  const enviar = (form, fn) => form.addEventListener('submit', async ev => {
    ev.preventDefault();
    const botao = form.querySelector('button');
    botao.disabled = true;
    try {
      const d = Object.fromEntries(new FormData(form));
      const r = await fn(d);
      abrirMesa(raiz, r);
    } catch (e) {
      toast(e.message, 'erro');
    } finally {
      botao.disabled = false;
    }
  });
  enviar(fCriar, d => criarMesa(d.nome, d.senha, d.nomeJogador));
  enviar(fEntrar, d => entrarMesa(d.codigo, d.nome, d.senha));

  raiz.append(el('main', { class: 'inicio' },
    el('header', { class: 'inicio-topo' },
      el('h1', { class: 'logo', 'data-texto': 'Cromo & Alma' }, 'Cromo & Alma'),
      el('p', { class: 'subtitulo' }, 'Um RPG de rua sobre o preço de cada implante. Livro, fichas e mesa virtual num lugar só.')),
    el("div", { class: "inicio-colunas" }, fCriar, fEntrar)));
}
