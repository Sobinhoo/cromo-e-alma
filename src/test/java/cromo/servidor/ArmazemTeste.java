package cromo.servidor;

import cromo.Afirmar;
import cromo.Teste;
import cromo.mesa.Mesa;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import java.util.ArrayList;
import java.util.List;

public final class ArmazemTeste {
    static final Catalogo C = Catalogo.carregar();

    /** Armazém em memória que falha nas primeiras {@code falhas} leituras. */
    static final class ArmazemFalso implements Armazem {
        int falhas;
        int leituras;
        final List<Mesa> guardadas = new ArrayList<>();
        final List<String> salvas = new ArrayList<>();

        ArmazemFalso(int falhas) {
            this.falhas = falhas;
        }

        @Override
        public void salvar(Mesa m) {
            salvas.add(m.codigo);
        }

        @Override
        public List<Mesa> carregarTodas() {
            leituras++;
            if (leituras <= falhas) {
                throw new IllegalStateException("fora do ar");
            }
            return new ArrayList<>(guardadas);
        }

        @Override
        public String descricao() {
            return "falso";
        }
    }

    @Teste
    static void testeSemCarregarNaoCriaNemSobrescreve() {
        ArmazemFalso a = new ArmazemFalso(2);
        a.guardadas.add(new Mesa("ABC234", "Guardada", "s"));
        GerenciadorMesas g = new GerenciadorMesas(a, C, new DadosAleatorios());
        try {
            Afirmar.verdade(!g.carregado(), "ainda não carregou");
            IndisponivelException e = Afirmar.lanca(IndisponivelException.class, () -> g.criar("N", "s"), "criar espera");
            Afirmar.igual("O arquivo de mesas está fora do ar. Se durar, reative o projeto no painel do Supabase.",
                    e.getMessage(), "mensagem");
            Afirmar.lanca(IndisponivelException.class, () -> g.entrar("ABC234", "Kai", null, null), "entrar espera");
            Afirmar.igual(0, a.salvas.size(), "nada salvo");
            g.tentarCarregarAgora();
            Afirmar.verdade(!g.carregado(), "2ª tentativa ainda falha");
            g.tentarCarregarAgora();
            Afirmar.verdade(g.carregado(), "3ª carrega");
            Afirmar.verdade(g.obter("ABC234").isPresent(), "mesa guardada voltou");
        } finally {
            g.fechar();
        }
    }
}
