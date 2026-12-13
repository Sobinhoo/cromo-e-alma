import './ficha.js';
import './mapa.js';
import './iniciativa.js';
import './relogios.js';
import './livro.js';
import './mestre.js';
import { descobrirEnderecoAmigos, entrarMesa, ultimaMesa, sessao, sessaoDaAba, sairDaMesa } from './api.js';
import { mostrarInicio } from './inicio.js';
import { abrirMesa } from './mesa.js';

async function iniciar() {
  await descobrirEnderecoAmigos();
  const raiz = document.getElementById('app');
  const linkMesa = (new URLSearchParams(location.search).get('mesa') || '').toUpperCase();
  const aba = sessaoDaAba();
  let codigo = '';
  let s = null;
  if (aba && aba.token && (!linkMesa || aba.codigo === linkMesa)) {
    codigo = aba.codigo;
    s = aba;
  } else if (!linkMesa && ultimaMesa()) {
    codigo = ultimaMesa();
    s = sessao(codigo);
  }
  if (codigo && s && s.token) {
    try {
      const r = await entrarMesa(codigo, s.nome, null);
      abrirMesa(raiz, r);
      return;
    } catch (e) {
      sairDaMesa();
    }
  }
  // Link de convite (?mesa=CÓDIGO) abre o formulário com o código preenchido.
  mostrarInicio(raiz, linkMesa || codigo);
}

iniciar();
