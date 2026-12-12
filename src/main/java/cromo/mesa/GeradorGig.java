package cromo.mesa;

import cromo.json.Json;
import cromo.regras.Dados;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sorteia um trabalho a partir das tabelas de gigs.json. */
public final class GeradorGig {
    private GeradorGig() {
    }

    /** Pagamento = 500 × (cred + 1) + 100 × d6. Sem distrito (ou com um desconhecido), sorteia um. */
    public static Map<String, Object> gerar(Dados dados, Map<String, Object> gigs, String distrito, int cred) {
        List<Object> distritos = Json.lista(gigs, "distritos");
        String d = distrito == null ? "" : distrito.strip();
        if (!distritos.contains(d)) {
            d = String.valueOf(escolher(dados, distritos));
        }
        Map<String, Object> g = new LinkedHashMap<>();
        g.put("distrito", d);
        List<Object> fixers = Json.lista(Json.mapa(gigs, "fixers"), d);
        g.put("fixer", fixers.isEmpty() ? "um fixer sem nome" : escolher(dados, fixers));
        g.put("cliente", escolher(dados, Json.lista(gigs, "clientes")));
        g.put("alvo", escolher(dados, Json.lista(gigs, "alvos")));
        g.put("local", escolher(dados, Json.lista(gigs, "locais")));
        g.put("complicacao", escolher(dados, Json.lista(gigs, "complicacoes")));
        g.put("pagamento", 500 * (Math.max(0, Math.min(10, cred)) + 1) + 100 * dados.d6());
        return g;
    }

    /** Dois d6 dão 36 resultados; o resto da divisão escolhe o item. */
    private static Object escolher(Dados dados, List<Object> itens) {
        if (itens.isEmpty()) {
            return "";
        }
        int n = (dados.d6() - 1) * 6 + (dados.d6() - 1);
        return itens.get(n % itens.size());
    }

    public static String texto(Map<String, Object> g) {
        return "🧾 Gig em " + g.get("distrito") + ". Fixer: " + g.get("fixer") + ". Cliente: " + g.get("cliente")
                + ". Alvo: " + g.get("alvo") + ". Local: " + g.get("local") + ". Complicação: " + g.get("complicacao")
                + ". Pagamento: €$" + g.get("pagamento") + ".";
    }
}
