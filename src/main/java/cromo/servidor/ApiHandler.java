package cromo.servidor;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import cromo.json.Json;
import cromo.mesa.AcaoNegada;
import cromo.mesa.Jogador;
import cromo.mesa.Mesa;
import cromo.mesa.PalavrasSenha;
import cromo.regras.Catalogo;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Rotas /api/... (JSON em UTF-8). */
public final class ApiHandler implements HttpHandler {
    static final int CORPO_MAXIMO = 1_000_000;

    private final GerenciadorMesas gerenciador;
    private final CanaisSse canais;
    private final String catalogoJson;
    private final boolean confiarProxy;
    private final String enderecoAmigos;

    /** Erro com status HTTP. */
    static final class ErroHttp extends RuntimeException {
        final int status;

        ErroHttp(int status, String mensagem) {
            super(mensagem);
            this.status = status;
        }
    }

    public ApiHandler(GerenciadorMesas gerenciador, CanaisSse canais, Catalogo catalogo, boolean confiarProxy) {
        this(gerenciador, canais, catalogo, confiarProxy, "");
    }

    public ApiHandler(GerenciadorMesas gerenciador, CanaisSse canais, Catalogo catalogo, boolean confiarProxy,
            String enderecoAmigos) {
        this.enderecoAmigos = enderecoAmigos;
        this.confiarProxy = confiarProxy;
        this.gerenciador = gerenciador;
        this.canais = canais;
        this.catalogoJson = Json.escrever(catalogo.paraMapa());
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String metodo = ex.getRequestMethod();
        String[] partes = ex.getRequestURI().getPath().replaceAll("/+$", "").split("/");
        // partes: "", "api", ...
        try {
            if (partes.length == 3 && partes[2].equals("ping") && metodo.equals("GET")) {
                responder(ex, 200, Json.escrever(Map.of("ok", true, "carregado", gerenciador.carregado(),
                        "endereco", enderecoAmigos)));
                return;
            }
            if (partes.length == 3 && partes[2].equals("catalogo") && metodo.equals("GET")) {
                responder(ex, 200, catalogoJson);
                return;
            }
            if (partes.length == 3 && partes[2].equals("mesas") && metodo.equals("POST")) {
                Map<String, Object> corpo = corpo(ex);
                String nomeJogador = Json.texto(corpo, "nomeJogador", "").strip();
                if (nomeJogador.isEmpty()) {
                    nomeJogador = "Mestre";
                }
                String nomeMesa = Json.texto(corpo, "nome", "").strip();
                if (nomeMesa.isEmpty()) {
                    nomeMesa = "Mesa de " + nomeJogador;
                }
                String senha = corpo.get("senhaMestre") == null ? "" : String.valueOf(corpo.get("senhaMestre"));
                String gerada = senha.isBlank() ? PalavrasSenha.gerar() : null;
                if (gerada != null) {
                    senha = gerada;
                }
                Mesa m = gerenciador.criar(nomeMesa, senha, ipDoCliente(ex, confiarProxy));
                Jogador j = gerenciador.entrar(m.codigo, nomeJogador, null, senha);
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("codigo", m.codigo);
                r.put("token", j.token());
                r.put("jogadorId", j.id());
                r.put("mestre", j.mestre());
                if (gerada != null) {
                    r.put("senhaGerada", gerada);
                }
                responder(ex, 200, Json.escrever(r));
                return;
            }
            if (partes.length == 5 && partes[2].equals("mesas")) {
                if (!gerenciador.carregado()) {
                    throw new IndisponivelException();
                }
                String codigo = partes[3];
                Mesa mesa = gerenciador.obter(codigo).orElseThrow(() -> new ErroHttp(404, "Mesa não encontrada"));
                switch (partes[4] + " " + metodo) {
                    case "entrar POST" -> {
                        Map<String, Object> corpo = corpo(ex);
                        String token = corpo.get("token") == null ? null : Json.texto(corpo, "token", null);
                        String senha = corpo.get("senhaMestre") == null ? null : Json.texto(corpo, "senhaMestre", null);
                        Jogador j = gerenciador.entrar(mesa.codigo, Json.texto(corpo, "nome", ""), token, senha,
                                ipDoCliente(ex, confiarProxy));
                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("codigo", mesa.codigo);
                        r.put("token", j.token());
                        r.put("jogadorId", j.id());
                        r.put("mestre", j.mestre());
                        responder(ex, 200, Json.escrever(r));
                    }
                    case "acao POST" -> {
                        Map<String, Object> corpo = corpo(ex);
                        String token = exigir(corpo, "token");
                        Object acao = corpo.get("acao");
                        if (!(acao instanceof Map<?, ?>)) {
                            throw new ErroHttp(400, "Campo 'acao' faltando");
                        }
                        gerenciador.aplicar(mesa.codigo, token, Json.comoMapa(acao));
                        responder(ex, 200, "{\"ok\":true}");
                    }
                    case "eventos GET" -> {
                        String token = parametro(ex.getRequestURI().getRawQuery(), "token").orElse("");
                        Jogador j = gerenciador.jogadorPorToken(mesa.codigo, token);
                        ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
                        ex.getResponseHeaders().set("Cache-Control", "no-cache");
                        ex.getResponseHeaders().set("X-Accel-Buffering", "no");
                        ex.sendResponseHeaders(200, 0);
                        canais.atender(mesa, j.id(), ex.getResponseBody());
                        ex.close();
                    }
                    default -> throw new ErroHttp(404, "Rota não encontrada");
                }
                return;
            }
            throw new ErroHttp(404, "Rota não encontrada");
        } catch (LimiteException e) {
            erro(ex, 429, e.getMessage());
        } catch (IndisponivelException e) {
            erro(ex, 503, e.getMessage());
        } catch (ErroHttp e) {
            erro(ex, e.status, e.getMessage());
        } catch (Json.ErroJson e) {
            erro(ex, 400, "JSON inválido: " + e.getMessage());
        } catch (AcaoNegada e) {
            erro(ex, e.getMessage().equals("Mesa não encontrada") ? 404 : 403, e.getMessage());
        } catch (RuntimeException e) {
            System.err.println("Erro inesperado em " + ex.getRequestURI() + ": " + e);
            erro(ex, 400, "Pedido inválido: " + e.getMessage());
        }
    }

    /** Atrás do proxy do Render, o IP real vem no primeiro item de X-Forwarded-For. */
    static String ipDoCliente(HttpExchange ex, boolean confiarProxy) {
        if (confiarProxy) {
            String xff = ex.getRequestHeaders().getFirst("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                return xff.split(",")[0].strip();
            }
        }
        return ex.getRemoteAddress().getAddress().getHostAddress();
    }

    private static Map<String, Object> corpo(HttpExchange ex) throws IOException {
        byte[] bytes;
        try (InputStream in = ex.getRequestBody()) {
            bytes = in.readNBytes(CORPO_MAXIMO + 1);
        }
        if (bytes.length > CORPO_MAXIMO) {
            throw new ErroHttp(400, "Pedido grande demais");
        }
        Object v = Json.ler(new String(bytes, StandardCharsets.UTF_8));
        if (!(v instanceof Map<?, ?>)) {
            throw new ErroHttp(400, "O corpo precisa ser um objeto JSON");
        }
        return Json.comoMapa(v);
    }

    private static String exigir(Map<String, Object> corpo, String campo) {
        Object v = corpo.get(campo);
        if (v == null || String.valueOf(v).isBlank()) {
            throw new ErroHttp(400, "Campo '" + campo + "' faltando");
        }
        return String.valueOf(v);
    }

    static Optional<String> parametro(String query, String nome) {
        if (query == null) {
            return Optional.empty();
        }
        for (String par : query.split("&")) {
            int i = par.indexOf('=');
            if (i > 0 && par.substring(0, i).equals(nome)) {
                return Optional.of(URLDecoder.decode(par.substring(i + 1), StandardCharsets.UTF_8));
            }
        }
        return Optional.empty();
    }

    private static void erro(HttpExchange ex, int status, String mensagem) throws IOException {
        responder(ex, status, Json.escrever(Map.of("erro", mensagem == null ? "Erro" : mensagem)));
    }

    private static void responder(HttpExchange ex, int status, String json) throws IOException {
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }
}
