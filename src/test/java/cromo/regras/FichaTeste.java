package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;
import cromo.json.Json;
import java.util.Map;

public final class FichaTeste {
    @Teste
    static void testeFichaPadrao() {
        Ficha f = new Ficha();
        for (Atributo a : Atributo.values()) {
            Afirmar.igual(1, f.atributos.get(a), "atributo " + a);
        }
        for (Pericia p : Pericia.values()) {
            Afirmar.igual(0, f.pericias.get(p), "perícia " + p);
        }
        Afirmar.igual(0, f.ruido, "ruído");
    }

    @Teste
    static void testeReputacaoLimitadaEIdaEVolta() {
        Ficha f = new Ficha();
        f.atualizarDe(Map.of("reputacao", Map.of("Valentinos", 5, "Arasaka", -9, "Maelstrom", 0)));
        f.limitar();
        Afirmar.igual(3, f.reputacao.get("Valentinos"), "teto +3");
        Afirmar.igual(-3, f.reputacao.get("Arasaka"), "piso -3");
        Afirmar.verdade(!f.reputacao.containsKey("Maelstrom"), "neutro (0) não fica guardado");
        Ficha g = new Ficha();
        g.atualizarDe(Json.comoMapa(Json.ler(Json.escrever(f.paraMapa()))));
        Afirmar.igual(f.reputacao, g.reputacao, "ida e volta");
    }

    @Teste
    static void testeIdaEVoltaMapa() {
        Ficha f = new Ficha();
        f.id = "f1";
        f.nome = "Kai Ação";
        f.atributos.put(Atributo.CORPO, 3);
        f.pericias.put(Pericia.LAMINAS, 2);
        f.ancoras.add(new Ancora("Mãe", 2));
        f.implantes.add("mantis");
        f.cicatrizes.add("Ouve estática");
        @SuppressWarnings("unchecked")
        Map<String, Object> mapa = (Map<String, Object>) Json.ler(Json.escrever(f));
        Ficha volta = Ficha.deMapa(mapa);
        Afirmar.igual("Kai Ação", volta.nome, "nome");
        Afirmar.igual(3, volta.atributos.get(Atributo.CORPO), "corpo");
        Afirmar.igual(2, volta.pericias.get(Pericia.LAMINAS), "lâminas");
        Afirmar.igual("Mãe", volta.ancoras.get(0).nome, "âncora");
        Afirmar.igual(2, volta.ancoras.get(0).laco, "laço");
        Afirmar.igual("mantis", volta.implantes.get(0), "implante");
        Afirmar.igual("Ouve estática", volta.cicatrizes.get(0), "cicatriz");
    }

    @Teste
    static void testeLimitar() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, -4);
        f.pericias.put(Pericia.LABIA, 9);
        f.ruido = 15;
        f.eddies = -50;
        f.limitar();
        Afirmar.igual(1, f.atributos.get(Atributo.CORPO), "corpo mínimo 1");
        Afirmar.igual(5, f.pericias.get(Pericia.LABIA), "lábia máximo 5");
        Afirmar.igual(10, f.ruido, "ruído máximo 10");
        Afirmar.igual(0, f.eddies, "eddies não negativos");
    }

    @Teste
    static void testePericiaTemAtributo() {
        Afirmar.igual(Atributo.INTELECTO, Pericia.NETRUNNING.atributo(), "netrunning");
        Afirmar.igual(20, Pericia.values().length, "20 perícias");
        Afirmar.igual("Técnica", Atributo.TECNICA.nome(), "nome com acento");
    }

    @Teste
    static void testeDeMapaIgnoraLixo() {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("nome", "X");
        m.put("campoInexistente", 1);
        m.put("atributos", Map.of("CORPO", 4, "INVALIDO", 9));
        Ficha f = Ficha.deMapa(m);
        Afirmar.igual(4, f.atributos.get(Atributo.CORPO), "corpo lido");
    }
}
