package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;

public final class DerivadosTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeValoresBasicos() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 3);
        f.atributos.put(Atributo.TECNICA, 2);
        f.atributos.put(Atributo.FRIEZA, 2);
        f.atributos.put(Atributo.INTELECTO, 3);
        f.implantes.add("cyberdeck-basico");
        Derivados d = Derivados.calcular(f, C);
        Afirmar.igual(2, d.caixasPorNivel(), "caixas por nível");
        Afirmar.igual(10, d.totalCaixas(), "total de caixas");
        Afirmar.igual(25, d.capacidadeMax(), "capacidade");
        Afirmar.igual(8, d.capacidadeUsada(), "capacidade usada");
        Afirmar.igual(2, d.adrenalinaMax(), "adrenalina");
        Afirmar.igual(5, d.ramMax(), "RAM");
        Afirmar.igual(1, d.iniciativa(), "iniciativa = Reflexos");
    }

    @Teste
    static void testeQuickhacksCarregadosLimitadosAoDeck() {
        Ficha f = new Ficha();
        Afirmar.igual(java.util.List.of(), Derivados.calcular(f, C).quickhacksCarregados(), "sem deck, nada carregado");
        f.implantes.add("cyberdeck-basico");
        Afirmar.igual(java.util.List.of("ping", "distracao", "laco-camera"), Derivados.calcular(f, C).quickhacksCarregados(),
                "sem escolha: os 3 mais baratos");
        f.quickhacks.addAll(java.util.List.of("detonacao", "inventado", "ping", "ping", "cegar", "superaquecer"));
        Afirmar.igual(java.util.List.of("detonacao", "ping", "cegar"), Derivados.calcular(f, C).quickhacksCarregados(),
                "só os conhecidos, sem repetir, até os 3 espaços");
    }

    @Teste
    static void testeNivelEPenalidade() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 2);
        f.atributos.put(Atributo.REFLEXOS, 3);
        f.pericias.put(Pericia.LAMINAS, 2);
        f.ferimentos = 3;
        Derivados d = Derivados.calcular(f, C);
        Afirmar.igual(NivelFerimento.FERIDO, d.nivel(), "nível");
        Afirmar.igual(1, d.penalidade(), "penalidade");
        Afirmar.igual(4, d.pools().get(Pericia.LAMINAS), "pool de lâminas com penalidade");
        f.ferimentos = 0;
        Afirmar.igual(NivelFerimento.ILESO, Derivados.calcular(f, C).nivel(), "ileso");
        f.ferimentos = 9;
        Afirmar.igual(NivelFerimento.MORRENDO, Derivados.calcular(f, C).nivel(), "morrendo");
    }

    @Teste
    static void testeRuidoBaseComCicatriz() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 4);
        f.atributos.put(Atributo.TECNICA, 4);
        f.implantes.add("mantis");
        f.implantes.add("biomonitor");
        f.cicatrizes.add("Ouve estática no silêncio");
        Derivados d = Derivados.calcular(f, C);
        Afirmar.igual(12, d.capacidadeUsada(), "capacidade usada");
        Afirmar.igual(2, d.ruidoBase(), "ruído base");
        Afirmar.igual(2, d.ruidoEfetivo(), "ruído efetivo");
        f.ancoras.add(new Ancora("Irmã", 0));
        Afirmar.igual(3, Derivados.calcular(f, C).ruidoBase(), "âncora perdida soma 1");
    }

    @Teste
    static void testePenalidadeSocialPorRuido() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.FRIEZA, 3);
        f.atributos.put(Atributo.REFLEXOS, 3);
        int labiaAntes = Derivados.calcular(f, C).pools().get(Pericia.LABIA);
        int armasAntes = Derivados.calcular(f, C).pools().get(Pericia.ARMAS_DE_FOGO);
        f.ruido = 5;
        Derivados d = Derivados.calcular(f, C);
        Afirmar.igual(FaixaRuido.ESTATICA, d.faixa(), "faixa");
        Afirmar.igual(labiaAntes - 1, d.pools().get(Pericia.LABIA), "lábia cai 1");
        Afirmar.igual(armasAntes, d.pools().get(Pericia.ARMAS_DE_FOGO), "armas não muda");
        f.ruido = 8;
        Afirmar.igual(labiaAntes - 2, Derivados.calcular(f, C).pools().get(Pericia.LABIA), "distorção cai 2");
    }

    @Teste
    static void testeBonusOrigemEImplante() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.REFLEXOS, 2);
        f.origem = "nomade";
        f.implantes.add("kiroshi");
        f.implantes.add("mantis");
        Derivados d = Derivados.calcular(f, C);
        Afirmar.igual(3, d.pools().get(Pericia.PILOTAGEM), "pilotagem com origem");
        Afirmar.igual(2, d.pools().get(Pericia.PERCEPCAO), "percepção com kiroshi");
        Afirmar.igual(2, d.cromo().get(Pericia.LAMINAS), "cromo das mantis");
        Afirmar.verdade(d.poolsArmas().containsKey("laminas-mantis"), "arma do implante disponível");
        Afirmar.verdade(d.poolsArmas().containsKey("punhos"), "punhos sempre disponíveis");
    }

    @Teste
    static void testeBlindagemQuebrada() {
        Ficha f = new Ficha();
        f.armadura = "colete-tatico";
        f.implantes.add("subdermica");
        Derivados d = Derivados.calcular(f, C);
        Afirmar.igual(3, d.blindagemAtual(), "blindagem inteira");
        Afirmar.igual(6, d.integridadeMax(), "integridade");
        f.integridadeMarcada = 6;
        Afirmar.igual(1, Derivados.calcular(f, C).blindagemAtual(), "armadura quebrada, só subdérmica");
    }
}
