package cromo.servidor;

import cromo.json.Json;
import cromo.mesa.Mesa;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Guarda as mesas numa tabela do Supabase pela API REST (PostgREST), só com o JDK.
 * A chave nunca aparece em mensagens de erro nem no log.
 */
public final class ArmazemSupabase implements Armazem {
    /** Quem faz o pedido HTTP: o real usa HttpClient; os testes trocam por um falso. */
    @FunctionalInterface
    public interface Enviador {
        Resposta enviar(HttpRequest r) throws IOException, InterruptedException;
    }

    public record Resposta(int status, String corpo) {
    }

    private final String url;
    private final String chave;
    private final Enviador enviador;

    public ArmazemSupabase(String url, String chave, Enviador enviador) {
        this.url = url.replaceAll("/+$", "");
        this.chave = chave;
        this.enviador = enviador;
    }

    public static ArmazemSupabase real(String url, String chave) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        return new ArmazemSupabase(url, chave, r -> {
            HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Resposta(resp.statusCode(), resp.body());
        });
    }

    @Override
    public String descricao() {
        String host = URI.create(url).getHost();
        return "Supabase (" + (host == null ? "?" : host) + ")";
    }

    private HttpRequest.Builder pedido(String caminho) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url + caminho))
                .timeout(Duration.ofSeconds(15))
                .header("apikey", chave);
        // A chave antiga (service_role) é um JWT e vai também como Bearer; a nova (sb_secret_...) só no apikey.
        if (!chave.startsWith("sb_")) {
            b.header("Authorization", "Bearer " + chave);
        }
        return b;
    }

    private Resposta enviar(HttpRequest r) {
        Resposta resp;
        try {
            resp = enviador.enviar(r);
        } catch (IOException e) {
            throw new UncheckedIOException("Supabase fora de alcance (" + e.getClass().getSimpleName() + ")", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Pedido ao Supabase interrompido");
        }
        if (resp.status() >= 300) {
            throw new UncheckedIOException("Supabase respondeu " + resp.status(), new IOException("status " + resp.status()));
        }
        return resp;
    }

    @Override
    public void salvar(Mesa mesa) {
        Map<String, Object> linha = new LinkedHashMap<>();
        synchronized (mesa) {
            linha.put("codigo", mesa.codigo);
            linha.put("dados", mesa.paraMapa());
        }
        linha.put("atualizada", Instant.now().toString());
        String corpo = Json.escrever(List.of(linha));
        enviar(pedido("/rest/v1/mesas")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8))
                .build());
    }

    @Override
    public List<Mesa> carregarTodas() {
        Resposta r = enviar(pedido("/rest/v1/mesas?select=codigo,dados").GET().build());
        List<Mesa> mesas = new ArrayList<>();
        Object lido = Json.ler(r.corpo());
        if (!(lido instanceof List<?> linhas)) {
            throw new IllegalStateException("Supabase devolveu algo que não é uma lista");
        }
        for (Object o : linhas) {
            try {
                Map<String, Object> l = Json.comoMapa(o);
                Mesa m = Mesa.deMapa(Json.comoMapa(l.get("dados")));
                if (m.codigo == null || m.codigo.isBlank()) {
                    throw new IllegalStateException("linha sem código de mesa");
                }
                mesas.add(m);
            } catch (RuntimeException e) {
                System.err.println("Aviso: ignorei uma mesa do Supabase (" + e.getMessage() + ")");
            }
        }
        return mesas;
    }
}
