package cromo.servidor;

import com.sun.net.httpserver.HttpServer;
import cromo.regras.Catalogo;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Servidor HTTP da mesa: API, tempo real e arquivos do navegador. */
public final class Servidor {
    private final int porta;
    private final GerenciadorMesas gerenciador;
    private final Catalogo catalogo;
    private HttpServer http;
    private ExecutorService executor;
    private CanaisSse canais;
    private String enderecoAmigos = "";

    public Servidor(int porta, GerenciadorMesas gerenciador, Catalogo catalogo) {
        this.porta = porta;
        this.gerenciador = gerenciador;
        this.catalogo = catalogo;
    }

    /** Endereço que os amigos usam (ex.: http://26.x.x.x:7077 do Radmin); o convite usa ele quando o mestre abriu pelo localhost. */
    public void definirEnderecoAmigos(String endereco) {
        this.enderecoAmigos = endereco == null ? "" : endereco;
    }

    public void iniciar() {
        try {
            http = HttpServer.create(new InetSocketAddress(porta), 0);
        } catch (IOException e) {
            throw new UncheckedIOException("Não consegui abrir a porta " + porta
                    + ". Outro programa está usando? Tente --porta 7078.", e);
        }
        canais = new CanaisSse(catalogo);
        gerenciador.aoMudar((mesa, versao) -> canais.notificar(mesa));
        executor = Executors.newVirtualThreadPerTaskExecutor();
        http.setExecutor(executor);
        http.createContext("/api/", new ApiHandler(gerenciador, canais, catalogo, "1".equals(System.getenv("CONFIAR_PROXY")),
                enderecoAmigos));
        http.createContext("/", new ArquivosEstaticos());
        http.start();
    }

    public int portaReal() {
        return http.getAddress().getPort();
    }

    public void parar() {
        if (canais != null) {
            canais.fechar();
        }
        if (http != null) {
            http.stop(0);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
