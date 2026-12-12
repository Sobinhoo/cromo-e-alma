package cromo.servidor;

import cromo.Afirmar;
import cromo.Teste;
import cromo.json.Json;
import cromo.mesa.Jogador;
import cromo.mesa.Mesa;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public final class PersistenciaTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testePersistenciaIdaEVolta() throws Exception {
        Path pasta = Files.createTempDirectory("cromo-teste");
        ArmazemArquivos p = new ArmazemArquivos(pasta);
        GerenciadorMesas g = new GerenciadorMesas(p, C, new DadosAleatorios());
        Mesa m = g.criar("Noite em Watson", "neon");
        Jogador a = g.entrar(m.codigo, "Kai Ñandú", null, null);
        g.aplicar(m.codigo, a.token(), Map.of("tipo", "ficha.criar"));
        g.aplicar(m.codigo, a.token(), Map.of("tipo", "chat", "texto", "Choom, çà va?"));
        g.salvarTudo();
        List<Mesa> lidas = new ArmazemArquivos(pasta).carregarTodas();
        Afirmar.igual(1, lidas.size(), "uma mesa");
        Afirmar.igual(Json.escrever(m.paraMapa()), Json.escrever(lidas.get(0).paraMapa()), "mesmo estado");
        Afirmar.verdade(!Files.exists(pasta.resolve(m.codigo + ".json.tmp")), "sem temporário");
        g.fechar();
    }

    @Teste
    static void testeArquivoCorrompidoIgnorado() throws Exception {
        Path pasta = Files.createTempDirectory("cromo-teste");
        ArmazemArquivos p = new ArmazemArquivos(pasta);
        p.salvar(new Mesa("AAAAAA", "Boa", "x"));
        Files.writeString(pasta.resolve("lixo.json"), "{ isto não é json", StandardCharsets.UTF_8);
        List<Mesa> lidas = p.carregarTodas();
        Afirmar.igual(1, lidas.size(), "só a boa");
        Afirmar.igual("AAAAAA", lidas.get(0).codigo, "código");
    }

    @Teste
    static void testeCodigoUnico() throws Exception {
        Path pasta = Files.createTempDirectory("cromo-teste");
        GerenciadorMesas g = new GerenciadorMesas(new ArmazemArquivos(pasta), C, new DadosAleatorios());
        Set<String> codigos = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String c = g.criar("M" + i, "s").codigo;
            Afirmar.verdade(c.matches("[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{6}"), "formato: " + c);
            codigos.add(c);
        }
        Afirmar.igual(200, codigos.size(), "distintos");
        Afirmar.verdade(g.obter(codigos.iterator().next().toLowerCase()).isPresent(), "sem diferenciar maiúsculas");
        Afirmar.verdade(g.obter("ZZZZZZZZ").isEmpty(), "inexistente");
        g.fechar();
    }

    @Teste
    static void testeGerenciadorNotificaETokenInvalido() throws Exception {
        Path pasta = Files.createTempDirectory("cromo-teste");
        GerenciadorMesas g = new GerenciadorMesas(new ArmazemArquivos(pasta), C, new DadosAleatorios());
        AtomicInteger avisos = new AtomicInteger();
        g.aoMudar((mesa, versao) -> avisos.incrementAndGet());
        Mesa m = g.criar("Teste", "neon");
        Jogador a = g.entrar(m.codigo, "Kai", null, null);
        g.aplicar(m.codigo, a.token(), Map.of("tipo", "chat", "texto", "oi"));
        Afirmar.verdade(avisos.get() >= 2, "avisou entrada e ação: " + avisos.get());
        Afirmar.lanca(cromo.mesa.AcaoNegada.class, () -> g.aplicar(m.codigo, "token-falso", Map.of("tipo", "chat")),
                "token inválido");
        Afirmar.lanca(cromo.mesa.AcaoNegada.class, () -> g.aplicar("NAOHA1", a.token(), Map.of("tipo", "chat")),
                "mesa inexistente");
        g.fechar();
    }
}
