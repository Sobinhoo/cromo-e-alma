import { el, limpar } from './dom.js';
import { acao, toast } from './api.js';
import { registrarAba, mostrarAba } from './mesa.js';
import { render, ancora } from './markdown.js';

registrarAba('livro', 'Livro', montarLivro);

let indice = null;
const capitulos = new Map();

async function carregarIndice() {
  if (!indice) {
    const r = await fetch('/livro/indice.json');
    if (!r.ok) throw new Error('Não consegui abrir o índice do livro');
    indice = await r.json();
  }
  return indice;
}

async function capitulo(arquivo) {
  if (!capitulos.has(arquivo)) {
    const r = await fetch(`/livro/${encodeURIComponent(arquivo)}.md`);
    if (!r.ok) throw new Error('Capítulo não encontrado');
    capitulos.set(arquivo, await r.text());
  }
  return capitulos.get(arquivo);
}

const semAcento = t => t.toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');

/** "#livro/<arquivo>/<ancora>" -> { arquivo, ancora } */
function lerHash() {
  const m = decodeURIComponent(location.hash).match(/^#livro\/([^/]+)(?:\/(.*))?$/);
  return m ? { arquivo: m[1], ancora: m[2] || '' } : null;
}

export function montarLivro(alvo) {
  const busca = el('input', { type: 'search', class: 'livro-busca', placeholder: 'Buscar no livro', 'aria-label': 'Buscar no livro' });
  const botaoCheia = el('button', { class: 'botao fino', type: 'button', 'aria-pressed': 'false' }, 'Tela cheia');
  const sumario = el('nav', { class: 'livro-sumario', 'aria-label': 'Sumário do livro' });
  const texto = el('article', { class: 'livro-texto markdown', tabindex: '-1' });
  const livro = el('div', { class: 'livro' },
    el('div', { class: 'livro-barra' }, busca, botaoCheia),
    el('div', { class: 'livro-corpo' }, sumario, texto));
  alvo.append(livro);
  let aberto = null;

  // Em tela cheia o livro sai do painel (o recorte chanfrado do painel cortaria tudo) e volta depois.
  const alternarCheia = ligar => {
    // Guarda o primeiro bloco visível: a largura muda e o texto se reorganiza, então pixels não servem.
    const topo = Math.max(texto.getBoundingClientRect().top, 0);
    const visivel = [...texto.children].find(b => b.getBoundingClientRect().bottom > topo + 1);
    if (ligar) document.body.append(livro);
    else alvo.append(livro);
    livro.classList.toggle('tela-cheia', ligar);
    if (visivel) visivel.scrollIntoView({ block: 'start' });
    if (ligar) texto.focus();
    botaoCheia.setAttribute('aria-pressed', String(ligar));
    botaoCheia.textContent = ligar ? 'Sair da tela cheia' : 'Tela cheia';
  };
  botaoCheia.addEventListener('click', () => alternarCheia(!livro.classList.contains('tela-cheia')));
  livro.addEventListener('keydown', ev => { if (ev.key === 'Escape' && livro.classList.contains('tela-cheia')) alternarCheia(false); });

  const desenharSumario = (titulosAbertos = []) => {
    limpar(sumario).append(el('ol', {}, indice.map(c => el('li', { class: c.arquivo === aberto ? 'atual' : '' },
      el('a', { href: `#livro/${c.arquivo}`, 'aria-current': c.arquivo === aberto ? 'page' : null }, c.titulo),
      c.arquivo === aberto && titulosAbertos.length ? el('ul', {}, titulosAbertos.map(h =>
        el('li', {}, el('a', { href: `#livro/${c.arquivo}/${h.id}` }, h.texto)))) : null))));
  };

  const abrir = async (arquivo, alvoAncora = '') => {
    await carregarIndice();
    if (!indice.some(c => c.arquivo === arquivo)) arquivo = indice[0].arquivo;
    try {
      if (aberto !== arquivo) {
        texto.innerHTML = render(await capitulo(arquivo));
        aberto = arquivo;
        texto.scrollTop = 0;
      }
    } catch (e) {
      limpar(texto).append(el('p', { class: 'alerta' }, e.message));
      return;
    }
    desenharSumario([...texto.querySelectorAll('h2')].map(h => ({ id: h.id, texto: h.textContent })));
    const destino = alvoAncora && texto.querySelector(`#${CSS.escape(alvoAncora)}`);
    if (destino) destino.scrollIntoView({ block: 'start' });
    else if (!alvoAncora) texto.scrollTop = 0;
  };

  // Botões [[rolar ...]] mandam o comando para o chat da mesa.
  texto.addEventListener('click', async ev => {
    const b = ev.target.closest('button.rolar');
    if (!b) return;
    b.disabled = true;
    if (await acao({ tipo: 'chat', texto: `/r ${b.dataset.cmd}` })) toast(`🎲 Rolado: ${b.dataset.cmd}`);
    b.disabled = false;
  });

  // Busca em todos os capítulos (carrega os que faltam na primeira busca).
  let espera = null;
  busca.addEventListener('input', () => {
    clearTimeout(espera);
    espera = setTimeout(async () => {
      const termo = busca.value.trim();
      if (termo.length < 3) { if (aberto) abrir(aberto); return; }
      await carregarIndice();
      const alvoBusca = semAcento(termo);
      const resultados = [];
      for (const c of indice) {
        let md;
        try { md = await capitulo(c.arquivo); } catch { continue; }
        let titulo = '';
        for (const linha of md.split('\n')) {
          const h = linha.match(/^#{1,4}\s+(.*)$/);
          if (h) titulo = h[1];
          const pos = semAcento(linha).indexOf(alvoBusca);
          if (pos >= 0 && resultados.length < 40) {
            const ini = Math.max(0, pos - 50);
            resultados.push({ c, titulo, trecho: (ini > 0 ? '…' : '') + linha.slice(ini, pos + termo.length + 70).replace(/[#*`>|[\]]/g, '') + '…' });
          }
        }
      }
      aberto = null;
      limpar(texto).append(
        el('h2', {}, `Busca: "${termo}"`),
        resultados.length ? el('ul', { class: 'resultados-busca' }, resultados.map(r => el('li', {},
          el('a', { href: `#livro/${r.c.arquivo}/${ancora(r.titulo)}` }, r.c.titulo, r.titulo && r.titulo !== r.c.titulo ? ` / ${r.titulo}` : ''),
          el('p', {}, r.trecho))))
          : el('p', { class: 'vazio' }, 'Nada encontrado. Tente outra palavra.'));
      desenharSumario();
    }, 250);
  });

  const seguirHash = () => {
    const h = lerHash();
    if (!h) return;
    mostrarAba('livro');
    busca.value = '';
    abrir(h.arquivo, h.ancora);
  };
  window.addEventListener('hashchange', seguirHash);
  // Clicar de novo num link para o lugar em que já se está não muda o hash: abre assim mesmo.
  livro.addEventListener('click', ev => {
    const a = ev.target.closest('a[href^="#livro/"]');
    if (a && a.getAttribute('href') === location.hash) { ev.preventDefault(); seguirHash(); }
  });
  carregarIndice().then(() => (lerHash() ? seguirHash() : abrir(indice[0].arquivo))).catch(e => {
    limpar(texto).append(el('p', { class: 'alerta' }, e.message));
  });
}
