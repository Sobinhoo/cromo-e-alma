package cromo.mesa;

import cromo.json.Json;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Uma linha do chat: texto, rolagem ou aviso do sistema. */
public final class MensagemChat {
    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String autorId = "";
    public String autorNome = "";
    public String tipo = "texto";
    public String texto = "";
    public Map<String, Object> rolagem;
    public boolean secreta;
    /** Vazio = todos. Se tiver ids, só eles (e o mestre) veem. */
    public final List<String> destinatarios = new ArrayList<>();
    public long quando = System.currentTimeMillis();

    public static MensagemChat sistema(String texto) {
        MensagemChat m = new MensagemChat();
        m.tipo = "sistema";
        m.autorNome = "Sistema";
        m.texto = texto;
        return m;
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("autorId", autorId);
        m.put("autorNome", autorNome);
        m.put("tipo", tipo);
        m.put("texto", texto);
        m.put("rolagem", rolagem);
        m.put("secreta", secreta);
        m.put("destinatarios", new ArrayList<>(destinatarios));
        m.put("quando", quando);
        return m;
    }

    public static MensagemChat deMapa(Map<String, Object> m) {
        MensagemChat c = new MensagemChat();
        c.id = Json.texto(m, "id", c.id);
        c.autorId = Json.texto(m, "autorId", "");
        c.autorNome = Json.texto(m, "autorNome", "");
        c.tipo = Json.texto(m, "tipo", "texto");
        c.texto = Json.texto(m, "texto", "");
        Object r = m.get("rolagem");
        c.rolagem = r instanceof Map<?, ?> ? new LinkedHashMap<>(Json.comoMapa(r)) : null;
        c.secreta = Json.logico(m, "secreta", false);
        for (Object o : Json.lista(m, "destinatarios")) {
            c.destinatarios.add(String.valueOf(o));
        }
        Object q = m.get("quando");
        c.quando = q instanceof Number n ? n.longValue() : c.quando;
        return c;
    }
}
