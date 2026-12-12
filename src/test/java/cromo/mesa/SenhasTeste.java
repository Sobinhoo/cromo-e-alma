package cromo.mesa;

import cromo.Afirmar;
import cromo.Teste;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

public final class SenhasTeste {
    @Teste
    static void testeGeraEConfere() {
        String h = Senhas.gerarHash("neon");
        Afirmar.verdade(h.startsWith("pbkdf2$120000$"), "formato: " + h);
        Afirmar.verdade(Senhas.conferir(h, "", "neon"), "certa");
        Afirmar.verdade(!Senhas.conferir(h, "", "neom"), "errada");
        Afirmar.verdade(!h.equals(Senhas.gerarHash("neon")), "sal muda a cada hash");
    }

    @Teste
    static void testeAceitaLegadoETroca() throws Exception {
        String legado = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(("aa" + "neon").getBytes(StandardCharsets.UTF_8)));
        Mesa base = new Mesa("ABC234", "Velha", "x");
        Map<String, Object> dados = base.paraMapa();
        dados.put("sal", "aa");
        dados.put("senhaHash", legado);
        Mesa m = Mesa.deMapa(dados);
        Afirmar.verdade(Senhas.ehLegado(m.senhaHash), "começa legado");
        Afirmar.verdade(!m.verificarSenha("neom"), "errada no legado");
        Afirmar.verdade(m.verificarSenha("neon"), "certa no legado");
        Afirmar.verdade(m.senhaHash.startsWith("pbkdf2$"), "trocou para PBKDF2");
        Afirmar.igual("", m.sal, "sal legado apagado");
        Afirmar.verdade(m.verificarSenha("neon"), "continua valendo");
    }
}
