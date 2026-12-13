package cromo.mesa;

import cromo.json.Json;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Peça no mapa. tipo "pc" aponta para uma ficha (refId = fichaId); "npc" aponta para um {@link Npc}. */
public final class Token {
    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String mapaId = "";
    public String tipo = "pc";
    public String refId = "";
    public String nome = "";
    public String cor = "#e6e1d6";
    public int x;
    public int y;
    public boolean oculto;
    /** Id do retrato (web/img/retratos); vazio desenha a letra. */
    public String retrato = "";

    public boolean ehPc() {
        return "pc".equals(tipo);
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("mapaId", mapaId);
        m.put("tipo", tipo);
        m.put("refId", refId);
        m.put("nome", nome);
        m.put("cor", cor);
        m.put("x", x);
        m.put("y", y);
        m.put("oculto", oculto);
        m.put("retrato", retrato);
        return m;
    }

    public static Token deMapa(Map<String, Object> m) {
        Token t = new Token();
        t.id = Json.texto(m, "id", t.id);
        t.mapaId = Json.texto(m, "mapaId", "");
        t.tipo = "npc".equals(Json.texto(m, "tipo", "pc")) ? "npc" : "pc";
        t.refId = Json.texto(m, "refId", "");
        t.nome = Json.texto(m, "nome", "");
        t.cor = Json.texto(m, "cor", t.cor);
        t.x = Json.inteiro(m, "x", 0);
        t.y = Json.inteiro(m, "y", 0);
        t.oculto = Json.logico(m, "oculto", false);
        String r = Json.texto(m, "retrato", "");
        t.retrato = cromo.regras.Retratos.existe(r) ? r : "";
        return t;
    }
}
