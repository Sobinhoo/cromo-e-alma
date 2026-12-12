package cromo.servidor;

/** As mesas guardadas ainda não foram carregadas: o servidor responde 503. */
public final class IndisponivelException extends RuntimeException {
    public static final String MENSAGEM =
            "O arquivo de mesas está fora do ar. Se durar, reative o projeto no painel do Supabase.";

    public IndisponivelException() {
        super(MENSAGEM);
    }
}
