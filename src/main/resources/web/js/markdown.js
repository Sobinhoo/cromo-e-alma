// Markdown simples montado como elementos do DOM (nunca innerHTML), então texto de jogadores não vira código.
// Suporta: # títulos, parágrafos, listas (- e 1.), > citação, --- linha, tabelas com |, `código`,
// **negrito**, *itálico* e [link](#ancora) ou [link](https://...).

import { el } from './dom.js';

export function renderMarkdown(texto, opcoes = {}) {
  const frag = document.createDocumentFragment();
  const linhas = String(texto || '').replace(/\r\n?/g, '\n').split('\n');
  let i = 0;
  while (i < linhas.length) {
    const linha = linhas[i];
    if (!linha.trim()) { i++; continue; }
    let m;
    if ((m = linha.match(/^(#{1,4})\s+(.*)$/))) {
      const nivel = Math.min(6, m[1].length + (opcoes.deslocarTitulos || 0));
      const h = el(`h${nivel}`, {}, ...inline(m[2]));
      h.id = ancora(m[2]);
      frag.append(h);
      i++;
    } else if (/^\s*(-{3,}|\*{3,})\s*$/.test(linha)) {
      frag.append(el('hr'));
      i++;
    } else if (/^\s*>/.test(linha)) {
      const bloco = [];
      while (i < linhas.length && /^\s*>/.test(linhas[i])) bloco.push(linhas[i++].replace(/^\s*>\s?/, ''));
      const q = el('blockquote');
      q.append(renderMarkdown(bloco.join('\n'), opcoes));
      frag.append(q);
    } else if (/^\s*\|/.test(linha)) {
      const bloco = [];
      while (i < linhas.length && /^\s*\|/.test(linhas[i])) bloco.push(linhas[i++]);
      frag.append(tabela(bloco));
    } else if (/^\s*([-*+]|\d+[.)])\s+/.test(linha)) {
      const ordenada = /^\s*\d/.test(linha);
      const lista = el(ordenada ? 'ol' : 'ul');
      while (i < linhas.length && /^\s*([-*+]|\d+[.)])\s+/.test(linhas[i])) {
        lista.append(el('li', {}, ...inline(linhas[i].replace(/^\s*([-*+]|\d+[.)])\s+/, ''))));
        i++;
      }
      frag.append(lista);
    } else {
      const bloco = [];
      while (i < linhas.length && linhas[i].trim() && !/^(#{1,4}\s|\s*>|\s*\||\s*([-*+]|\d+[.)])\s+|\s*-{3,}\s*$)/.test(linhas[i])) {
        bloco.push(linhas[i++].trim());
      }
      frag.append(el('p', {}, ...inline(bloco.join(' '))));
    }
  }
  return frag;
}

export function ancora(texto) {
  return String(texto).toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}

function tabela(linhas) {
  const celulas = l => l.trim().replace(/^\||\|$/g, '').split('|').map(c => c.trim());
  // A linha separadora (| --- | :-: |) só tem barras, traços, dois-pontos e espaços.
  const corpo = linhas.filter(l => !/^[\s|:-]+$/.test(l));
  const [cabeca, ...resto] = corpo;
  return el('div', { class: 'tabela-rolavel' }, el('table', { class: 'tabela' },
    el('thead', {}, el('tr', {}, celulas(cabeca).map(c => el('th', { scope: 'col' }, ...inline(c))))),
    el('tbody', {}, resto.map(l => el('tr', {}, celulas(l).map(c => el('td', {}, ...inline(c))))))));
}

/** Negrito, itálico, código e links dentro de uma linha. */
function inline(texto) {
  const partes = [];
  const re = /(`[^`]+`)|(\*\*[^*]+\*\*)|(\*[^*\s][^*]*\*)|(\[[^\]]+\]\([^)\s]+\))/g;
  let ultimo = 0;
  let m;
  while ((m = re.exec(texto))) {
    if (m.index > ultimo) partes.push(texto.slice(ultimo, m.index));
    const t = m[0];
    if (m[1]) partes.push(el('code', {}, t.slice(1, -1)));
    else if (m[2]) partes.push(el('strong', {}, ...inline(t.slice(2, -2))));
    else if (m[3]) partes.push(el('em', {}, ...inline(t.slice(1, -1))));
    else {
      const [, rotulo, url] = t.match(/^\[([^\]]+)\]\(([^)\s]+)\)$/);
      const seguro = /^(https?:\/\/|#)/.test(url) ? url : '#';
      const externo = seguro.startsWith('http');
      partes.push(el('a', { href: seguro, ...(externo ? { target: '_blank', rel: 'noopener noreferrer' } : {}) }, rotulo));
    }
    ultimo = m.index + t.length;
  }
  if (ultimo < texto.length) partes.push(texto.slice(ultimo));
  return partes;
}
