package cromo.regras;

import java.util.Locale;
import java.util.OptionalInt;

/** Quanto tempo (em turnos) a Trauma Team leva para chegar. */
public final class TraumaTeam {
    private TraumaTeam() {
    }

    public static OptionalInt chegada(Dados dados, String plano, String local) {
        String l = local == null ? "" : local.toLowerCase(Locale.ROOT);
        if (l.contains("dogtown") || l.contains("badlands")) {
            return OptionalInt.empty();
        }
        return switch (plano == null ? "" : plano) {
            case "Prata" -> OptionalInt.of(dados.d6() + 2);
            case "Ouro" -> OptionalInt.of(dados.d6());
            case "Platina" -> OptionalInt.of((dados.d6() + 1) / 2);
            default -> OptionalInt.empty();
        };
    }
}
