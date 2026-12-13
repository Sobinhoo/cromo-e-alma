package cromo.servidor;

import static cromo.mesa.AcoesTeste.acao;

import cromo.Afirmar;
import cromo.Teste;
import cromo.json.Json;
import cromo.mesa.Jogador;
import cromo.mesa.Mesa;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import java.io.ByteArrayOutputStream;
import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Flow;

public final class ArmazemSupabaseTeste {
    static final Catalogo C = Catalogo.carregar();
    static final String URL = "https://abcd.supabase.co";

    /** Lê o corpo de um HttpRequest (o publisher só entrega por assinatura). */
    static String corpo(HttpRequest r) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        CompletableFuture<Void> fim = new CompletableFuture<>();
        r.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            @Override
            public void onSubscribe(Flow.Subscription s) {
                s.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer b) {
                byte[] bytes = new byte[b.remaining()];
                b.get(bytes);
                saida.writeBytes(bytes);
            }

            @Override
            public void onError(Throwable t) {
                fim.completeExceptionally(t);
            }

            @Override
            public void onComplete() {
                fim.complete(null);
            }
        });
        fim.join();
        return saida.toString(StandardCharsets.UTF_8);
    }

    /** Supabase de mentira: guarda em memória o que recebe e devolve no GET. */
    static final class SupabaseFalso implements ArmazemSupabase.Enviador {
        final Map<String, Object> linhas = new LinkedHashMap<>();
        final List<HttpRequest> pedidos = new ArrayList<>();

        @Override
        public ArmazemSupabase.Resposta enviar(HttpRequest r) {
            pedidos.add(r);
            if (r.method().equals("POST")) {
                for (Object o : (List<?>) Json.ler(corpo(r))) {
                    Map<String, Object> l = Json.comoMapa(o);
                    linhas.put(Json.texto(l, "codigo", ""), l);
                }
                return new ArmazemSupabase.Resposta(201, "");
            }
            return new ArmazemSupabase.Resposta(200, Json.escrever(new ArrayList<>(linhas.values())));
        }
    }

    @Teste
    static void testeSalvarMandaUpsertComCabecalhos() {
        SupabaseFalso f = new SupabaseFalso();
        ArmazemSupabase a = new ArmazemSupabase(URL, "eyJchave-teste", f);
        a.salvar(new Mesa("XYZ234", "Noite", "s"));
        HttpRequest r = f.pedidos.get(0);
        Afirmar.igual("POST", r.method(), "método");
        Afirmar.verdade(r.uri().toString().equals(URL + "/rest/v1/mesas"), "uri: " + r.uri());
        Afirmar.verdade(r.headers().firstValue("Prefer").orElse("").contains("resolution=merge-duplicates"), "Prefer");
        Afirmar.igual("eyJchave-teste", r.headers().firstValue("apikey").orElse(""), "apikey");
        Afirmar.igual("Bearer eyJchave-teste", r.headers().firstValue("Authorization").orElse(""), "Authorization");
        Map<String, Object> linha = Json.comoMapa(((List<?>) Json.ler(corpo(r))).get(0));
        Afirmar.igual("XYZ234", Json.texto(linha, "codigo", ""), "código no corpo");
        Afirmar.verdade(linha.get("dados") instanceof Map<?, ?>, "dados é objeto");
        Afirmar.igual("Supabase (abcd.supabase.co)", a.descricao(), "descrição sem chave");
    }

    @Teste
    static void testeChaveNovaVaiSoNoApikey() {
        SupabaseFalso f = new SupabaseFalso();
        new ArmazemSupabase(URL, "sb_secret_abc", f).salvar(new Mesa("XYZ234", "Noite", "s"));
        new ArmazemSupabase(URL, "eyJhbGciOi.x.y", f).salvar(new Mesa("XYZ235", "Noite", "s"));
        HttpRequest nova = f.pedidos.get(0), antiga = f.pedidos.get(1);
        Afirmar.igual("sb_secret_abc", nova.headers().firstValue("apikey").orElse(""), "apikey da chave nova");
        Afirmar.verdade(nova.headers().firstValue("Authorization").isEmpty(), "chave nova não vai no Authorization");
        Afirmar.igual("Bearer eyJhbGciOi.x.y", antiga.headers().firstValue("Authorization").orElse(""),
                "chave antiga (JWT) continua no Authorization");
    }

    @Teste
    static void testeIdaEVoltaPeloSupabaseFalso() {
        SupabaseFalso f = new SupabaseFalso();
        GerenciadorMesas g1 = new GerenciadorMesas(new ArmazemSupabase(URL, "k", f), C, new DadosAleatorios());
        Mesa m = g1.criar("Noite", "s");
        Jogador kai = g1.entrar(m.codigo, "Kai", null, null);
        g1.aplicar(m.codigo, kai.token(), acao("tipo", "ficha.criar"));
        g1.fechar();
        GerenciadorMesas g2 = new GerenciadorMesas(new ArmazemSupabase(URL, "k", f), C, new DadosAleatorios());
        try {
            Mesa volta = g2.obter(m.codigo).orElseThrow();
            Afirmar.igual(kai.id(), g2.jogadorPorToken(m.codigo, kai.token()).id(), "mesmo token reconecta");
            Afirmar.igual(1, volta.fichas.size(), "ficha voltou");
        } finally {
            g2.fechar();
        }
    }

    @Teste
    static void testeErroDoSupabaseNaoVazaChave() {
        ArmazemSupabase a = new ArmazemSupabase(URL, "segredo-123",
                r -> new ArmazemSupabase.Resposta(401, "{\"message\":\"chave segredo-123 inválida\"}"));
        RuntimeException e = Afirmar.lanca(RuntimeException.class, () -> a.salvar(new Mesa("XYZ234", "N", "s")), "401 lança");
        Afirmar.verdade(!e.getMessage().contains("segredo-123") && !e.getMessage().contains("message"),
                "mensagem sem chave nem corpo: " + e.getMessage());
        RuntimeException l = Afirmar.lanca(RuntimeException.class, a::carregarTodas, "GET 401 lança");
        Afirmar.verdade(!l.getMessage().contains("segredo-123"), "leitura sem chave");
    }
}
