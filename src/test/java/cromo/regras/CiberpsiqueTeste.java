package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;

public final class CiberpsiqueTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeSurto() {
        Ficha f = new Ficha();
        f.ruido = 8;
        Afirmar.verdade(Ciberpsique.adicionar(f, C, 2), "surto");
        Afirmar.igual(10, f.ruido, "ruído 10");
        int baseAntes = Derivados.calcular(f, C).ruidoBase();
        Ciberpsique.resolverSurto(f, "Ouve vozes no rádio");
        Afirmar.igual(6, f.ruido, "volta a 6");
        Afirmar.igual(baseAntes + 1, Derivados.calcular(f, C).ruidoBase(), "base +1");
        Afirmar.verdade(!Ciberpsique.adicionar(f, C, 1), "sem surto em 7");
        Afirmar.verdade(Ciberpsique.adicionar(f, C, 50), "limitado e surta");
        Afirmar.igual(10, f.ruido, "nunca passa de 10");
    }

    @Teste
    static void testeVisitarNaoDesceDoBase() {
        Ficha f = new Ficha();
        f.cicatrizes.add("a");
        f.cicatrizes.add("b");
        f.ruido = 5;
        f.ancoras.add(new Ancora("Mãe", 2));
        Ciberpsique.visitar(f, C, 0);
        Afirmar.igual(2, f.ruido, "não desce do base");
    }

    @Teste
    static void testeLembrarConsomeLaco() {
        Ficha f = new Ficha();
        f.ruido = 7;
        f.ancoras.add(new Ancora("Irmão", 1));
        Ciberpsique.lembrar(f, C, 0);
        Afirmar.igual(4, f.ruido, "ruído 4");
        Afirmar.igual(0, f.ancoras.get(0).laco, "laço 0");
        Afirmar.verdade(f.ancoras.get(0).perdida(), "âncora perdida");
        Afirmar.igual(1, Derivados.calcular(f, C).ruidoBase(), "base +1");
        Afirmar.lanca(IllegalStateException.class, () -> Ciberpsique.lembrar(f, C, 0), "lembrar âncora perdida");
        Afirmar.lanca(IllegalStateException.class, () -> Ciberpsique.visitar(f, C, 5), "índice inválido");
    }

    @Teste
    static void testeAdrenalina() {
        Ficha f = new Ficha();
        Ciberpsique.gastarAdrenalina(f, C);
        Afirmar.igual(1, f.adrenalinaGasta, "gastou 1");
        try {
            Ciberpsique.gastarAdrenalina(f, C);
            throw new AssertionError("devia lançar");
        } catch (IllegalStateException e) {
            Afirmar.igual("Sem adrenalina", e.getMessage(), "mensagem");
        }
        Ciberpsique.novaSessao(f);
        Afirmar.igual(0, f.adrenalinaGasta, "nova sessão zera");
    }

    @Teste
    static void testeProgressao() {
        Afirmar.igual(6, Progressao.custo("pericia", 3), "perícia");
        Afirmar.igual(20, Progressao.custo("atributo", 4), "atributo");
        Afirmar.igual(4, Progressao.custo("talento", 0), "talento");

        Ficha f = new Ficha();
        f.xp = 10;
        f.pericias.put(Pericia.BRIGA, 2);
        Progressao.comprar(f, C, "pericia", "BRIGA");
        Afirmar.igual(3, f.pericia(Pericia.BRIGA), "briga 3");
        Afirmar.igual(4, f.xp, "xp gasto");

        Ficha g = new Ficha();
        g.xp = 50;
        g.atributos.put(Atributo.REFLEXOS, 4);
        g.cred = 2;
        try {
            Progressao.comprar(g, C, "talento", "olho-de-falcao");
            throw new AssertionError("devia lançar");
        } catch (IllegalStateException e) {
            Afirmar.verdade(e.getMessage().contains("Street Cred"), "mensagem: " + e.getMessage());
        }
        g.cred = 6;
        Progressao.comprar(g, C, "talento", "olho-de-falcao");
        Afirmar.verdade(g.talentos.contains("olho-de-falcao"), "comprou");
        Afirmar.igual(46, g.xp, "xp do talento");
        Afirmar.lanca(IllegalStateException.class, () -> Progressao.comprar(g, C, "talento", "olho-de-falcao"), "repetido");

        Ficha h = new Ficha();
        h.xp = 1;
        Afirmar.lanca(IllegalStateException.class, () -> Progressao.comprar(h, C, "atributo", "CORPO"), "xp insuficiente");
        h.xp = 999;
        h.pericias.put(Pericia.BRIGA, 5);
        Afirmar.lanca(IllegalStateException.class, () -> Progressao.comprar(h, C, "pericia", "BRIGA"), "máximo");
    }
}
