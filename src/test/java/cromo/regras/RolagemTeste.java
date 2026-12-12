package cromo.regras;

import cromo.Afirmar;
import cromo.DadosFixos;
import cromo.Teste;
import java.util.List;

public final class RolagemTeste {
    @Teste
    static void testeAcertosNormaisECromo() {
        ResultadoRolagem r = Rolagem.rolar(new DadosFixos(6, 5, 1, 2, 6, 1), new PedidoRolagem("x", 6, 2, 2));
        Afirmar.igual(List.of(6, 5, 1, 2), r.normais(), "normais");
        Afirmar.igual(List.of(6, 1), r.cromo(), "cromo");
        Afirmar.igual(4, r.acertos(), "acertos");
        Afirmar.igual(1, r.ruidoGerado(), "ruído");
        Afirmar.igual(2, r.margem(), "margem");
        Afirmar.verdade(r.sucesso(), "sucesso");
    }

    @Teste
    static void testePoolLimitadoA30() {
        int[] uns = new int[30];
        java.util.Arrays.fill(uns, 1);
        ResultadoRolagem r = Rolagem.rolar(new DadosFixos(uns), new PedidoRolagem("x", 1000, 0, 1));
        Afirmar.igual(30, r.normais().size(), "limite de 30 dados");
    }

    @Teste
    static void testeRolagemDesesperada() {
        ResultadoRolagem r = Rolagem.rolar(new DadosFixos(5), new PedidoRolagem("x", 0, 0, 1));
        Afirmar.verdade(r.desesperada(), "desesperada");
        Afirmar.igual(0, r.acertos(), "5 não acerta na desesperada");
        ResultadoRolagem r6 = Rolagem.rolar(new DadosFixos(6), new PedidoRolagem("x", -3, 2, 1));
        Afirmar.igual(1, r6.acertos(), "6 acerta na desesperada");
        Afirmar.igual(0, r6.cromo().size(), "desesperada não usa cromo");
    }

    @Teste
    static void testeComplicacaoComZeroAcertos() {
        ResultadoRolagem r = Rolagem.rolar(new DadosFixos(1, 2), new PedidoRolagem("x", 2, 0, 1));
        Afirmar.verdade(r.complicacao(), "complicação");
        Afirmar.verdade(!r.sucesso(), "falha");
    }

    @Teste
    static void testeInterpretarComando() {
        Afirmar.igual(new PedidoRolagem("7d6 dif 2 cromo 2", 7, 2, 2), Rolagem.interpretarComando("7d6 dif 2 cromo 2"), "completo");
        Afirmar.igual(new PedidoRolagem("3d6", 3, 0, 0), Rolagem.interpretarComando("3d6"), "simples");
        Afirmar.lanca(IllegalArgumentException.class, () -> Rolagem.interpretarComando("abc"), "inválido");
    }
}
