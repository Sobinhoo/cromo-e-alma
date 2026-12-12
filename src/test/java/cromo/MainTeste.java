package cromo;

import cromo.servidor.ArmazemArquivos;
import cromo.servidor.ArmazemSupabase;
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
}
