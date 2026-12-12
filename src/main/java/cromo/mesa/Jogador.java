package cromo.mesa;

import cromo.json.Json;
import java.util.LinkedHashMap;
import java.util.Map;

/** Uma pessoa na mesa. O token fica só no navegador dela e no arquivo da mesa. */
public record Jogador(String id, String nome, String token, boolean mestre) {

    /** Mapa público, sem o token. */
    public Map<String, Object> publico() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("mestre", mestre);
        return m;
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = publico();
        m.put("token", token);
        return m;
    }

    public static Jogador deMapa(Map<String, Object> m) {
        return new Jogador(Json.texto(m, "id", ""), Json.texto(m, "nome", ""), Json.texto(m, "token", ""),
                Json.logico(m, "mestre", false));
    }
}
