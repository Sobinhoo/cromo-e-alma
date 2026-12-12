package cromo.servidor;

import cromo.Afirmar;
import cromo.Teste;
import java.time.Duration;
import java.time.Instant;

public final class LimitadorTeste {
    @Teste
    static void testeJanelaDeslizante() {
        Instant[] agora = {Instant.parse("2026-12-12T20:00:00Z")};
        Limitador l = new Limitador(5, Duration.ofMinutes(1), () -> agora[0]);
        for (int i = 0; i < 5; i++) {
            Afirmar.verdade(l.permitir("a"), "tentativa " + (i + 1));
        }
        Afirmar.verdade(!l.permitir("a"), "sexta negada");
        Afirmar.verdade(l.permitir("b"), "outra chave livre");
        agora[0] = agora[0].plusSeconds(61);
        Afirmar.verdade(l.permitir("a"), "depois da janela volta");
        Limitador s = new Limitador(2, Duration.ofMinutes(1), () -> agora[0]);
        Afirmar.verdade(!s.bloqueado("x"), "livre");
        s.registrar("x");
        s.registrar("x");
        Afirmar.verdade(s.bloqueado("x"), "bloqueado após 2 registros");
    }
}
