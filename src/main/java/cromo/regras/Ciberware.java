package cromo.regras;

import java.util.Optional;

/** Regras de instalação de ciberware: espaços por parte, Capacidade e um único Sistema Operacional. */
public final class Ciberware {
    private Ciberware() {
    }

    public static Optional<String> motivoBloqueio(Ficha f, Catalogo c, String implanteId) {
        Catalogo.Implante novo = c.implantes.get(implanteId);
        if (novo == null) {
            return Optional.of("Implante desconhecido");
        }
        if (f.implantes.contains(implanteId)) {
            return Optional.of("Implante já instalado");
        }
        Derivados d = Derivados.calcular(f, c);
        int usados = d.espacosUsados().getOrDefault(novo.parte(), 0);
        if (usados >= Catalogo.ESPACOS.getOrDefault(novo.parte(), 0)) {
            if (novo.parte().equals("Sistema Operacional")) {
                return Optional.of("Só um Sistema Operacional");
            }
            return Optional.of("Sem espaço em " + novo.parte());
        }
        if (d.capacidadeUsada() + novo.capacidade() > d.capacidadeMax()) {
            return Optional.of("Capacidade insuficiente");
        }
        return Optional.empty();
    }
}
