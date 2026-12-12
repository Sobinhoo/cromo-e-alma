package cromo;

import java.util.Objects;

/** Afirmações mínimas para o executor de testes próprio. */
public final class Afirmar {
    private Afirmar() {
    }

    public static final class Falha extends AssertionError {
        public Falha(String msg) {
            super(msg);
        }
    }

    public static void verdade(boolean condicao, String msg) {
        if (!condicao) {
            throw new Falha(msg);
        }
    }

    public static void igual(Object esperado, Object obtido, String msg) {
        if (!Objects.equals(esperado, obtido)) {
            throw new Falha(msg + " — esperado <" + esperado + "> mas foi <" + obtido + ">");
        }
    }

    public static <T extends Throwable> T lanca(Class<T> tipo, Runnable acao, String msg) {
        try {
            acao.run();
        } catch (Throwable t) {
            if (tipo.isInstance(t)) {
                return tipo.cast(t);
            }
            throw new Falha(msg + " — esperava " + tipo.getSimpleName() + " mas veio " + t);
        }
        throw new Falha(msg + " — esperava " + tipo.getSimpleName() + " mas nada foi lançado");
    }
}
