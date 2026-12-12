package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;
import java.util.List;
import java.util.Optional;

public final class CriacaoTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeArquetipoSoloValido() {
        Ficha f = new Ficha();
        Criacao.aplicarArquetipo(f, C.arquetipos.get("solo"));
        f.origem = "garoto-de-rua";
        f.ancoras.add(new Ancora("Mãe", 2));
        f.ancoras.add(new Ancora("O bar do Paco", 2));
        f.ancoras.add(new Ancora("Primeira guitarra", 2));
        List<String> erros = Criacao.validar(f, C);
        Afirmar.igual(List.of(), erros, "sem erros");
        Afirmar.igual(4, f.atributos.get(Atributo.REFLEXOS), "reflexos do solo");
        Afirmar.verdade(f.armas.contains("katana"), "katana no equipamento");
        Afirmar.igual("colete-tatico", f.armadura, "armadura");
        Afirmar.igual(List.of("saque-rapido"), f.talentos, "talento inicial");
    }

    @Teste
    static void testeArquetipoInstalaImplanteDoEquipamento() {
        Ficha f = new Ficha();
        Criacao.aplicarArquetipo(f, C.arquetipos.get("netrunner"));
        Afirmar.verdade(f.implantes.contains("cyberdeck-basico"), "deck instalado");
    }

    @Teste
    static void testeErrosDePontos() {
        List<String> erros = Criacao.validar(new Ficha(), C);
        Afirmar.verdade(erros.contains("Distribua exatamente 9 pontos de atributo (faltam 9)"), "atributos: " + erros);
        Afirmar.verdade(erros.contains("Distribua exatamente 14 pontos de perícia (faltam 14)"), "perícias: " + erros);
        Afirmar.verdade(erros.contains("Escolha uma origem"), "origem");
        Afirmar.verdade(erros.contains("Defina 3 âncoras"), "âncoras");
        Afirmar.verdade(erros.contains("Escolha 1 talento Pivete"), "talento");
    }

    @Teste
    static void testeLimitesDeCriacao() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 5);
        f.pericias.put(Pericia.BRIGA, 4);
        List<String> erros = Criacao.validar(f, C);
        Afirmar.verdade(erros.contains("Atributo Corpo acima de 4 na criação"), "atributo máximo: " + erros);
        Afirmar.verdade(erros.contains("Perícia Briga acima de 3 na criação"), "perícia máxima: " + erros);
    }

    @Teste
    static void testeBloqueioCiberware() {
        Ficha f = new Ficha();
        f.atributos.put(Atributo.CORPO, 4);
        f.atributos.put(Atributo.TECNICA, 4);
        f.implantes.add("cyberdeck-basico");
        Afirmar.igual(Optional.of("Só um Sistema Operacional"), Ciberware.motivoBloqueio(f, C, "sandevistan"), "SO");
        Afirmar.igual(Optional.empty(), Ciberware.motivoBloqueio(f, C, "kiroshi"), "kiroshi cabe");
        f.implantes.add("kiroshi");
        Afirmar.igual(Optional.of("Sem espaço em Ótica"), Ciberware.motivoBloqueio(f, C, "otica-balistica"), "ótica cheia");
        Afirmar.igual(Optional.of("Implante já instalado"), Ciberware.motivoBloqueio(f, C, "kiroshi"), "repetido");

        Ficha fraca = new Ficha();
        fraca.implantes.add("mantis");
        Afirmar.igual(Optional.of("Capacidade insuficiente"), Ciberware.motivoBloqueio(fraca, C, "placas-dermicas"), "capacidade");
        Afirmar.igual(Optional.of("Implante desconhecido"), Ciberware.motivoBloqueio(fraca, C, "xyz"), "desconhecido");
    }
}
