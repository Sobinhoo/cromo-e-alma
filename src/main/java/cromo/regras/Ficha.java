package cromo.regras;

import cromo.json.Json;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ficha de personagem: só as escolhas e marcações. Os valores derivados vêm de {@link Derivados}. */
public final class Ficha {
    public String id = "";
    public String donoId = "";
    public String nome = "";
    public String origem = "";
    public String arquetipo = "";
    public final EnumMap<Atributo, Integer> atributos = new EnumMap<>(Atributo.class);
    public final EnumMap<Pericia, Integer> pericias = new EnumMap<>(Pericia.class);
    public final List<Ancora> ancoras = new ArrayList<>();
    public final List<String> talentos = new ArrayList<>();
    /** Quickhacks carregados no deck, na ordem escolhida (o deck limita quantos valem). */
    public final List<String> quickhacks = new ArrayList<>();
    public final List<String> implantes = new ArrayList<>();
    public final List<String> armas = new ArrayList<>();
    public String armadura = "";
    public int integridadeMarcada;
    public int ferimentos;
    public int turnosMorrendo;
    public boolean morto;
    public int ruido;
    public final List<String> cicatrizes = new ArrayList<>();
    public int adrenalinaGasta;
    public int ramAtual;
    public int reducaoBrecha;
    public int xp;
    public int cred;
    public int eddies;
    public String estiloVida = "Cápsula";
    public String planoTrauma = "";
    public String notas = "";
    /** Id de um retrato do índice; vazio usa o do arquétipo. */
    public String retrato = "";
    /** Reputação com facções, de -3 a +3 (0 não é guardado). Só o mestre altera. */
    public final Map<String, Integer> reputacao = new java.util.TreeMap<>();
    /** Último dano sofrido, para a Adrenalina poder reduzi-lo. */
    public int ultimoDano;

    public Ficha() {
        for (Atributo a : Atributo.values()) {
            atributos.put(a, 1);
        }
        for (Pericia p : Pericia.values()) {
            pericias.put(p, 0);
        }
    }

    public int atributo(Atributo a) {
        return atributos.getOrDefault(a, 1);
    }

    public int pericia(Pericia p) {
        return pericias.getOrDefault(p, 0);
    }

    /** Mantém tudo dentro dos limites das regras. */
    public void limitar() {
        for (Atributo a : Atributo.values()) {
            atributos.put(a, faixa(atributo(a), 1, 6));
        }
        for (Pericia p : Pericia.values()) {
            pericias.put(p, faixa(pericia(p), 0, 5));
        }
        for (Ancora an : ancoras) {
            an.laco = faixa(an.laco, 0, 3);
            if (an.nome == null) {
                an.nome = "";
            }
        }
        ruido = faixa(ruido, 0, 10);
        integridadeMarcada = Math.max(0, integridadeMarcada);
        ferimentos = Math.max(0, ferimentos);
        turnosMorrendo = Math.max(0, turnosMorrendo);
        adrenalinaGasta = Math.max(0, adrenalinaGasta);
        ramAtual = Math.max(0, ramAtual);
        reducaoBrecha = Math.max(0, reducaoBrecha);
        xp = Math.max(0, xp);
        cred = faixa(cred, 0, 10);
        eddies = Math.max(0, eddies);
        ultimoDano = Math.max(0, ultimoDano);
        reputacao.replaceAll((k, v) -> faixa(v, -3, 3));
        reputacao.values().removeIf(v -> v == 0);
        reputacao.keySet().removeIf(k -> k == null || k.isBlank() || k.length() > 40);
    }

    private static int faixa(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("donoId", donoId);
        m.put("nome", nome);
        m.put("origem", origem);
        m.put("arquetipo", arquetipo);
        Map<String, Object> at = new LinkedHashMap<>();
        atributos.forEach((k, v) -> at.put(k.name(), v));
        m.put("atributos", at);
        Map<String, Object> pe = new LinkedHashMap<>();
        pericias.forEach((k, v) -> pe.put(k.name(), v));
        m.put("pericias", pe);
        List<Object> an = new ArrayList<>();
        for (Ancora a : ancoras) {
            an.add(a.paraMapa());
        }
        m.put("ancoras", an);
        m.put("talentos", new ArrayList<>(talentos));
        m.put("quickhacks", new ArrayList<>(quickhacks));
        m.put("implantes", new ArrayList<>(implantes));
        m.put("armas", new ArrayList<>(armas));
        m.put("armadura", armadura);
        m.put("integridadeMarcada", integridadeMarcada);
        m.put("ferimentos", ferimentos);
        m.put("turnosMorrendo", turnosMorrendo);
        m.put("morto", morto);
        m.put("ruido", ruido);
        m.put("cicatrizes", new ArrayList<>(cicatrizes));
        m.put("adrenalinaGasta", adrenalinaGasta);
        m.put("ramAtual", ramAtual);
        m.put("reducaoBrecha", reducaoBrecha);
        m.put("xp", xp);
        m.put("cred", cred);
        m.put("eddies", eddies);
        m.put("estiloVida", estiloVida);
        m.put("planoTrauma", planoTrauma);
        m.put("reputacao", new java.util.LinkedHashMap<String, Object>(reputacao));
        m.put("notas", notas);
        m.put("retrato", retrato);
        m.put("ultimoDano", ultimoDano);
        return m;
    }

    public static Ficha deMapa(Map<String, Object> m) {
        Ficha f = new Ficha();
        f.atualizarDe(m);
        return f;
    }

    /** Aplica os campos presentes no mapa (merge); chaves desconhecidas são ignoradas. */
    public void atualizarDe(Map<String, Object> m) {
        if (m == null) {
            return;
        }
        if (m.containsKey("id")) id = Json.texto(m, "id", id);
        if (m.containsKey("donoId")) donoId = Json.texto(m, "donoId", donoId);
        if (m.containsKey("nome")) nome = Json.texto(m, "nome", nome);
        if (m.containsKey("origem")) origem = Json.texto(m, "origem", origem);
        if (m.containsKey("arquetipo")) arquetipo = Json.texto(m, "arquetipo", arquetipo);
        if (m.containsKey("atributos")) {
            Json.mapa(m, "atributos").forEach((k, v) -> {
                try {
                    Atributo a = Atributo.valueOf(k);
                    if (v instanceof Number n) {
                        atributos.put(a, n.intValue());
                    }
                } catch (IllegalArgumentException ignorado) {
                    // chave desconhecida
                }
            });
        }
        if (m.containsKey("pericias")) {
            Json.mapa(m, "pericias").forEach((k, v) -> {
                Pericia p = Pericia.de(k);
                if (p != null && v instanceof Number n) {
                    pericias.put(p, n.intValue());
                }
            });
        }
        if (m.containsKey("ancoras")) {
            ancoras.clear();
            for (Object o : Json.lista(m, "ancoras")) {
                Map<String, Object> am = Json.comoMapa(o);
                ancoras.add(new Ancora(Json.texto(am, "nome", ""), Json.inteiro(am, "laco", 2)));
            }
        }
        if (m.containsKey("talentos")) textos(m, "talentos", talentos);
        if (m.containsKey("quickhacks")) textos(m, "quickhacks", quickhacks);
        if (m.containsKey("implantes")) textos(m, "implantes", implantes);
        if (m.containsKey("armas")) textos(m, "armas", armas);
        if (m.containsKey("cicatrizes")) textos(m, "cicatrizes", cicatrizes);
        if (m.containsKey("armadura")) armadura = Json.texto(m, "armadura", "");
        integridadeMarcada = Json.inteiro(m, "integridadeMarcada", integridadeMarcada);
        ferimentos = Json.inteiro(m, "ferimentos", ferimentos);
        turnosMorrendo = Json.inteiro(m, "turnosMorrendo", turnosMorrendo);
        morto = Json.logico(m, "morto", morto);
        ruido = Json.inteiro(m, "ruido", ruido);
        adrenalinaGasta = Json.inteiro(m, "adrenalinaGasta", adrenalinaGasta);
        ramAtual = Json.inteiro(m, "ramAtual", ramAtual);
        reducaoBrecha = Json.inteiro(m, "reducaoBrecha", reducaoBrecha);
        xp = Json.inteiro(m, "xp", xp);
        cred = Json.inteiro(m, "cred", cred);
        eddies = Json.inteiro(m, "eddies", eddies);
        if (m.containsKey("estiloVida")) estiloVida = Json.texto(m, "estiloVida", estiloVida);
        if (m.containsKey("planoTrauma")) planoTrauma = Json.texto(m, "planoTrauma", planoTrauma);
        if (m.containsKey("notas")) notas = Json.texto(m, "notas", notas);
        if (m.containsKey("retrato")) {
            String r = Json.texto(m, "retrato", retrato);
            if (r.isEmpty() || Retratos.existe(r)) retrato = r;
        }
        if (m.containsKey("reputacao")) {
            reputacao.clear();
            Json.mapa(m, "reputacao").forEach((k, v) -> {
                if (v instanceof Number n) {
                    reputacao.put(k, n.intValue());
                }
            });
        }
        ultimoDano = Json.inteiro(m, "ultimoDano", ultimoDano);
    }

    private static void textos(Map<String, Object> m, String chave, List<String> destino) {
        destino.clear();
        for (Object o : Json.lista(m, chave)) {
            if (o != null) {
                destino.add(String.valueOf(o));
            }
        }
    }
}
