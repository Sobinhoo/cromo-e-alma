package cromo.mesa;

import cromo.json.Json;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Uma gravação de braindance com pistas escondidas em camadas (Visual, Áudio, Térmica). */
public final class CenaBD {
    public static final List<String> CAMADAS = List.of("Visual", "Áudio", "Térmica");

    public record Pista(String texto, int dificuldade) {
    }

    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String titulo = "";
    public String descricao = "";
    public final Map<String, List<Pista>> camadas = new LinkedHashMap<>();
    public final Map<String, Integer> reveladas = new LinkedHashMap<>();

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("titulo", titulo);
        m.put("descricao", descricao);
        Map<String, Object> cs = new LinkedHashMap<>();
        for (Map.Entry<String, List<Pista>> e : camadas.entrySet()) {
            List<Object> ps = new ArrayList<>();
            for (Pista p : e.getValue()) {
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("texto", p.texto());
                pm.put("dificuldade", p.dificuldade());
                ps.add(pm);
            }
            cs.put(e.getKey(), ps);
        }
        m.put("camadas", cs);
        m.put("reveladas", new LinkedHashMap<>(reveladas));
        return m;
    }

    public static CenaBD deMapa(Map<String, Object> m) {
        CenaBD c = new CenaBD();
        c.id = Json.texto(m, "id", c.id);
        c.titulo = Json.texto(m, "titulo", "");
        c.descricao = Json.texto(m, "descricao", "");
        for (Map.Entry<String, Object> e : Json.mapa(m, "camadas").entrySet()) {
            List<Pista> ps = new ArrayList<>();
            if (e.getValue() instanceof List<?> l) {
                for (Object o : l) {
                    Map<String, Object> pm = Json.comoMapa(o);
                    ps.add(new Pista(Json.texto(pm, "texto", ""),
                            Math.max(1, Math.min(4, Json.inteiro(pm, "dificuldade", 1)))));
                }
            }
            c.camadas.put(e.getKey(), ps);
        }
        for (Map.Entry<String, Object> e : Json.mapa(m, "reveladas").entrySet()) {
            if (e.getValue() instanceof Number n) {
                c.reveladas.put(e.getKey(), Math.max(0, n.intValue()));
            }
        }
        return c;
    }
}
