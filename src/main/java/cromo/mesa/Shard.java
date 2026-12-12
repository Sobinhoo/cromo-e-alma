package cromo.mesa;

import cromo.json.Json;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Documento que o mestre entrega a alguns jogadores (mensagem, dossiê, dados roubados). */
public final class Shard {
    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String titulo = "";
    public String texto = "";
    public final List<String> destinatarios = new ArrayList<>();
    public long quando = System.currentTimeMillis();

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("titulo", titulo);
        m.put("texto", texto);
        m.put("destinatarios", new ArrayList<Object>(destinatarios));
        m.put("quando", quando);
        return m;
    }

    public static Shard deMapa(Map<String, Object> m) {
        Shard s = new Shard();
        s.id = Json.texto(m, "id", s.id);
        s.titulo = Json.texto(m, "titulo", "");
        s.texto = Json.texto(m, "texto", "");
        for (Object o : Json.lista(m, "destinatarios")) {
            s.destinatarios.add(String.valueOf(o));
        }
        Object q = m.get("quando");
        s.quando = q instanceof Number n ? n.longValue() : 0;
        return s;
    }
}
