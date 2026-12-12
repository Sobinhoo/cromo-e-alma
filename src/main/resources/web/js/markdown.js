// Conversor de Markdown do livro e dos shards. Puro texto (roda no node para os testes).
// Todo o texto é escapado antes de virar HTML; só as marcações abaixo geram tags:
//   # a ####  títulos com âncora        **negrito**  *itálico*  `código`
//   - e 1.    listas                    > citação    ---  linha   | a | b |  tabela
//   [texto](#capitulo/ancora) link interno, [texto](https://...) link externo
//   [[rolar 6d6 dif 2 cromo 1]]  botão que rola na mesa
//   :::spoiler Título ... :::    trecho escondido     :::quadro ... :::  caixa de destaque

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
export function escapar(t) {
  return String(t).replace(/[&<>"']/g, c => ESCAPES[c]);
}

export function ancora(texto) {
  return String(texto).toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '')
    .replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}

const LISTA = /^\s*([-*+]|\d+[.)])\s+/;
const BLOCO_ESPECIAL = /^(#{1,4}\s|\s*>|\s*\||\s*([-*+]|\d+[.)])\s+|\s*(-{3,}|\*{3,})\s*$|:::)/;

/** Markdown -> HTML (string). opcoes.deslocarTitulos desce o nível dos títulos (útil dentro de um shard). */
export function render(md, opcoes = {}) {
  const linhas = String(md || '').replace(/\r\n?/g, '\n').split('\n');
  const saida = [];
  let i = 0;
  while (i < linhas.length) {
    const linha = linhas[i];
    let m;
    if (!linha.trim()) { i++; continue; }
    if ((m = linha.match(/^:::(spoiler|quadro)\s*(.*)$/))) {
      const tipo = m[1];
      const titulo = m[2].trim();
      const dentro = [];
      i++;
      let nivel = 1;
      while (i < linhas.length) {
        if (/^:::(spoiler|quadro)/.test(linhas[i])) nivel++;
        else if (/^:::\s*$/.test(linhas[i]) && --nivel === 0) break;
        dentro.push(linhas[i++]);
      }
      i++;
      const corpo = render(dentro.join('\n'), opcoes);
      saida.push(tipo === 'spoiler'
        ? `<details class="spoiler"><summary>${inline(titulo || 'Spoiler')}</summary>${corpo}</details>`
        : `<aside class="quadro">${titulo ? `<p class="quadro-titulo">${inline(titulo)}</p>` : ''}${corpo}</aside>`);
    } else if ((m = linha.match(/^(#{1,4})\s+(.*)$/))) {
      const nivel = Math.min(6, m[1].length + (opcoes.deslocarTitulos || 0));
      saida.push(`<h${nivel} id="${ancora(m[2])}">${inline(m[2])}</h${nivel}>`);
      i++;
    } else if (/^\s*(-{3,}|\*{3,})\s*$/.test(linha)) {
      saida.push('<hr>');
      i++;
    } else if (/^\s*>/.test(linha)) {
      const bloco = [];
      while (i < linhas.length && /^\s*>/.test(linhas[i])) bloco.push(linhas[i++].replace(/^\s*>\s?/, ''));
      saida.push(`<blockquote>${render(bloco.join('\n'), opcoes)}</blockquote>`);
    } else if (/^\s*\|/.test(linha)) {
      const bloco = [];
      while (i < linhas.length && /^\s*\|/.test(linhas[i])) bloco.push(linhas[i++]);
      saida.push(tabela(bloco));
    } else if (LISTA.test(linha)) {
      const ordenada = /^\s*\d/.test(linha);
      const itens = [];
      while (i < linhas.length && LISTA.test(linhas[i])) itens.push(`<li>${inline(linhas[i++].replace(LISTA, ''))}</li>`);
      saida.push(ordenada ? `<ol>${itens.join('')}</ol>` : `<ul>${itens.join('')}</ul>`);
    } else {
      const bloco = [linha.trim()];
      i++;
      while (i < linhas.length && linhas[i].trim() && !BLOCO_ESPECIAL.test(linhas[i])) bloco.push(linhas[i++].trim());
      saida.push(`<p>${inline(bloco.join(' '))}</p>`);
    }
  }
  return saida.join('\n');
}

function tabela(linhas) {
  const celulas = l => l.trim().replace(/^\||\|$/g, '').split('|').map(c => c.trim());
  // A linha separadora (| --- | :-: |) só tem barras, traços, dois-pontos e espaços.
  const [cabeca, ...resto] = linhas.filter(l => !/^[\s|:-]+$/.test(l));
  const th = celulas(cabeca).map(c => `<th scope="col">${inline(c)}</th>`).join('');
  const trs = resto.map(l => `<tr>${celulas(l).map(c => `<td>${inline(c)}</td>`).join('')}</tr>`).join('');
  return `<div class="tabela-rolavel"><table class="tabela"><thead><tr>${th}</tr></thead><tbody>${trs}</tbody></table></div>`;
}

/** Marcações dentro de uma linha. O texto entre elas é escapado. */
function inline(texto) {
  const re = /(\[\[rolar\s+([^\]]+)\]\])|(`[^`]+`)|(\*\*[^*]+\*\*)|(\*[^*\s][^*]*\*)|(\[[^\]]+\]\([^)\s]+\))/g;
  let html = '';
  let ultimo = 0;
  let m;
  while ((m = re.exec(texto))) {
    html += escapar(texto.slice(ultimo, m.index));
    const t = m[0];
    if (m[1]) {
      const cmd = m[2].trim();
      html += `<button type="button" class="rolar" data-cmd="${escapar(cmd)}" title="Rolar na mesa">🎲 ${escapar(cmd)}</button>`;
    } else if (m[3]) html += `<code>${escapar(t.slice(1, -1))}</code>`;
    else if (m[4]) html += `<strong>${inline(t.slice(2, -2))}</strong>`;
    else if (m[5]) html += `<em>${inline(t.slice(1, -1))}</em>`;
    else {
      const [, rotulo, url] = t.match(/^\[([^\]]+)\]\(([^)\s]+)\)$/);
      if (/^https?:\/\//i.test(url)) {
        html += `<a href="${escapar(url)}" target="_blank" rel="noopener noreferrer">${inline(rotulo)}</a>`;
      } else if (url.startsWith('#')) {
        const alvo = url.startsWith('#livro/') ? url : `#livro/${url.slice(1)}`;
        html += `<a href="${escapar(alvo)}">${inline(rotulo)}</a>`;
      } else {
        html += inline(rotulo);
      }
    }
    ultimo = m.index + t.length;
  }
  return html + escapar(texto.slice(ultimo));
}

/** No navegador: Markdown -> fragmento do DOM pronto para inserir. */
export function renderMarkdown(texto, opcoes = {}) {
  const t = document.createElement('template');
  t.innerHTML = render(texto, opcoes);
  return t.content;
}
