package cromo.regras;

import java.util.ArrayList;
import java.util.List;

/** Regras de criação de personagem (spec §6.5). */
public final class Criacao {
    public static final int PONTOS_ATRIBUTO = 9;
    public static final int PONTOS_PERICIA = 14;
    public static final int MAX_ATRIBUTO_CRIACAO = 4;
    public static final int MAX_PERICIA_CRIACAO = 3;

    private Criacao() {
    }

    public static List<String> validar(Ficha f, Catalogo c) {
        List<String> erros = new ArrayList<>();
        int gastosAtr = 0;
        for (Atributo a : Atributo.values()) {
            gastosAtr += f.atributo(a) - 1;
        }
        if (gastosAtr != PONTOS_ATRIBUTO) {
            erros.add("Distribua exatamente 9 pontos de atributo " + resto(PONTOS_ATRIBUTO - gastosAtr));
        }
        for (Atributo a : Atributo.values()) {
            if (f.atributo(a) > MAX_ATRIBUTO_CRIACAO) {
                erros.add("Atributo " + a.nome() + " acima de 4 na criação");
            }
        }
        int gastosPer = 0;
        for (Pericia p : Pericia.values()) {
            gastosPer += f.pericia(p);
        }
        if (gastosPer != PONTOS_PERICIA) {
            erros.add("Distribua exatamente 14 pontos de perícia " + resto(PONTOS_PERICIA - gastosPer));
        }
        for (Pericia p : Pericia.values()) {
            if (f.pericia(p) > MAX_PERICIA_CRIACAO) {
                erros.add("Perícia " + p.nome() + " acima de 3 na criação");
            }
        }
        if (!c.origens.containsKey(f.origem)) {
            erros.add("Escolha uma origem");
        }
        long ancorasValidas = f.ancoras.stream().filter(a -> a.nome != null && !a.nome.isBlank()).count();
        if (ancorasValidas < 3) {
            erros.add("Defina 3 âncoras");
        }
        long pivetes = f.talentos.stream()
                .map(c.talentos::get)
                .filter(t -> t != null && t.tier().equals("Pivete"))
                .count();
        if (pivetes < 1) {
            erros.add("Escolha 1 talento Pivete");
        }
        return erros;
    }

    private static String resto(int diferenca) {
        return diferenca > 0 ? "(faltam " + diferenca + ")" : "(sobram " + (-diferenca) + ")";
    }

    /** Preenche atributos, perícias, talento e equipamento a partir de um arquétipo. */
    public static void aplicarArquetipo(Ficha f, Catalogo.Arquetipo a) {
        f.arquetipo = a.id();
        for (Atributo at : Atributo.values()) {
            f.atributos.put(at, a.atributos().getOrDefault(at, 1));
        }
        for (Pericia p : Pericia.values()) {
            f.pericias.put(p, a.pericias().getOrDefault(p, 0));
        }
        f.talentos.clear();
        f.talentos.add(a.talento());
        f.armas.clear();
        f.implantes.clear();
        f.armadura = "";
        aplicarEquipamento(f, a.equipamento(), null);
    }

    /** Coloca cada item no lugar certo da ficha (arma, armadura ou implante). */
    public static void aplicarEquipamento(Ficha f, List<String> itens, Catalogo c) {
        for (String item : itens) {
            if (c != null && !c.existeItem(item)) {
                continue;
            }
            Catalogo cat = c != null ? c : CACHE.get();
            if (cat.armas.containsKey(item)) {
                if (!f.armas.contains(item)) {
                    f.armas.add(item);
                }
            } else if (cat.armaduras.containsKey(item)) {
                f.armadura = item;
            } else if (cat.implantes.containsKey(item) && !f.implantes.contains(item)) {
                f.implantes.add(item);
            }
        }
    }

    /** Catálogo carregado sob demanda, para quem chama sem passar um. */
    private static final class CACHE {
        private static final Catalogo C = Catalogo.carregar();

        static Catalogo get() {
            return C;
        }
    }
}
