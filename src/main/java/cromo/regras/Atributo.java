package cromo.regras;

/** Os cinco atributos. */
public enum Atributo {
    CORPO("Corpo"),
    REFLEXOS("Reflexos"),
    TECNICA("Técnica"),
    INTELECTO("Intelecto"),
    FRIEZA("Frieza");

    private final String nome;

    Atributo(String nome) {
        this.nome = nome;
    }

    public String nome() {
        return nome;
    }
}
