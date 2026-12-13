package cromo;

import cromo.servidor.ArmazemArquivos;
import cromo.servidor.ArmazemSupabase;
import java.util.List;
import java.util.Map;

public final class MainTeste {
    @Teste
    static void testeEscolheArmazemPeloAmbiente() {
        Afirmar.verdade(Main.escolherArmazem(Map.of(), "dados") instanceof ArmazemArquivos, "sem variáveis: arquivos");
        Afirmar.verdade(Main.escolherArmazem(Map.of("SUPABASE_URL", "https://x.supabase.co", "SUPABASE_SERVICE_KEY", "k"),
                "dados") instanceof ArmazemSupabase, "com variáveis: Supabase");
        Afirmar.verdade(Main.escolherArmazem(Map.of("SUPABASE_URL", "https://x.supabase.co", "SUPABASE_SERVICE_KEY", " "),
                "dados") instanceof ArmazemArquivos, "chave vazia: arquivos");
    }

    @Teste
    static void testeEscolhePorta() {
        Afirmar.igual(10000, Main.escolherPorta(Map.of("PORT", "10000"), 7077), "PORT");
        Afirmar.igual(7077, Main.escolherPorta(Map.of("PORT", "abc"), 7077), "PORT inválida");
        Afirmar.igual(7077, Main.escolherPorta(Map.of(), 7077), "sem PORT");
    }

    @Teste
    static void testeEnderecoParaAmigosPrefereORadmin() {
        Afirmar.igual("26.12.34.56", Main.enderecoParaAmigos(List.of("192.168.0.10", "26.12.34.56", "100.70.1.2")), "Radmin primeiro");
        Afirmar.igual("100.70.1.2", Main.enderecoParaAmigos(List.of("192.168.0.10", "100.70.1.2")), "depois Tailscale");
        Afirmar.igual("192.168.0.10", Main.enderecoParaAmigos(List.of("169.254.3.4", "192.168.0.10")), "depois a rede de casa");
        Afirmar.igual("", Main.enderecoParaAmigos(List.of("169.254.3.4")), "sem endereço útil");
        Afirmar.igual("Radmin VPN (mande este aos amigos)", Main.rotuloDoIp("26.1.2.3"), "rótulo Radmin");
        Afirmar.igual("Na mesma casa (Wi-Fi/cabo)", Main.rotuloDoIp("192.168.0.10"), "rótulo casa");
    }
}
