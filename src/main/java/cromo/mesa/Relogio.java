package cromo.mesa;

import cromo.json.Json;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Relógio de segmentos (Rastro, alarme, Trauma Team). */
public final class Relogio {
    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String nome = "";
    public int segmentos = 6;
    public int preenchidos;
    public boolean oculto;
    /** Turnos que faltam numa contagem regressiva; 0 = não conta. */
    public int contagemPorTurno;
    /** Mensagem quando a contagem zera (vazio = aviso padrão). */
    public String aoZerar = "";

    public static Relogio novo(String nome, int segmentos, boolean oculto) {
        Relogio r = new Relogio();
        r.nome = nome == null || nome.isBlank() ? "Relógio" : nome.strip();
        r.segmentos = Math.max(2, Math.min(12, segmentos));
        r.oculto = oculto;
        return r;
    }

    /** Avança n segmentos. Devolve true se acabou de encher. */
    public boolean avancar(int n) {
        boolean jaCheio = cheio();
        preenchidos = Math.max(0, Math.min(segmentos, preenchidos + n));
        return !jaCheio && cheio();
    }

    public boolean cheio() {
        return preenchidos >= segmentos;
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("segmentos", segmentos);
        m.put("preenchidos", preenchidos);
        m.put("oculto", oculto);
        m.put("contagemPorTurno", contagemPorTurno);
        m.put("aoZerar", aoZerar);
        return m;
    }

    public static Relogio deMapa(Map<String, Object> m) {
        Relogio r = new Relogio();
        r.id = Json.texto(m, "id", r.id);
        r.nome = Json.texto(m, "nome", "");
        r.segmentos = Math.max(1, Json.inteiro(m, "segmentos", 6));
        r.preenchidos = Math.max(0, Json.inteiro(m, "preenchidos", 0));
        r.oculto = Json.logico(m, "oculto", false);
        r.contagemPorTurno = Math.max(0, Json.inteiro(m, "contagemPorTurno", 0));
        r.aoZerar = Json.texto(m, "aoZerar", "");
        return r;
    }
}
