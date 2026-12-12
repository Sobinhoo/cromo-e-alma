package cromo.regras;

/** Níveis da trilha de ferimentos. */
public enum NivelFerimento {
    ILESO("Ileso", 0),
    ARRANHADO("Arranhado", 0),
    FERIDO("Ferido", 1),
    GRAVE("Grave", 2),
    CRITICO("Crítico", 3),
    MORRENDO("Morrendo", 3);

    private final String nome;
    private final int penalidade;

    NivelFerimento(String nome, int penalidade) {
        this.nome = nome;
        this.penalidade = penalidade;
    }

    public String nome() {
        return nome;
    }

    public int penalidade() {
        return penalidade;
    }

    /** Nível para um total de caixas marcadas. */
    public static NivelFerimento de(int ferimentos, int caixasPorNivel) {
        if (ferimentos <= 0) {
            return ILESO;
        }
        int indice = (ferimentos + caixasPorNivel - 1) / caixasPorNivel;
        return values()[Math.min(indice, 5)];
    }
}
