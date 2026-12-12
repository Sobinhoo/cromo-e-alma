package cromo.regras;

import cromo.Afirmar;
import cromo.DadosFixos;
import cromo.Teste;
import cromo.mesa.CenaBD;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NetrunningTeste {
    static final Catalogo C = Catalogo.carregar();

    static Ficha netrunner() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.INTELECTO, 3);
        f.pericias.put(Pericia.NETRUNNING, 2);
        f.implantes.add("cyberdeck-basico");
        return f;
    }

    @Teste
    static void testeHackGastaRamERastro() {
        Ficha f = netrunner();
        f.ramAtual = 5;
        Catalogo.Quickhack q = C.quickhacks.get("curto-circuito");
        Netrunning.ResultadoHack r = Netrunning.executar(new DadosFixos(6, 6, 6, 6, 6), f, C, q, 2);
        Afirmar.igual(5, r.rolagem().normais().size() + r.rolagem().cromo().size(), "pool Intelecto + Netrunning");
        Afirmar.igual(1, r.rolagem().cromo().size(), "um dado de cromo do deck");
        Afirmar.verdade(r.rolagem().sucesso(), "sucesso");
        Afirmar.igual(q.ram(), r.ramGasta(), "ram gasta");
        Afirmar.igual(5 - q.ram(), f.ramAtual, "ram na ficha");
        Afirmar.igual(q.rastro(), r.rastroAvanco(), "rastro");
    }

    @Teste
    static void testeRamInsuficiente() {
        Ficha f = netrunner();
        f.ramAtual = 0;
        Catalogo.Quickhack q = C.quickhacks.get("curto-circuito");
        try {
            Netrunning.executar(new DadosFixos(6, 6, 6, 6, 6), f, C, q, 1);
            throw new AssertionError("devia lançar");
        } catch (IllegalStateException e) {
            Afirmar.igual("RAM insuficiente", e.getMessage(), "mensagem");
        }
    }

    @Teste
    static void testeBrechaReduzCusto() {
        Ficha f = netrunner();
        f.ramAtual = 5;
        Netrunning.ResultadoHack b = Netrunning.brecha(new DadosFixos(5, 5, 1, 2, 3), f, C, 1);
        Afirmar.igual(0, b.ramGasta(), "brecha não gasta RAM");
        Afirmar.igual(1, b.rastroAvanco(), "brecha avança rastro 1");
        Afirmar.igual(2, f.reducaoBrecha, "redução 2");
        Netrunning.ResultadoHack r = Netrunning.executar(new DadosFixos(6, 6, 6, 6, 6), f, C,
                C.quickhacks.get("curto-circuito"), 1);
        Afirmar.igual(1, r.ramGasta(), "hack de ram 3 custa 1");
        Afirmar.igual(4, f.ramAtual, "ram restante");
    }

    @Teste
    static void testeRecuperarLimitado() {
        Ficha f = netrunner();
        f.ramAtual = 4;
        Netrunning.recuperar(f, C);
        Afirmar.igual(5, f.ramAtual, "limitado ao máximo");
    }

    @Teste
    static void testeRevelarPistas() {
        CenaBD cena = new CenaBD();
        cena.titulo = "Assalto ao cofre";
        List<CenaBD.Pista> visuais = new ArrayList<>();
        visuais.add(new CenaBD.Pista("Tatuagem no pulso", 1));
        visuais.add(new CenaBD.Pista("Logotipo refletido", 2));
        visuais.add(new CenaBD.Pista("Placa do carro", 1));
        cena.camadas.put("Visual", visuais);
        Afirmar.igual(List.of("Tatuagem no pulso", "Logotipo refletido"), Braindance.revelar(cena, "Visual", 3), "duas");
        Afirmar.igual(2, cena.reveladas.get("Visual"), "reveladas");
        Afirmar.igual(List.of("Placa do carro"), Braindance.revelar(cena, "Visual", 1), "terceira");
        Afirmar.igual(List.of(), Braindance.revelar(cena, "Visual", 5), "acabou");
        Afirmar.igual(List.of(), Braindance.revelar(cena, "Térmica", 5), "camada vazia");

        CenaBD copia = CenaBD.deMapa(cromo.json.Json.comoMapa(cromo.json.Json.ler(cromo.json.Json.escrever(cena.paraMapa()))));
        Afirmar.igual(cena.paraMapa(), copia.paraMapa(), "ida e volta");
        Map<String, Object> m = copia.paraMapa();
        Afirmar.igual("Assalto ao cofre", m.get("titulo"), "título");
    }
}
