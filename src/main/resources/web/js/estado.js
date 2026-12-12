// Guarda a última visão da mesa enviada pelo servidor e avisa quem se inscreveu.
let atual = null;
const ouvintes = new Set();

export function obter() {
  return atual;
}

export function definir(visao) {
  atual = visao;
  for (const fn of ouvintes) {
    try { fn(atual); } catch (e) { console.error(e); }
  }
}

export function assinar(fn) {
  ouvintes.add(fn);
  if (atual) fn(atual);
  return () => ouvintes.delete(fn);
}

/** Atalhos usados por vários módulos. */
export function eu() {
  return atual && atual.eu;
}

export function minhaFicha() {
  if (!atual || !atual.eu) return null;
  return atual.fichas.find(f => f.donoId === atual.eu.id) || null;
}
