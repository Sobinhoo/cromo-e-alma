package cromo.servidor;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

/** Serve web/ e livro/ de dentro do jar. */
public final class ArquivosEstaticos implements HttpHandler {
    private static final Map<String, String> TIPOS = Map.ofEntries(
            Map.entry("html", "text/html; charset=utf-8"),
            Map.entry("css", "text/css; charset=utf-8"),
            Map.entry("js", "text/javascript; charset=utf-8"),
            Map.entry("mjs", "text/javascript; charset=utf-8"),
            Map.entry("json", "application/json; charset=utf-8"),
            Map.entry("md", "text/markdown; charset=utf-8"),
            Map.entry("svg", "image/svg+xml"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("ico", "image/x-icon"),
            Map.entry("woff2", "font/woff2"),
            Map.entry("ttf", "font/ttf"),
            Map.entry("txt", "text/plain; charset=utf-8"));

    @Override
    public void handle(HttpExchange ex) throws IOException {
        try (ex) {
            if (!ex.getRequestMethod().equals("GET") && !ex.getRequestMethod().equals("HEAD")) {
                responder(ex, 405, "text/plain; charset=utf-8", "Método não permitido".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String caminho = ex.getRequestURI().getPath();
            String bruto = ex.getRequestURI().getRawPath();
            String recurso = resolver(caminho, bruto);
            byte[] conteudo = recurso == null ? null : ler(recurso);
            if (conteudo == null) {
                responder(ex, 404, "text/plain; charset=utf-8", "Não encontrado".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String ext = recurso.substring(recurso.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            responder(ex, 200, TIPOS.getOrDefault(ext, "application/octet-stream"), conteudo);
        }
    }

    /** Caminho pedido -> recurso do classpath, ou null se for proibido. */
    static String resolver(String caminho, String bruto) {
        if (caminho == null || caminho.contains("..") || caminho.contains("\\") || caminho.contains("\u0000")
                || (bruto != null && bruto.toLowerCase(Locale.ROOT).contains("%2e"))) {
            return null;
        }
        if (caminho.equals("/") || caminho.isEmpty()) {
            return "web/index.html";
        }
        if (caminho.startsWith("/livro/")) {
            return caminho.substring(1);
        }
        if (caminho.endsWith("/")) {
            caminho = caminho + "index.html";
        }
        return "web" + caminho;
    }

    private static byte[] ler(String recurso) throws IOException {
        try (InputStream in = ArquivosEstaticos.class.getClassLoader().getResourceAsStream(recurso)) {
            return in == null ? null : in.readAllBytes();
        }
    }

    private static void responder(HttpExchange ex, int status, String tipo, byte[] corpo) throws IOException {
        ex.getResponseHeaders().set("Content-Type", tipo);
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        boolean head = ex.getRequestMethod().equals("HEAD");
        ex.sendResponseHeaders(status, head ? -1 : corpo.length);
        if (!head) {
            try (OutputStream os = ex.getResponseBody()) {
                os.write(corpo);
            }
        }
    }
}
