package cromo.regras;

import cromo.Afirmar;
import cromo.DadosFixos;
import cromo.Teste;
import java.util.OptionalInt;

public final class CombateTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeDificuldade() {
        Afirmar.igual(4, Combate.dificuldadeDistancia("longa", "meia"), "longa + meia");
        Afirmar.igual(1, Combate.dificuldadeDistancia("curta", "nenhuma"), "curta sem cobertura");
        Afirmar.igual(6, Combate.dificuldadeDistancia("extrema", "total"), "extrema + total");
        Afirmar.igual("curta", Combate.faixaPorDistancia(6), "6 casas");
        Afirmar.igual("media", Combate.faixaPorDistancia(7), "7 casas");
        Afirmar.igual("longa", Combate.faixaPorDistancia(30), "30 casas");
        Afirmar.igual("extrema", Combate.faixaPorDistancia(31), "31 casas");
    }

    @Teste
    static void testeDanoComBlindagemEIntegridade() {
        Ficha f = new Ficha();
        f.armadura = "colete-tatico";
        f.implantes.add("subdermica");
        Combate.ResultadoDano r = Combate.aplicarDano(f, C, 5, 0);
        Afirmar.igual(2, r.danoFinal(), "dano final");
        Afirmar.igual(3, r.absorvido(), "absorvido");
        Afirmar.verdade(r.integridadeMarcada(), "marcou integridade");
        Afirmar.igual(1, f.integridadeMarcada, "integridade na ficha");
        Afirmar.igual(2, f.ferimentos, "ferimentos");
        Afirmar.igual(2, f.ultimoDano, "último dano");
    }

    @Teste
    static void testeIgnoraBlindagem() {
        Ficha f = new Ficha();
        f.armadura = "colete-tatico";
        Combate.ResultadoDano r = Combate.aplicarDano(f, C, 4, 2);
        Afirmar.igual(4, r.danoFinal(), "blindagem ignorada");
        Afirmar.verdade(!r.integridadeMarcada(), "sem absorção, sem integridade");
    }

    @Teste
    static void testeEntraMorrendo() {
        Ficha f = new Ficha();
        f.ferimentos = 4;
        Combate.ResultadoDano r = Combate.aplicarDano(f, C, 1, 0);
        Afirmar.verdade(r.entrouMorrendo(), "entrou em morrendo");
        Afirmar.igual(NivelFerimento.MORRENDO, r.nivelDepois(), "nível depois");
        Afirmar.igual(1, f.turnosMorrendo, "turnos morrendo");
        Afirmar.verdade(!f.morto, "ainda vivo");
    }

    @Teste
    static void testeDanoAlemDaTrilhaMata() {
        Ficha f = new Ficha();
        f.ferimentos = 5;
        Combate.ResultadoDano r = Combate.aplicarDano(f, C, 1, 0);
        Afirmar.verdade(r.morreu(), "morreu");
        Afirmar.verdade(f.morto, "ficha morta");
        Ficha g = new Ficha();
        Combate.aplicarDano(g, C, 100, 0);
        Afirmar.verdade(g.morto, "dano absurdo mata");
        Afirmar.igual(5, g.ferimentos, "ferimentos limitados à trilha");
    }

    @Teste
    static void testeDanoBruto() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 4);
        Afirmar.igual(8, Combate.danoBruto(C.armas.get("katana"), f, 2), "katana soma Corpo/2 e margem");
        Afirmar.igual(4, Combate.danoBruto(C.armas.get("pistola"), f, 1), "pistola só margem");
    }

    @Teste
    static void testeMorrendoFalhaMata() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 2);
        f.turnosMorrendo = 2;
        ResultadoRolagem r = Combate.testeMorrendo(new DadosFixos(1, 2), f);
        Afirmar.verdade(!r.sucesso(), "falhou");
        Afirmar.verdade(f.morto, "morto");
    }

    @Teste
    static void testeMorrendoSucessoAumentaTurnos() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 2);
        f.turnosMorrendo = 1;
        ResultadoRolagem r = Combate.testeMorrendo(new DadosFixos(6, 1), f);
        Afirmar.verdade(r.sucesso(), "sucesso");
        Afirmar.igual(2, f.turnosMorrendo, "turnos sobe");
        Combate.estabilizar(f);
        Afirmar.igual(0, f.turnosMorrendo, "estabilizado");
    }

    @Teste
    static void testeTraumaTeam() {
        Afirmar.igual(OptionalInt.of(4), TraumaTeam.chegada(new DadosFixos(4), "Ouro", "Watson"), "ouro");
        Afirmar.igual(OptionalInt.of(6), TraumaTeam.chegada(new DadosFixos(4), "Prata", "Watson"), "prata");
        Afirmar.igual(OptionalInt.of(3), TraumaTeam.chegada(new DadosFixos(5), "Platina", "Watson"), "platina");
        Afirmar.igual(OptionalInt.empty(), TraumaTeam.chegada(new DadosFixos(4), "Ouro", "dogtown"), "dogtown");
        Afirmar.igual(OptionalInt.empty(), TraumaTeam.chegada(new DadosFixos(4), "Ouro", "BADLANDS"), "badlands");
        Afirmar.igual(OptionalInt.empty(), TraumaTeam.chegada(new DadosFixos(4), "", "Watson"), "sem plano");
    }
}
