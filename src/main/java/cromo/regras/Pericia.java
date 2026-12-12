package cromo.regras;

/** As vinte perícias, quatro por atributo. */
public enum Pericia {
    ATLETISMO("Atletismo", Atributo.CORPO),
    BRIGA("Briga", Atributo.CORPO),
    INTIMIDACAO("Intimidação", Atributo.CORPO),
    RESISTENCIA("Resistência", Atributo.CORPO),
    ARMAS_DE_FOGO("Armas de Fogo", Atributo.REFLEXOS),
    LAMINAS("Lâminas", Atributo.REFLEXOS),
    ESQUIVA("Esquiva", Atributo.REFLEXOS),
    PILOTAGEM("Pilotagem", Atributo.REFLEXOS),
    ENGENHARIA("Engenharia", Atributo.TECNICA),
    MEDICINA("Medicina", Atributo.TECNICA),
    DEMOLICAO("Demolição", Atributo.TECNICA),
    SEGURANCA("Segurança", Atributo.TECNICA),
    NETRUNNING("Netrunning", Atributo.INTELECTO),
    INVESTIGACAO("Investigação", Atributo.INTELECTO),
    CONHECIMENTO("Conhecimento", Atributo.INTELECTO),
    PERCEPCAO("Percepção", Atributo.INTELECTO),
    FURTIVIDADE("Furtividade", Atributo.FRIEZA),
    LABIA("Lábia", Atributo.FRIEZA),
    SANGUE_FRIO("Sangue-frio", Atributo.FRIEZA),
    MANHA("Manha", Atributo.FRIEZA);

    private final String nome;
    private final Atributo atributo;

    Pericia(String nome, Atributo atributo) {
        this.nome = nome;
        this.atributo = atributo;
    }

    public String nome() {
        return nome;
    }

    public Atributo atributo() {
        return atributo;
    }

    /** Converte o name() em Pericia, ou null se não existir. */
    public static Pericia de(String nome) {
        try {
            return nome == null ? null : Pericia.valueOf(nome);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
