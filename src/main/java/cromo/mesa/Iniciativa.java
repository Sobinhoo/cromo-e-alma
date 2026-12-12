package cromo.mesa;

import cromo.json.Json;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ordem de combate: ids de tokens, de quem é a vez e a rodada (0 = sem combate). */
public final class Iniciativa {
    public final List<String> ordem = new ArrayList<>();
    public int indice;
    public int rodada;

    public String daVez() {
        return ordem.isEmpty() ? null : ordem.get(Math.min(indice, ordem.size() - 1));
    }

    public void limpar() {
        ordem.clear();
        indice = 0;
        rodada = 0;
    }

    /** Tira um token da ordem sem pular a vez de ninguém. */
    public void remover(String tokenId) {
        int i = ordem.indexOf(tokenId);
        if (i < 0) {
            return;
        }
        ordem.remove(i);
        if (ordem.isEmpty()) {
            limpar();
        } else if (i < indice || indice >= ordem.size()) {
            indice = Math.max(0, i < indice ? indice - 1 : 0);
        }
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ordem", new ArrayList<Object>(ordem));
        m.put("indice", indice);
        m.put("rodada", rodada);
        return m;
    }

    public static Iniciativa deMapa(Map<String, Object> m) {
        Iniciativa ini = new Iniciativa();
        if (m == null) {
            return ini;
        }
        for (Object o : Json.lista(m, "ordem")) {
            ini.ordem.add(String.valueOf(o));
        }
        ini.indice = Math.max(0, Json.inteiro(m, "indice", 0));
        ini.rodada = Math.max(0, Json.inteiro(m, "rodada", 0));
        return ini;
    }
}
