package cromo.servidor;

import cromo.Afirmar;
import cromo.Teste;
import cromo.json.Json;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import cromo.regras.Ficha;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public final class ServidorTeste {
    static final Catalogo C = Catalogo.carregar();
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    record Ambiente(Servidor servidor, GerenciadorMesas gerenciador, String base) {
        void parar() {
            servidor.parar();
            gerenciador.fechar();
        }
    }

    static Ambiente subir() throws Exception {
        return subir(new ArmazemArquivos(Files.createTempDirectory("cromo-srv")));
    }

    static Ambiente subir(Armazem armazem) throws Exception {
        GerenciadorMesas g = new GerenciadorMesas(armazem, C, new DadosAleatorios());
        Servidor s = new Servidor(0, g, C);
        s.iniciar();
        return new Ambiente(s, g, "http://localhost:" + s.portaReal());
    }

    static HttpResponse<String> post(String url, String corpo) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build(), HttpResponse.BodyHandlers.ofString());
    }

    static HttpResponse<String> get(String url) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    static Map<String, Object> json(HttpResponse<String> r) {
        return Json.comoMapa(Json.ler(r.body()));
    }

    @Teste
    static void testeCriarEntrarEAgir() throws Exception {
        Ambiente a = subir();
        try {
            HttpResponse<String> r = post(a.base() + "/api/mesas",
                    "{\"nome\":\"Noite\",\"senhaMestre\":\"neon\",\"nomeJogador\":\"Mestra\"}");
            Afirmar.igual(200, r.statusCode(), "criar: " + r.body());
            String codigo = Json.texto(json(r), "codigo", "");
            Afirmar.igual(6, codigo.length(), "código");
            HttpResponse<String> e = post(a.base() + "/api/mesas/" + codigo + "/entrar", "{\"nome\":\"Kai\"}");
            Afirmar.igual(200, e.statusCode(), "entrar: " + e.body());
            String token = Json.texto(json(e), "token", "");
            Afirmar.verdade(!Json.logico(json(e), "mestre", true), "não é mestre");
            HttpResponse<String> acao = post(a.base() + "/api/mesas/" + codigo + "/acao",
                    "{\"token\":\"" + token + "\",\"acao\":{\"tipo\":\"chat\",\"texto\":\"olá\"}}");
            Afirmar.igual(200, acao.statusCode(), "ação: " + acao.body());
            Afirmar.verdade(Json.logico(json(acao), "ok", false), "ok");
            HttpResponse<String> cat = get(a.base() + "/api/catalogo");
            Afirmar.igual(200, cat.statusCode(), "catálogo");
            Afirmar.verdade(cat.body().contains("sandevistan"), "catálogo tem implantes");
            Afirmar.igual(404, post(a.base() + "/api/mesas/NAOHA9/entrar", "{\"nome\":\"x\"}").statusCode(),
                    "mesa inexistente");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeJsonInvalidoDaErro400() throws Exception {
        Ambiente a = subir();
        try {
            HttpResponse<String> r = post(a.base() + "/api/mesas", "{");
            Afirmar.igual(400, r.statusCode(), "400");
            Afirmar.verdade(json(r).containsKey("erro"), "tem erro");
            HttpResponse<String> c = post(a.base() + "/api/mesas",
                    "{\"nome\":\"N\",\"senhaMestre\":\"s\",\"nomeJogador\":\"M\"}");
            String codigo = Json.texto(json(c), "codigo", "");
            String token = Json.texto(json(c), "token", "");
            Afirmar.igual(400, post(a.base() + "/api/mesas/" + codigo + "/acao", "{\"token\":\"" + token + "\"}")
                    .statusCode(), "sem ação");
            Afirmar.igual(400, post(a.base() + "/api/mesas/" + codigo + "/acao", "[1,2]").statusCode(), "não objeto");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeAcaoNegadaDa403() throws Exception {
        Ambiente a = subir();
        try {
            HttpResponse<String> c = post(a.base() + "/api/mesas",
                    "{\"nome\":\"N\",\"senhaMestre\":\"s\",\"nomeJogador\":\"M\"}");
            String codigo = Json.texto(json(c), "codigo", "");
            String tA = Json.texto(json(post(a.base() + "/api/mesas/" + codigo + "/entrar", "{\"nome\":\"A\"}")), "token", "");
            String tB = Json.texto(json(post(a.base() + "/api/mesas/" + codigo + "/entrar", "{\"nome\":\"B\"}")), "token", "");
            post(a.base() + "/api/mesas/" + codigo + "/acao", "{\"token\":\"" + tA + "\",\"acao\":{\"tipo\":\"ficha.criar\"}}");
            Ficha fa = a.gerenciador().obter(codigo).get().fichas.values().iterator().next();
            HttpResponse<String> r = post(a.base() + "/api/mesas/" + codigo + "/acao", "{\"token\":\"" + tB
                    + "\",\"acao\":{\"tipo\":\"ficha.atualizar\",\"fichaId\":\"" + fa.id + "\",\"ficha\":{\"nome\":\"X\"}}}");
            Afirmar.igual(403, r.statusCode(), "403");
            Afirmar.igual("Você não pode mexer nesta ficha", Json.texto(json(r), "erro", ""), "mensagem");
            Afirmar.igual(403, post(a.base() + "/api/mesas/" + codigo + "/acao",
                    "{\"token\":\"falso\",\"acao\":{\"tipo\":\"chat\",\"texto\":\"x\"}}").statusCode(), "token falso");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeSseRecebeEstado() throws Exception {
        Ambiente a = subir();
        try {
            HttpResponse<String> c = post(a.base() + "/api/mesas",
                    "{\"nome\":\"N\",\"senhaMestre\":\"s\",\"nomeJogador\":\"M\"}");
            String codigo = Json.texto(json(c), "codigo", "");
            String token = Json.texto(json(c), "token", "");
            HttpResponse<Stream<String>> sse = HTTP.send(HttpRequest.newBuilder(
                    URI.create(a.base() + "/api/mesas/" + codigo + "/eventos?token=" + token)).GET().build(),
                    HttpResponse.BodyHandlers.ofLines());
            Afirmar.igual(200, sse.statusCode(), "200");
            Afirmar.verdade(sse.headers().firstValue("Content-Type").orElse("").startsWith("text/event-stream"), "tipo");
            BlockingQueue<String> linhas = new ArrayBlockingQueue<>(100);
            Iterator<String> it = sse.body().iterator();
            Thread leitor = Thread.ofVirtual().start(() -> {
                try {
                    while (it.hasNext()) {
                        String l = it.next();
                        if (l.startsWith("data: ")) {
                            linhas.offer(l.substring(6));
                        }
                    }
                } catch (RuntimeException fim) {
                    // conexão fechada
                }
            });
            String primeira = linhas.poll(5, TimeUnit.SECONDS);
            Afirmar.verdade(primeira != null, "recebeu o primeiro estado");
            Map<String, Object> v1 = Json.comoMapa(Json.ler(primeira));
            Afirmar.igual(codigo, v1.get("codigo"), "código");
            long versao1 = ((Number) v1.get("versao")).longValue();
            post(a.base() + "/api/mesas/" + codigo + "/acao",
                    "{\"token\":\"" + token + "\",\"acao\":{\"tipo\":\"chat\",\"texto\":\"oi\"}}");
            long versao2 = -1;
            long limite = System.currentTimeMillis() + 5000;
            while (versao2 <= versao1 && System.currentTimeMillis() < limite) {
                String l = linhas.poll(5, TimeUnit.SECONDS);
                if (l != null) {
                    versao2 = ((Number) Json.comoMapa(Json.ler(l)).get("versao")).longValue();
                }
            }
            Afirmar.verdade(versao2 > versao1, "versão maior: " + versao1 + " -> " + versao2);
            Afirmar.igual(403, get(a.base() + "/api/mesas/" + codigo + "/eventos?token=falso").statusCode(),
                    "token falso no SSE");
            leitor.interrupt();
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeEstaticoBloqueiaTraversal() throws Exception {
        Ambiente a = subir();
        try {
            HttpResponse<String> inicio = get(a.base() + "/");
            Afirmar.igual(200, inicio.statusCode(), "página inicial");
            Afirmar.verdade(inicio.body().contains("fan-made"), "aviso fan-made");
            Afirmar.verdade(inicio.headers().firstValue("Content-Type").orElse("").startsWith("text/html"), "html");
            Afirmar.igual(404, get(a.base() + "/../build.ps1").statusCode(), "traversal");
            Afirmar.igual(404, get(a.base() + "/%2e%2e/cromo/Main.class").statusCode(), "traversal codificado");
            Afirmar.igual(404, get(a.base() + "/nao-existe.js").statusCode(), "inexistente");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testePingDizOEnderecoParaOsAmigos() throws Exception {
        GerenciadorMesas g = new GerenciadorMesas(new ArmazemArquivos(Files.createTempDirectory("cromo-end")), C, new DadosAleatorios());
        Servidor s = new Servidor(0, g, C);
        s.definirEnderecoAmigos("http://26.1.2.3:7077");
        s.iniciar();
        Ambiente a = new Ambiente(s, g, "http://localhost:" + s.portaReal());
        try {
            Afirmar.igual("http://26.1.2.3:7077", Json.texto(json(get(a.base() + "/api/ping")), "endereco", ""), "endereço no ping");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testePingRespondeMesmoSemCarregar() throws Exception {
        Ambiente a = subir(new ArmazemTeste.ArmazemFalso(Integer.MAX_VALUE));
        try {
            HttpResponse<String> p = get(a.base() + "/api/ping");
            Afirmar.igual(200, p.statusCode(), "ping");
            Afirmar.verdade(!Json.logico(json(p), "carregado", true), "carregado false");
            HttpResponse<String> r = post(a.base() + "/api/mesas", "{\"nome\":\"N\",\"senhaMestre\":\"s\"}");
            Afirmar.igual(503, r.statusCode(), "503");
            Afirmar.igual("O arquivo de mesas está fora do ar. Se durar, reative o projeto no painel do Supabase.",
                    Json.texto(json(r), "erro", ""), "mensagem");
        } finally {
            a.parar();
        }
    }

    static String criarMesa(Ambiente a) throws Exception {
        HttpResponse<String> c = post(a.base() + "/api/mesas", "{\"nome\":\"N\",\"senhaMestre\":\"neon\",\"nomeJogador\":\"M\"}");
        Afirmar.igual(200, c.statusCode(), "criar: " + c.body());
        return Json.texto(json(c), "codigo", "");
    }

    @Teste
    static void testeSenhaErradaDa403ESextaDa429() throws Exception {
        Ambiente a = subir();
        try {
            String codigo = criarMesa(a);
            for (int i = 0; i < 5; i++) {
                HttpResponse<String> r = post(a.base() + "/api/mesas/" + codigo + "/entrar", "{\"nome\":\"X\",\"senhaMestre\":\"errada\"}");
                Afirmar.igual(403, r.statusCode(), "tentativa " + (i + 1));
                Afirmar.igual("Senha de mestre errada", Json.texto(json(r), "erro", ""), "mensagem");
            }
            HttpResponse<String> r = post(a.base() + "/api/mesas/" + codigo + "/entrar", "{\"nome\":\"X\",\"senhaMestre\":\"neon\"}");
            Afirmar.igual(429, r.statusCode(), "sexta bloqueada mesmo certa");
            Afirmar.igual("Muitas tentativas. Espere um minuto.", Json.texto(json(r), "erro", ""), "mensagem 429");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeMuitasEntradasDoMesmoIpPassam() throws Exception {
        Ambiente a = subir();
        try {
            String codigo = criarMesa(a);
            String token = "";
            for (int i = 0; i < 30; i++) {
                HttpResponse<String> r = post(a.base() + "/api/mesas/" + codigo + "/entrar", "{\"nome\":\"J" + i + "\"}");
                Afirmar.igual(200, r.statusCode(), "entrada " + i);
                token = Json.texto(json(r), "token", "");
            }
            for (int i = 0; i < 30; i++) {
                HttpResponse<String> r = post(a.base() + "/api/mesas/" + codigo + "/acao", "{\"token\":\"" + token
                        + "\",\"acao\":{\"tipo\":\"chat\",\"texto\":\"oi\"}}");
                Afirmar.igual(200, r.statusCode(), "ação " + i + ": " + r.body());
            }
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeLimiteDeCriacaoPorIp() throws Exception {
        Ambiente a = subir();
        try {
            for (int i = 0; i < 10; i++) {
                criarMesa(a);
            }
            HttpResponse<String> r = post(a.base() + "/api/mesas", "{\"nome\":\"N\",\"senhaMestre\":\"s\"}");
            Afirmar.igual(429, r.statusCode(), "11ª bloqueada");
            Afirmar.igual("Muitas mesas criadas daqui. Espere uma hora.", Json.texto(json(r), "erro", ""), "mensagem");
        } finally {
            a.parar();
        }
    }

    @Teste
    static void testeMesaRapidaGeraSenha() throws Exception {
        Ambiente a = subir();
        try {
            HttpResponse<String> c = post(a.base() + "/api/mesas", "{\"nomeJogador\":\"Rô\"}");
            Afirmar.igual(200, c.statusCode(), "criar: " + c.body());
            String senha = Json.texto(json(c), "senhaGerada", "");
            Afirmar.igual(4, senha.split("-").length, "senha de 4 palavras: " + senha);
            Afirmar.verdade(Json.logico(json(c), "mestre", false), "quem cria é mestre");
            String codigo = Json.texto(json(c), "codigo", "");
            Afirmar.igual("Mesa de Rô", a.gerenciador().obter(codigo).get().nome, "nome padrão");
            HttpResponse<String> e = post(a.base() + "/api/mesas/" + codigo + "/entrar",
                    "{\"nome\":\"Rô\",\"senhaMestre\":\"" + senha + "\"}");
            Afirmar.verdade(Json.logico(json(e), "mestre", false), "a senha gerada faz mestre");
            HttpResponse<String> d = post(a.base() + "/api/mesas", "{\"nome\":\"N\",\"senhaMestre\":\"minha\",\"nomeJogador\":\"M\"}");
            Afirmar.verdade(!json(d).containsKey("senhaGerada"), "com senha própria não gera");
        } finally {
            a.parar();
        }
    }
}
