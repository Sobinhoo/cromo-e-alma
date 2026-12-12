package cromo.regras;

/** Faixas da trilha de Ruído (ciberpsique). */
public enum FaixaRuido {
    ESTAVEL("Estável", 0),
    ESTATICA("Estática", 1),
    DISTORCAO("Distorção", 2),
    SURTO("Surto", 2);

    private final String nome;
    private final int penalidadeSocial;

    FaixaRuido(String nome, int penalidadeSocial) {
        this.nome = nome;
        this.penalidadeSocial = penalidadeSocial;
    }

    public String nome() {
        return nome;
    }

    public int penalidadeSocial() {
        return penalidadeSocial;
    }

    public static FaixaRuido de(int ruido) {
        if (ruido >= 10) {
            return SURTO;
        }
        if (ruido >= 7) {
            return DISTORCAO;
        }
        if (ruido >= 4) {
            return ESTATICA;
        }
        return ESTAVEL;
    }
}
