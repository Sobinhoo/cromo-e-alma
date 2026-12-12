package cromo.servidor;

/** Pedido demais vindo do mesmo lugar: o servidor responde 429. */
public final class LimiteException extends RuntimeException {
    public LimiteException(String mensagem) {
        super(mensagem);
    }
}
