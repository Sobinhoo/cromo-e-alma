// Constantes do mapa, separadas para o editor e o mapa não dependerem um do outro.
export const CASA = 32;
/** Paleta do tema (spec v2). Lida do CSS; o valor fixo é a reserva se o CSS ainda não carregou. */
export const PALETA = {
  concreto: '#15171a', reboco: '#1f2227', junta: '#353941', giz: '#e6e1d6', fuligem: '#8c9098',
  sodio: '#f0ad2e', cromo: '#3ccfe0', ruido: '#e8368f', sangue: '#e0483a', farmacia: '#68cf88',
};
const cache = new Map();
export function cor(nome) {
  if (!cache.has(nome)) {
    const v = typeof document !== 'undefined'
      ? getComputedStyle(document.documentElement).getPropertyValue('--' + nome).trim() : '';
    if (v) cache.set(nome, v);
    return v || PALETA[nome];
  }
  return cache.get(nome);
}
/** A mesma cor com transparência. */
export function alfa(nome, a) {
  const h = cor(nome).replace('#', '');
  const n = parseInt(h.length === 3 ? h.split('').map(c => c + c).join('') : h, 16);
  return `rgba(${(n >> 16) & 255}, ${(n >> 8) & 255}, ${n & 255}, ${a})`;
}
export const FONTE = '"Atkinson Hyperlegible", system-ui, sans-serif';

export const COD = { VAZIO: 0, PISO: 1, PAREDE: 2, MEIA: 3, TOTAL: 4, PORTA: 5, ABERTA: 6, PERIGO: 7 };
