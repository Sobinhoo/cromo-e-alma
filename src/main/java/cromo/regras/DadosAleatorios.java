package cromo.regras;

import java.security.SecureRandom;

/** d6 com SecureRandom, usado pelo servidor. */
public final class DadosAleatorios implements Dados {
    private final SecureRandom aleatorio = new SecureRandom();

    @Override
    public int d6() {
        return aleatorio.nextInt(6) + 1;
    }
}
