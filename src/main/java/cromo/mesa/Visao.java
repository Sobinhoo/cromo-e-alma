package cromo.mesa;

import cromo.regras.Catalogo;
import cromo.regras.Derivados;
import cromo.regras.Ficha;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** O retrato da mesa que um jogador recebe: sem senha, sem tokens e sem o que ele não deve ver. */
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
            List<Object> fs = new ArrayList<>();
            for (Ficha f : mesa.fichas.values()) {
                Map<String, Object> fm = f.paraMapa();
                fm.put("derivados", Derivados.calcular(f, c).paraMapa());
                fs.add(fm);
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
                rs.add(r.paraMapa());
            }
            v.put("relogios", rs);
            List<Object> bds = new ArrayList<>();
            for (CenaBD cena : mesa.cenas.values()) {
                bds.add(cena.paraMapa());
            }
            v.put("cenas", bds);
            List<Object> mapas = new ArrayList<>();
            for (Mapa m : mesa.mapas.values()) {
                mapas.add(m.paraMapa());
            }
            v.put("mapas", mapas);
            v.put("mapaAtivo", mesa.mapaAtivo);
            List<Object> tokens = new ArrayList<>();
            for (Token t : mesa.tokens.values()) {
                if (mestre || !t.oculto) {
                    tokens.add(t.paraMapa());
                }
            }
            v.put("tokens", tokens);
            List<Object> npcs = new ArrayList<>();
            for (Npc n : mesa.npcs.values()) {
                npcs.add(n.paraMapa());
            }
            v.put("npcs", npcs);
            v.put("iniciativa", mesa.iniciativa.paraMapa());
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
}
