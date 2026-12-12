package cromo.regras;

import cromo.json.Json;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Conteúdo do jogo carregado dos JSON em /catalogos. */
public final class Catalogo {

    public static final Map<String, Integer> ESPACOS;
    public static final List<String> TIERS = List.of("Pivete", "Mercenário", "Veterano", "Lenda");

    static {
        Map<String, Integer> e = new LinkedHashMap<>();
        e.put("Córtex Frontal", 3);
        e.put("Ótica", 1);
        e.put("Sistema Operacional", 1);
        e.put("Esqueleto", 2);
        e.put("Sistema Nervoso", 2);
        e.put("Circulatório", 3);
        e.put("Imunológico", 2);
        e.put("Tegumentar", 2);
        e.put("Mãos", 1);
        e.put("Braços", 1);
        e.put("Pernas", 1);
        ESPACOS = Collections.unmodifiableMap(e);
    }

    public record Origem(String id, String nome, String descricao, List<Pericia> pericias, String contato,
            String divida, List<String> equipamento) {
    }

    public record Arquetipo(String id, String nome, String descricao, Map<Atributo, Integer> atributos,
            Map<Pericia, Integer> pericias, String talento, List<String> equipamento) {
    }

    public record Arma(String id, String nome, Pericia pericia, int dano, boolean somaCorpo, int ignoraBlindagem,
            String alcance, int preco, int cromo, String nota) {
    }

    public record Armadura(String id, String nome, int blindagem, int preco) {
    }

    public record Implante(String id, String nome, String parte, int capacidade, int preco, int cromo,
            Map<String, Integer> bonus, int ruidoUso, int ram, int espacosHack, String arma, String efeito) {
    }

    public record Quickhack(String id, String nome, String categoria, int ram, int rastro, String efeito) {
    }

    public record Talento(String id, String nome, Atributo atributo, String tier, String efeito) {
    }

    public record Ameaca(String id, String nome, String faccao, String nivel, int reflexos, int frieza, int ataque,
            int defesa, int dano, int blindagem, int caixasTotal, List<String> implantes, String taticas) {
    }

    public final Map<String, Origem> origens = new LinkedHashMap<>();
    public final Map<String, Arquetipo> arquetipos = new LinkedHashMap<>();
    public final Map<String, Arma> armas = new LinkedHashMap<>();
    public final Map<String, Armadura> armaduras = new LinkedHashMap<>();
    public final Map<String, Implante> implantes = new LinkedHashMap<>();
    public final Map<String, Quickhack> quickhacks = new LinkedHashMap<>();
    public final Map<String, Talento> talentos = new LinkedHashMap<>();
    public final Map<String, Ameaca> ameacas = new LinkedHashMap<>();
    public Map<String, Object> gigs = new LinkedHashMap<>();
    public List<Object> mapasExemplo = new ArrayList<>();

    private Catalogo() {
    }

    public static Catalogo carregar() {
        Catalogo c = new Catalogo();
        for (Map<String, Object> m : objetos("origens")) {
            List<Pericia> ps = new ArrayList<>();
            for (Object o : Json.lista(m, "pericias")) {
                ps.add(pericia(String.valueOf(o), "origens"));
            }
            Origem o = new Origem(id(m), Json.texto(m, "nome", ""), Json.texto(m, "descricao", ""), List.copyOf(ps),
                    Json.texto(m, "contato", ""), Json.texto(m, "divida", ""), textos(m, "equipamento"));
            c.origens.put(o.id(), o);
        }
        for (Map<String, Object> m : objetos("arquetipos")) {
            Map<Atributo, Integer> at = new EnumMap<>(Atributo.class);
            Json.mapa(m, "atributos").forEach((k, v) -> at.put(Atributo.valueOf(k), ((Number) v).intValue()));
            Map<Pericia, Integer> pe = new EnumMap<>(Pericia.class);
            Json.mapa(m, "pericias").forEach((k, v) -> pe.put(pericia(k, "arquetipos"), ((Number) v).intValue()));
            Arquetipo a = new Arquetipo(id(m), Json.texto(m, "nome", ""), Json.texto(m, "descricao", ""),
                    Collections.unmodifiableMap(at), Collections.unmodifiableMap(pe), Json.texto(m, "talento", ""),
                    textos(m, "equipamento"));
            c.arquetipos.put(a.id(), a);
        }
        for (Map<String, Object> m : objetos("armas")) {
            Arma a = new Arma(id(m), Json.texto(m, "nome", ""), pericia(Json.texto(m, "pericia", ""), "armas"),
                    Json.inteiro(m, "dano", 0), Json.logico(m, "somaCorpo", false), Json.inteiro(m, "ignoraBlindagem", 0),
                    Json.texto(m, "alcance", "corpo"), Json.inteiro(m, "preco", 0), Json.inteiro(m, "cromo", 0),
                    Json.texto(m, "nota", ""));
            c.armas.put(a.id(), a);
        }
        for (Map<String, Object> m : objetos("armaduras")) {
            Armadura a = new Armadura(id(m), Json.texto(m, "nome", ""), Json.inteiro(m, "blindagem", 0),
                    Json.inteiro(m, "preco", 0));
            c.armaduras.put(a.id(), a);
        }
        for (Map<String, Object> m : objetos("implantes")) {
            Map<String, Integer> bonus = new LinkedHashMap<>();
            Json.mapa(m, "bonus").forEach((k, v) -> bonus.put(k, ((Number) v).intValue()));
            Implante i = new Implante(id(m), Json.texto(m, "nome", ""), Json.texto(m, "parte", ""),
                    Json.inteiro(m, "capacidade", 0), Json.inteiro(m, "preco", 0), Json.inteiro(m, "cromo", 0),
                    Collections.unmodifiableMap(bonus), Json.inteiro(m, "ruidoUso", 0), Json.inteiro(m, "ram", 0),
                    Json.inteiro(m, "espacosHack", 0), Json.texto(m, "arma", ""), Json.texto(m, "efeito", ""));
            c.implantes.put(i.id(), i);
        }
        for (Map<String, Object> m : objetos("quickhacks")) {
            Quickhack q = new Quickhack(id(m), Json.texto(m, "nome", ""), Json.texto(m, "categoria", ""),
                    Json.inteiro(m, "ram", 0), Json.inteiro(m, "rastro", 0), Json.texto(m, "efeito", ""));
            c.quickhacks.put(q.id(), q);
        }
        for (Map<String, Object> m : objetos("talentos")) {
            Talento t = new Talento(id(m), Json.texto(m, "nome", ""), Atributo.valueOf(Json.texto(m, "atributo", "")),
                    Json.texto(m, "tier", ""), Json.texto(m, "efeito", ""));
            c.talentos.put(t.id(), t);
        }
        for (Map<String, Object> m : objetos("ameacas")) {
            Ameaca a = new Ameaca(id(m), Json.texto(m, "nome", ""), Json.texto(m, "faccao", ""),
                    Json.texto(m, "nivel", ""), Json.inteiro(m, "reflexos", 1), Json.inteiro(m, "frieza", 1),
                    Json.inteiro(m, "ataque", 1), Json.inteiro(m, "defesa", 1), Json.inteiro(m, "dano", 1),
                    Json.inteiro(m, "blindagem", 0), Json.inteiro(m, "caixasTotal", 3), textos(m, "implantes"),
                    Json.texto(m, "taticas", ""));
            c.ameacas.put(a.id(), a);
        }
        c.gigs = Json.comoMapa(ler("gigs"));
        @SuppressWarnings("unchecked")
        List<Object> mapas = (List<Object>) ler("mapas-exemplo");
        for (Object o : mapas) {
            Map<String, Object> m = Json.comoMapa(o);
            List<Object> linhas = Json.lista(m, "linhas");
            if (linhas.isEmpty()) {
                throw new IllegalStateException("Mapa de exemplo sem linhas: " + m.get("nome"));
            }
            int largura = String.valueOf(linhas.get(0)).length();
            for (int i = 0; i < linhas.size(); i++) {
                if (String.valueOf(linhas.get(i)).length() != largura) {
                    throw new IllegalStateException("Mapa de exemplo '" + m.get("nome") + "': linha " + i
                            + " tem tamanho diferente de " + largura);
                }
            }
        }
        c.mapasExemplo = mapas;
        return c;
    }

    public boolean existeItem(String id) {
        return armas.containsKey(id) || armaduras.containsKey(id) || implantes.containsKey(id);
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("origens", lista(origens.values()));
        m.put("arquetipos", lista(arquetipos.values()));
        m.put("armas", lista(armas.values()));
        m.put("armaduras", lista(armaduras.values()));
        m.put("implantes", lista(implantes.values()));
        m.put("quickhacks", lista(quickhacks.values()));
        m.put("talentos", lista(talentos.values()));
        m.put("ameacas", lista(ameacas.values()));
        m.put("gigs", gigs);
        List<Object> mapas = new ArrayList<>();
        for (Object o : mapasExemplo) {
            mapas.add(Json.texto(Json.comoMapa(o), "nome", ""));
        }
        m.put("mapasExemplo", mapas);
        m.put("espacos", ESPACOS);
        m.put("tiers", TIERS);
        Map<String, Object> pericias = new LinkedHashMap<>();
        for (Pericia p : Pericia.values()) {
            pericias.put(p.name(), Map.of("nome", p.nome(), "atributo", p.atributo().name()));
        }
        m.put("pericias", pericias);
        Map<String, Object> atributos = new LinkedHashMap<>();
        for (Atributo a : Atributo.values()) {
            atributos.put(a.name(), a.nome());
        }
        m.put("atributos", atributos);
        return m;
    }

    // ------------------------------------------------------------------ ajudantes

    private static List<Object> lista(Iterable<? extends Record> registros) {
        List<Object> l = new ArrayList<>();
        for (Record r : registros) {
            l.add(registroParaMapa(r));
        }
        return l;
    }

    /** Converte um record em mapa pelos seus componentes. */
    public static Map<String, Object> registroParaMapa(Record r) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (RecordComponent rc : r.getClass().getRecordComponents()) {
            try {
                m.put(rc.getName(), rc.getAccessor().invoke(r));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return m;
    }

    private static String id(Map<String, Object> m) {
        String id = Json.texto(m, "id", "");
        if (id.isEmpty()) {
            throw new IllegalStateException("Item de catálogo sem id: " + m);
        }
        return id;
    }

    private static Pericia pericia(String nome, String arquivo) {
        Pericia p = Pericia.de(nome);
        if (p == null) {
            throw new IllegalStateException("Perícia desconhecida '" + nome + "' em " + arquivo + ".json");
        }
        return p;
    }

    private static List<String> textos(Map<String, Object> m, String chave) {
        List<String> l = new ArrayList<>();
        for (Object o : Json.lista(m, chave)) {
            l.add(String.valueOf(o));
        }
        return List.copyOf(l);
    }

    private static List<Map<String, Object>> objetos(String nome) {
        Object lido = ler(nome);
        if (!(lido instanceof List<?> l)) {
            throw new IllegalStateException(nome + ".json precisa ser uma lista");
        }
        List<Map<String, Object>> r = new ArrayList<>();
        for (Object o : l) {
            r.add(Json.comoMapa(o));
        }
        return r;
    }

    private static Object ler(String nome) {
        String caminho = "/catalogos/" + nome + ".json";
        try (InputStream in = Catalogo.class.getResourceAsStream(caminho)) {
            if (in == null) {
                throw new IllegalStateException("Catálogo não encontrado: " + caminho);
            }
            return Json.ler(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Erro lendo " + caminho, e);
        } catch (Json.ErroJson e) {
            throw new IllegalStateException("JSON inválido em " + caminho + ": " + e.getMessage(), e);
        }
    }
}
