package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;

public final class RetratosTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeIndiceCompleto() {
        long faccoes = C.ameacas.values().stream().map(Catalogo.Ameaca::faccao).distinct()
                .peek(f -> Afirmar.verdade(Retratos.daFaccao(f) != null, "retrato da facção " + f))
                .count();
        Afirmar.igual(17L, faccoes, "facções no catálogo");
        for (String arq : C.arquetipos.keySet()) {
            Afirmar.verdade(Retratos.doArquetipo(arq) != null, "retrato do arquétipo " + arq);
        }
        Afirmar.igual(27, Retratos.ids().size(), "ids no índice");
        for (String id : Retratos.ids()) {
            Afirmar.verdade(Retratos.class.getResource("/web/img/retratos/" + id + ".png") != null, "png de " + id);
        }
        Afirmar.igual("faccao-6th-street", Retratos.daFaccao("6th Street"), "normaliza espaço");
        Afirmar.igual(null, Retratos.daFaccao("Gangue Inventada"), "facção sem retrato");
        Afirmar.verdade(!Retratos.existe("../../x") && !Retratos.existe("") && !Retratos.existe(null), "ids ruins");
    }
}
