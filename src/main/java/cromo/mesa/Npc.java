package cromo.mesa;

import cromo.json.Json;
import cromo.regras.Catalogo.Ameaca;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Inimigo em cena, com trilha curta de ferimentos (a ficha de ameaça fica no catálogo). */
public final class Npc {
    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String ameacaId = "";
    public String nome = "";
    public int ferimentos;
    public int caixasTotal = 3;
    public int blindagem;
    public boolean caido;
    public String notas = "";
    /** Capanga, Tenente, Elite ou Chefão (do catálogo), para o selo no token. */
    public String nivel = "";

    public static Npc de(Ameaca a) {
        Npc n = new Npc();
        n.ameacaId = a.id();
        n.nome = a.nome();
        n.caixasTotal = Math.max(1, a.caixasTotal());
        n.blindagem = Math.max(0, a.blindagem());
        n.nivel = a.nivel() == null ? "" : a.nivel();
        return n;
    }

    /** Dano bruto menos a blindagem. Devolve quanto entrou. */
    public int receberDano(int bruto) {
        int dano = Math.max(0, bruto - blindagem);
        ferimentos = Math.min(caixasTotal, ferimentos + dano);
        caido = ferimentos >= caixasTotal;
        return dano;
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("ameacaId", ameacaId);
        m.put("nome", nome);
        m.put("ferimentos", ferimentos);
        m.put("caixasTotal", caixasTotal);
        m.put("blindagem", blindagem);
        m.put("caido", caido);
        m.put("notas", notas);
        m.put("nivel", nivel);
        return m;
    }

    public static Npc deMapa(Map<String, Object> m) {
        Npc n = new Npc();
        n.id = Json.texto(m, "id", n.id);
        n.ameacaId = Json.texto(m, "ameacaId", "");
        n.nome = Json.texto(m, "nome", "");
        n.caixasTotal = Math.max(1, Json.inteiro(m, "caixasTotal", 3));
        n.ferimentos = Math.max(0, Math.min(n.caixasTotal, Json.inteiro(m, "ferimentos", 0)));
        n.blindagem = Math.max(0, Json.inteiro(m, "blindagem", 0));
        n.caido = Json.logico(m, "caido", false);
        n.notas = Json.texto(m, "notas", "");
        n.nivel = Json.texto(m, "nivel", "");
        return n;
    }
}
