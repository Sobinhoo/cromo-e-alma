package cromo.regras;

/** Combate letal: distância, cobertura, dano, blindagem e Morrendo (spec §6.7–6.8). */
public final class Combate {
    private Combate() {
    }

    public record ResultadoDano(int danoFinal, int absorvido, boolean integridadeMarcada, NivelFerimento nivelAntes,
            NivelFerimento nivelDepois, boolean entrouMorrendo, boolean morreu) {
    }

    public static int dificuldadeDistancia(String faixa, String cobertura) {
        int base = switch (faixa == null ? "" : faixa) {
            case "curta" -> 1;
            case "media" -> 2;
            case "longa" -> 3;
            case "extrema" -> 4;
            default -> 1;
        };
        int cob = switch (cobertura == null ? "" : cobertura) {
            case "meia" -> 1;
            case "total" -> 2;
            default -> 0;
        };
        return base + cob;
    }

    public static String faixaPorDistancia(int casas) {
        if (casas <= 6) {
            return "curta";
        }
        if (casas <= 15) {
            return "media";
        }
        if (casas <= 30) {
            return "longa";
        }
        return "extrema";
    }

    public static int danoBruto(Catalogo.Arma arma, Ficha atacante, int margem) {
        int corpo = arma.somaCorpo() ? atacante.atributo(Atributo.CORPO) / 2 : 0;
        return arma.dano() + corpo + Math.max(0, margem);
    }

    public static ResultadoDano aplicarDano(Ficha f, Catalogo c, int danoBruto, int ignoraBlindagem) {
        Derivados antes = Derivados.calcular(f, c);
        int bruto = Math.max(0, danoBruto);
        int blind = Math.max(0, antes.blindagemAtual() - Math.max(0, ignoraBlindagem));
        int danoFinal = Math.max(0, bruto - blind);
        int absorvido = bruto - danoFinal;
        int parteArmadura = antes.blindagemAtual() - antes.blindagemImplantes();
        boolean marcou = absorvido > 0 && parteArmadura > 0;
        if (marcou) {
            f.integridadeMarcada = Math.min(antes.integridadeMax(), f.integridadeMarcada + 1);
        }
        boolean jaMorrendo = antes.nivel() == NivelFerimento.MORRENDO;
        int total = f.ferimentos + danoFinal;
        boolean morreu = false;
        if (total > antes.totalCaixas()) {
            f.ferimentos = antes.totalCaixas();
            f.morto = true;
            morreu = true;
        } else {
            f.ferimentos = total;
        }
        f.ultimoDano = danoFinal;
        NivelFerimento depois = NivelFerimento.de(f.ferimentos, antes.caixasPorNivel());
        boolean entrou = !jaMorrendo && depois == NivelFerimento.MORRENDO && !morreu;
        if (depois == NivelFerimento.MORRENDO && f.turnosMorrendo == 0 && !morreu) {
            f.turnosMorrendo = 1;
        }
        return new ResultadoDano(danoFinal, absorvido, marcou, antes.nivel(), depois, entrou, morreu);
    }

    /** Teste de Morrendo: Corpo contra dificuldade igual aos turnos morrendo. */
    public static ResultadoRolagem testeMorrendo(Dados dados, Ficha f) {
        int dif = Math.max(1, Math.min(4, f.turnosMorrendo));
        ResultadoRolagem r = Rolagem.rolar(dados,
                new PedidoRolagem("Teste de Morrendo", f.atributo(Atributo.CORPO), 0, dif));
        if (r.sucesso()) {
            f.turnosMorrendo++;
        } else {
            f.morto = true;
        }
        return r;
    }

    public static void estabilizar(Ficha f) {
        f.turnosMorrendo = 0;
    }
}
