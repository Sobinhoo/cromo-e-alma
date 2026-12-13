package cromo.mesa;

import cromo.regras.Catalogo;
import cromo.regras.Catalogo.Ameaca;
import cromo.regras.Derivados;
import cromo.regras.Ficha;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * O retrato da mesa que um jogador recebe: sem senha, sem tokens de acesso e sem o que ele não deve ver
 * (névoa, tokens e relógios ocultos, números dos NPCs, shards de outros, pistas ainda não achadas,
 * fichas do mestre e rolagens secretas).
 */
public final class Visao {
    private Visao() {
    }

    public static Map<String, Object> para(Mesa mesa, String jogadorId, Catalogo c) {
        synchronized (mesa) {
            Jogador eu = mesa.jogadores.get(jogadorId);
            boolean mestre = eu != null && eu.mestre();
            Map<String, Object> v = new LinkedHashMap<>();
            v.put("codigo", mesa.codigo);
            v.put("nome", mesa.nome);
            v.put("versao", mesa.versao);
            v.put("eu", eu == null ? null : eu.publico());
            List<Object> js = new ArrayList<>();
            for (Jogador j : mesa.jogadores.values()) {
                js.add(j.publico());
            }
            v.put("jogadores", js);

            List<Token> tokens = new ArrayList<>();
            for (Token t : mesa.tokens.values()) {
                if (mestre || meu(mesa, t, jogadorId) || (!t.oculto && revelado(mesa, t))) {
                    tokens.add(t);
                }
            }
            Set<String> fichasNoMapa = new HashSet<>();
            for (Token t : tokens) {
                if (t.ehPc()) {
                    fichasNoMapa.add(t.refId);
                }
            }
            List<Object> fs = new ArrayList<>();
            for (Ficha f : mesa.fichas.values()) {
                Jogador dono = mesa.jogadores.get(f.donoId);
                boolean doMestre = dono == null || dono.mestre();
                if (mestre || !doMestre || fichasNoMapa.contains(f.id)) {
                    Map<String, Object> fm = f.paraMapa();
                    fm.put("derivados", Derivados.calcular(f, c).paraMapa());
                    fs.add(fm);
                }
            }
            v.put("fichas", fs);

            List<Object> chat = new ArrayList<>();
            for (MensagemChat m : mesa.chat) {
                if (mestre || podeVer(m, jogadorId)) {
                    chat.add(m.paraMapa());
                }
            }
            v.put("chat", chat);

            List<Object> rs = new ArrayList<>();
            for (Relogio r : mesa.relogios.values()) {
                if (mestre || !r.oculto) {
                    rs.add(r.paraMapa());
                }
            }
            v.put("relogios", rs);

            List<Object> bds = new ArrayList<>();
            for (CenaBD cena : mesa.cenas.values()) {
                bds.add(mestre ? cena.paraMapa() : cenaFiltrada(cena));
            }
            v.put("cenas", bds);

            List<Object> mapas = new ArrayList<>();
            for (Mapa m : mesa.mapas.values()) {
                mapas.add(mestre ? m.paraMapa() : mapaFiltrado(m));
            }
            v.put("mapas", mapas);
            v.put("mapaAtivo", mesa.mapaAtivo);
            List<Object> ts = new ArrayList<>();
            for (Token t : tokens) {
                ts.add(t.paraMapa());
            }
            v.put("tokens", ts);

            List<Object> npcs = new ArrayList<>();
            for (Npc n : mesa.npcs.values()) {
                if (mestre) {
                    Map<String, Object> nm = n.paraMapa();
                    Ameaca am = c.ameacas.get(n.ameacaId);
                    if (n.nivel.isEmpty() && am != null) {
                        nm.put("nivel", am.nivel()); // NPC salvo antes do campo existir
                    }
                    npcs.add(nm);
                } else {
                    Map<String, Object> nm = new LinkedHashMap<>();
                    nm.put("id", n.id);
                    nm.put("nome", n.nome);
                    Ameaca am = c.ameacas.get(n.ameacaId);
                    nm.put("nivel", am == null ? "" : am.nivel());
                    nm.put("caido", n.caido);
                    npcs.add(nm);
                }
            }
            v.put("npcs", npcs);
            v.put("iniciativa", mesa.iniciativa.paraMapa());

            List<Object> shards = new ArrayList<>();
            for (Shard s : mesa.shards.values()) {
                if (mestre || s.destinatarios.contains(jogadorId)) {
                    Map<String, Object> sm = s.paraMapa();
                    if (!mestre) {
                        sm.remove("destinatarios");
                    }
                    shards.add(sm);
                }
            }
            v.put("shards", shards);
            v.put("calor", mesa.calor);
            v.put("credGrupo", mesa.credGrupo);
            return v;
        }
    }

    static boolean podeVer(MensagemChat m, String jogadorId) {
        if (m.secreta && !m.autorId.equals(jogadorId)) {
            return false;
        }
        return m.destinatarios.isEmpty() || m.destinatarios.contains(jogadorId) || m.autorId.equals(jogadorId);
    }

    private static boolean meu(Mesa mesa, Token t, String jogadorId) {
        if (!t.ehPc()) {
            return false;
        }
        Ficha f = mesa.fichas.get(t.refId);
        return f != null && f.donoId.equals(jogadorId);
    }

    private static boolean revelado(Mesa mesa, Token t) {
        Mapa m = mesa.mapas.get(t.mapaId);
        return m != null && m.revelada(t.x, t.y);
    }

    /** Casas sob névoa viram vazias e os rótulos delas somem. */
    private static Map<String, Object> mapaFiltrado(Mapa m) {
        Map<String, Object> mm = m.paraMapa();
        StringBuilder cel = new StringBuilder(String.valueOf(mm.get("celulas")));
        StringBuilder pis = new StringBuilder(String.valueOf(mm.get("pisos")));
        for (int i = 0; i < m.revelado.length; i++) {
            if (!m.revelado[i]) {
                cel.setCharAt(i, '0');
                pis.setCharAt(i, '0');
            }
        }
        mm.put("celulas", cel.toString());
        mm.put("pisos", pis.toString());
        List<Object> rotulos = new ArrayList<>();
        for (Map<String, Object> r : m.rotulos) {
            if (r.get("x") instanceof Number x && r.get("y") instanceof Number y && m.revelada(x.intValue(), y.intValue())) {
                rotulos.add(r);
            }
        }
        mm.put("rotulos", rotulos);
        return mm;
    }

    /** Só o título e as pistas já reveladas, sem as dificuldades. */
    private static Map<String, Object> cenaFiltrada(CenaBD cena) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", cena.id);
        m.put("titulo", cena.titulo);
        m.put("descricao", cena.descricao);
        Map<String, Object> cs = new LinkedHashMap<>();
        for (String camada : CenaBD.CAMADAS) {
            List<CenaBD.Pista> ps = cena.camadas.getOrDefault(camada, List.of());
            int n = Math.min(ps.size(), cena.reveladas.getOrDefault(camada, 0));
            List<Object> textos = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                textos.add(Map.of("texto", ps.get(i).texto()));
            }
            cs.put(camada, textos);
        }
        m.put("camadas", cs);
        m.put("reveladas", new LinkedHashMap<>(cena.reveladas));
        return m;
    }
}
