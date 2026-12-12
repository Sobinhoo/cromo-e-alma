package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;

public final class GeradorLivroTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeTabelaContemTodasAsArmas() {
        String md = GeradorLivro.equipamento(C, "# Equipamento\n");
        Afirmar.verdade(md.startsWith("# Equipamento"), "cabeçalho fixo primeiro");
        for (Catalogo.Arma a : C.armas.values()) {
            Afirmar.verdade(md.contains(a.nome()), "arma " + a.nome());
        }
        for (Catalogo.Implante i : C.implantes.values()) {
            Afirmar.verdade(md.contains(i.nome()), "implante " + i.nome());
        }
        for (Catalogo.Quickhack q : C.quickhacks.values()) {
            Afirmar.verdade(md.contains(q.nome()), "quickhack " + q.nome());
        }
        for (Catalogo.Talento t : C.talentos.values()) {
            Afirmar.verdade(md.contains(t.nome()), "talento " + t.nome());
        }
        for (Catalogo.Armadura a : C.armaduras.values()) {
            Afirmar.verdade(md.contains(a.nome()), "armadura " + a.nome());
        }
    }

    @Teste
    static void testeAmeacasPorFaccaoSemQuebrarTabela() {
        String md = GeradorLivro.ameacas(C, "# Ameaças\n");
        for (Catalogo.Ameaca a : C.ameacas.values()) {
            Afirmar.verdade(md.contains(a.nome()), "ameaça " + a.nome());
            Afirmar.verdade(md.contains("## " + a.faccao()), "seção da facção " + a.faccao());
        }
        for (String linha : md.split("\n")) {
            if (linha.startsWith("|")) {
                Afirmar.verdade(linha.endsWith("|"), "linha de tabela fechada: " + linha);
            }
        }
    }

    @Teste
    static void testeTextoComBarraNaoQuebraCelula() {
        Afirmar.igual("a / b", GeradorLivro.celula("a | b"), "barra vira separador inofensivo");
        Afirmar.igual("x y", GeradorLivro.celula("x\ny"), "quebra de linha vira espaço");
    }
}
