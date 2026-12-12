import { el, limpar } from './dom.js';
import { criarMesa, entrarMesa, toast, textoConvite, copiar } from './api.js';
import { abrirMesa } from './mesa.js';

export function mostrarInicio(raiz, codigoSugerido = '') {
  limpar(raiz);
  document.body.classList.remove('na-mesa');

  const campo = (rotulo, attrs) => el('label', { class: 'campo' }, el('span', {}, rotulo), el('input', attrs));

  const fCriar = el('form', { class: 'painel canhoto inicio-bloco', 'aria-labelledby': 't-criar' },
    el('h2', { id: 't-criar' }, 'Mesa rápida'),
    el('p', { class: 'dica' }, 'Você vira o mestre e recebe um convite para mandar aos amigos.'),
    campo('Seu nome', { name: 'nomeJogador', required: true, maxlength: 40, autocomplete: 'nickname' }),
    el('details', { class: 'mais-opcoes' },
      el('summary', {}, 'Mais opções'),
      campo('Nome da mesa', { name: 'nome', maxlength: 60, placeholder: 'Noites de Watson' }),
      campo('Senha de mestre (opcional)', { name: 'senha', type: 'password', autocomplete: 'new-password' }),
      el('p', { class: 'dica' }, 'Sem senha, a mesa cria uma de 4 palavras para você.')),
    el('button', { class: 'botao primario', type: 'submit' }, 'Criar mesa'));

  const fEntrar = el('form', { class: 'painel inicio-bloco', 'aria-labelledby': 't-entrar' },
    el('h2', { id: 't-entrar' }, 'Entrar numa mesa'),
    el('p', { class: 'dica' }, 'Abriu pelo convite? O código já está aqui. É só pôr o seu nome.'),
    campo('Código da mesa', { name: 'codigo', required: true, maxlength: 6, value: codigoSugerido,
      class: 'codigo', autocapitalize: 'characters', spellcheck: 'false' }),
    campo('Seu nome', { name: 'nome', required: true, maxlength: 40, autocomplete: 'nickname' }),
    el('details', { class: 'mais-opcoes' },
      el('summary', {}, 'Sou o mestre'),
      campo('Senha de mestre', { name: 'senha', type: 'password', autocomplete: 'current-password' })),
    el('button', { class: 'botao', type: 'submit' }, 'Entrar'));

  const enviar = (form, fn, depois) => form.addEventListener('submit', async ev => {
    ev.preventDefault();
    const botao = form.querySelector('button[type=submit]');
    botao.disabled = true;
    try {
      const d = Object.fromEntries(new FormData(form));
      depois(await fn(d));
    } catch (e) {
      toast(e.message, 'erro');
    } finally {
      botao.disabled = false;
    }
  });
  const abrir = r => abrirMesa(raiz, r);
  enviar(fCriar, d => criarMesa(d.nome || '', d.senha || '', d.nomeJogador),
    r => (r.senhaGerada ? mostrarSenha(raiz, r) : abrir(r)));
  enviar(fEntrar, d => entrarMesa(d.codigo, d.nome, d.senha), abrir);

  raiz.append(el('main', { class: 'inicio' },
    el('header', { class: 'lambe' },
      el('h1', { class: 'logo' }, 'Cromo & Alma'),
      el('p', { class: 'subtitulo' }, 'Um RPG de rua sobre o preço de cada implante. Livro, fichas e mesa virtual num lugar só.')),
    el('div', { class: 'inicio-colunas' }, fCriar, fEntrar)));
  if (codigoSugerido) fEntrar.querySelector('input[name=nome]').focus();
}

/** Logo depois de criar: a senha aparece uma vez, com o convite pronto. */
function mostrarSenha(raiz, r) {
  const copiarCom = (texto, aviso) => async () =>
    toast(await copiar(texto) ? aviso : 'Não consegui copiar; selecione e copie à mão.');
  const ir = el('button', { class: 'botao', type: 'button' }, 'Ir para a mesa');
  ir.addEventListener('click', () => abrirMesa(raiz, r));
  const bSenha = el('button', { class: 'botao fino', type: 'button' }, 'Copiar senha');
  bSenha.addEventListener('click', copiarCom(r.senhaGerada, 'Senha copiada'));
  const bConvite = el('button', { class: 'botao primario', type: 'button' }, 'Copiar convite');
  bConvite.addEventListener('click', copiarCom(textoConvite(r.codigo), 'Convite copiado'));
  limpar(raiz).append(el('main', { class: 'inicio' },
    el('section', { class: 'painel canhoto inicio-bloco pronta', 'aria-labelledby': 't-pronta' },
      el('h2', { id: 't-pronta' }, 'Mesa criada'),
      el('p', {}, 'Sua senha de mestre:'),
      el('p', { class: 'senha-gerada' }, r.senhaGerada),
      el('p', { class: 'dica' }, 'Guarde a senha: é com ela que você volta como mestre em outro computador.'),
      el('div', { class: 'form-inline' }, bSenha, bConvite),
      el('p', { class: 'dica convite' }, textoConvite(r.codigo)),
      ir)));
  bConvite.focus();
}
