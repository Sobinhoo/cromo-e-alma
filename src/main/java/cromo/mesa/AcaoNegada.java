package cromo.mesa;

/** Ação recusada pelas regras ou pelas permissões; a mensagem vai para o jogador. */
public final class AcaoNegada extends RuntimeException {
    public AcaoNegada(String mensagem) {
        super(mensagem);
    }
}
