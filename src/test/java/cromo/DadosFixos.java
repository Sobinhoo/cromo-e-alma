package cromo;

import cromo.regras.Dados;

/** Dados com resultados predefinidos, devolvidos em ordem. */
public final class DadosFixos implements Dados {
    private final int[] valores;
    private int proximo;

    public DadosFixos(int... valores) {
        this.valores = valores;
    }

    @Override
    public int d6() {
        if (proximo >= valores.length) {
            throw new IllegalStateException("DadosFixos acabou após " + valores.length + " dados");
        }
        return valores[proximo++];
    }

    public int usados() {
        return proximo;
    }
}
