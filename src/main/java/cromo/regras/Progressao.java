package cromo.regras;

/** Gasto de XP (spec §6.12). */
public final class Progressao {
    public static final int MAX_ATRIBUTO = 6;
    public static final int MAX_PERICIA = 5;
    public static final int CUSTO_TALENTO = 4;

    private Progressao() {
    }

    public static int custo(String tipo, int novoNivel) {
        return switch (tipo) {
            case "pericia" -> novoNivel * 2;
            case "atributo" -> novoNivel * 5;
            case "talento" -> CUSTO_TALENTO;
            default -> throw new IllegalStateException("Tipo de compra desconhecido: " + tipo);
        };
    }

    public static void comprar(Ficha f, Catalogo c, String tipo, String alvo) {
        switch (tipo == null ? "" : tipo) {
            case "pericia" -> {
                Pericia p = Pericia.de(alvo);
                if (p == null) {
                    throw new IllegalStateException("Perícia desconhecida");
                }
                int novo = f.pericia(p) + 1;
                if (novo > MAX_PERICIA) {
                    throw new IllegalStateException("Perícia " + p.nome() + " já está no máximo (5)");
                }
                pagar(f, custo("pericia", novo));
                f.pericias.put(p, novo);
            }
            case "atributo" -> {
                Atributo a;
                try {
                    a = Atributo.valueOf(alvo);
                } catch (IllegalArgumentException | NullPointerException e) {
                    throw new IllegalStateException("Atributo desconhecido");
                }
                int novo = f.atributo(a) + 1;
                if (novo > MAX_ATRIBUTO) {
                    throw new IllegalStateException("Atributo " + a.nome() + " já está no máximo (6)");
                }
                pagar(f, custo("atributo", novo));
                f.atributos.put(a, novo);
            }
            case "talento" -> {
                Catalogo.Talento t = c.talentos.get(alvo);
                if (t == null) {
                    throw new IllegalStateException("Talento desconhecido");
                }
                if (f.talentos.contains(alvo)) {
                    throw new IllegalStateException("Você já tem este talento");
                }
                int indice = Catalogo.TIERS.indexOf(t.tier());
                int atributoMin = 2 + indice;
                int credMin = indice * 3;
                if (f.atributo(t.atributo()) < atributoMin) {
                    throw new IllegalStateException("Precisa de " + t.atributo().nome() + " " + atributoMin
                            + " para um talento " + t.tier());
                }
                if (f.cred < credMin) {
                    throw new IllegalStateException("Precisa de Street Cred " + credMin + " para um talento " + t.tier());
                }
                pagar(f, CUSTO_TALENTO);
                f.talentos.add(alvo);
            }
            default -> throw new IllegalStateException("Tipo de compra desconhecido");
        }
    }

    private static void pagar(Ficha f, int custo) {
        if (f.xp < custo) {
            throw new IllegalStateException("XP insuficiente: precisa de " + custo + ", tem " + f.xp);
        }
        f.xp -= custo;
    }
}
