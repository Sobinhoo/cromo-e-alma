package cromo.mesa;

import static cromo.mesa.AcoesTeste.acao;

import cromo.Afirmar;
import cromo.DadosFixos;
import cromo.Teste;
import cromo.json.Json;
import cromo.regras.Atributo;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import cromo.regras.Ficha;
import java.util.List;
import java.util.Map;

public final class MapaTeste {
    static final Catalogo C = Catalogo.carregar();

    record Cena(Mesa mesa, Jogador mestre, Jogador rina, Ficha ficha, Mapa mapa, Token token) {
    }

    static void ap(Mesa m, Jogador j, Map<String, Object> a) {
        Acoes.aplicar(m, j.id(), a, new DadosAleatorios(), C);
    }

    /** Mesa com um mapa 20×20 todo de piso e o token da Rina em (5,5). */
    static Cena montar() {
        Mesa m = new Mesa("MAPA22", "Mapa", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador rina = m.entrar("Rina", null, null);
        ap(m, rina, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, rina.id());
        ap(m, mestre, acao("tipo", "mapa.criar", "nome", "Beco", "largura", 20, "altura", 20));
        Mapa mapa = m.mapas.values().iterator().next();
        java.util.Arrays.fill(mapa.celulas, 1);
        ap(m, rina, acao("tipo", "token.criar", "mapaId", mapa.id, "tipoToken", "pc", "refId", f.id, "x", 5, "y", 5));
        Token t = m.tokens.values().iterator().next();
        return new Cena(m, mestre, rina, f, mapa, t);
    }

    @Teste
    static void testePintarEDesfazer() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.pintar", "mapaId", c.mapa().id, "celulas", List.of(List.of(2, 3, 2))));
        Afirmar.igual(2, c.mapa().celula(2, 3), "parede");
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.desfazer", "mapaId", c.mapa().id));
        Afirmar.igual(1, c.mapa().celula(2, 3), "voltou ao piso");
        for (int i = 0; i < 25; i++) {
            ap(c.mesa(), c.mestre(), acao("tipo", "mapa.pintar", "mapaId", c.mapa().id,
                    "celulas", List.of(List.of(i % 20, 0, 3))));
        }
        for (int i = 0; i < 20; i++) {
            ap(c.mesa(), c.mestre(), acao("tipo", "mapa.desfazer", "mapaId", c.mapa().id));
        }
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.mestre(), acao("tipo", "mapa.desfazer", "mapaId",
                c.mapa().id)), "só 20 desfazeres");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "mapa.pintar", "mapaId",
                c.mapa().id, "celulas", List.of(List.of(1, 1, 2)))), "jogador não pinta");
    }

    @Teste
    static void testeJogadorBloqueadoPorParede() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.pintar", "mapaId", c.mapa().id, "celulas", List.of(List.of(6, 5, 2))));
        try {
            ap(c.mesa(), c.rina(), acao("tipo", "token.mover", "tokenId", c.token().id, "x", 6, "y", 5));
            throw new AssertionError("devia negar");
        } catch (AcaoNegada e) {
            Afirmar.igual("Caminho bloqueado", e.getMessage(), "mensagem");
        }
        ap(c.mesa(), c.rina(), acao("tipo", "token.mover", "tokenId", c.token().id, "x", 5, "y", 6));
        Afirmar.igual(6, c.token().y, "andou");
        ap(c.mesa(), c.mestre(), acao("tipo", "token.mover", "tokenId", c.token().id, "x", 6, "y", 5));
        Afirmar.igual(6, c.token().x, "mestre consegue");
    }

    @Teste
    static void testeMoverForaDoMapaNegado() {
        Cena c = montar();
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "token.mover", "tokenId",
                c.token().id, "x", -1, "y", 0)), "fora");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.mestre(), acao("tipo", "token.mover", "tokenId",
                c.token().id, "x", 20, "y", 0)), "fora até para o mestre");
        Jogador outro = c.mesa().entrar("Kai", null, null);
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), outro, acao("tipo", "token.mover", "tokenId",
                c.token().id, "x", 4, "y", 4)), "token alheio");
    }

    @Teste
    static void testePortaSoAdjacente() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.pintar", "mapaId", c.mapa().id, "celulas", List.of(List.of(9, 9, 5))));
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "porta.alternar", "mapaId",
                c.mapa().id, "x", 9, "y", 9)), "longe");
        ap(c.mesa(), c.rina(), acao("tipo", "token.mover", "tokenId", c.token().id, "x", 8, "y", 8));
        ap(c.mesa(), c.rina(), acao("tipo", "porta.alternar", "mapaId", c.mapa().id, "x", 9, "y", 9));
        Afirmar.igual(6, c.mapa().celula(9, 9), "abriu");
        ap(c.mesa(), c.rina(), acao("tipo", "porta.alternar", "mapaId", c.mapa().id, "x", 9, "y", 9));
        Afirmar.igual(5, c.mapa().celula(9, 9), "fechou");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "porta.alternar", "mapaId",
                c.mapa().id, "x", 8, "y", 9)), "não é porta");
    }

    @Teste
    static void testeIniciativaOrdemEVolta() {
        Cena c = montar();
        c.ficha().atributos.put(Atributo.REFLEXOS, 2);
        int[] reflexos = {4, 3};
        for (int r : reflexos) {
            ap(c.mesa(), c.mestre(), acao("tipo", "ficha.criar"));
            Ficha npc = c.mesa().fichas.values().stream().filter(f -> f.donoId.equals(c.mestre().id())
                    && f.atributo(Atributo.REFLEXOS) == 1).findFirst().get();
            npc.atributos.put(Atributo.REFLEXOS, r);
            npc.nome = "R" + r;
            ap(c.mesa(), c.mestre(), acao("tipo", "token.criar", "mapaId", c.mapa().id, "tipoToken", "pc", "refId", npc.id,
                    "x", r, "y", 1));
        }
        Acoes.aplicar(c.mesa(), c.mestre().id(), acao("tipo", "iniciativa.montar"), new DadosFixos(1, 1, 1), C);
        Iniciativa ini = c.mesa().iniciativa;
        Afirmar.igual(3, ini.ordem.size(), "três na ordem");
        Afirmar.igual("R4", c.mesa().tokens.get(ini.ordem.get(0)).nome, "primeiro");
        Afirmar.igual("R3", c.mesa().tokens.get(ini.ordem.get(1)).nome, "segundo");
        Afirmar.igual(c.token().id, ini.ordem.get(2), "Rina por último");
        Afirmar.igual(1, ini.rodada, "rodada 1");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "iniciativa.avancar")),
                "não é a vez da Rina");
        ap(c.mesa(), c.mestre(), acao("tipo", "iniciativa.avancar"));
        ap(c.mesa(), c.mestre(), acao("tipo", "iniciativa.avancar"));
        Afirmar.igual(2, ini.indice, "vez da Rina");
        ap(c.mesa(), c.rina(), acao("tipo", "iniciativa.avancar"));
        Afirmar.igual(2, ini.rodada, "rodada 2");
        Afirmar.igual(0, ini.indice, "volta ao início");
    }

    @Teste
    static void testeVezDoMorrendoAvisa() {
        Cena c = montar();
        c.ficha().ferimentos = 4;
        c.ficha().turnosMorrendo = 1;
        ap(c.mesa(), c.mestre(), acao("tipo", "iniciativa.montar"));
        Afirmar.verdade(c.mesa().chat.stream().anyMatch(msg -> msg.texto.contains("precisa rolar Morrendo")),
                "aviso de Morrendo ao começar a vez");
        ap(c.mesa(), c.mestre(), acao("tipo", "iniciativa.limpar"));
        Afirmar.igual(0, c.mesa().iniciativa.ordem.size(), "limpou");
    }

    @Teste
    static void testeNpcCapangaCai() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "token.criar", "mapaId", c.mapa().id, "tipoToken", "npc",
                "refId", "maelstrom-capanga", "x", 1, "y", 1));
        Npc npc = c.mesa().npcs.values().iterator().next();
        npc.blindagem = 0;
        Afirmar.igual(3, npc.caixasTotal, "capanga tem 3 caixas");
        ap(c.mesa(), c.mestre(), acao("tipo", "npc.dano", "npcId", npc.id, "bruto", 2));
        Afirmar.verdade(!npc.caido, "de pé");
        ap(c.mesa(), c.mestre(), acao("tipo", "npc.dano", "npcId", npc.id, "bruto", 1));
        Afirmar.verdade(npc.caido, "caiu");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "npc.dano", "npcId", npc.id,
                "bruto", 1)), "só o mestre");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.rina(), acao("tipo", "token.criar", "mapaId",
                c.mapa().id, "tipoToken", "npc", "refId", "maelstrom-capanga", "x", 2, "y", 2)), "jogador não cria NPC");
    }

    @Teste
    static void testeMapaExemplo() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.exemplo", "indice", 0));
        Map<String, Object> ex = Json.comoMapa(C.mapasExemplo.get(0));
        List<Object> linhas = Json.lista(ex, "linhas");
        Mapa novo = c.mesa().mapas.values().stream().filter(x -> !x.id.equals(c.mapa().id)).findFirst().get();
        Afirmar.igual(String.valueOf(linhas.get(0)).length(), novo.largura, "largura");
        Afirmar.igual(linhas.size(), novo.altura, "altura");
        Afirmar.igual(2, novo.celula(0, 0), "canto é parede");
        Afirmar.igual(1, novo.celula(1, 1), "piso");
        Afirmar.verdade(!novo.rotulos.isEmpty(), "rótulos");
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.ativar", "mapaId", novo.id));
        Afirmar.igual(novo.id, c.mesa().mapaAtivo, "ativo");
        Afirmar.lanca(AcaoNegada.class, () -> ap(c.mesa(), c.mestre(), acao("tipo", "mapa.exemplo", "indice", 99)),
                "índice inválido");
    }

    @Teste
    static void testeNevoaEMapaIdaEVolta() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "nevoa.pintar", "mapaId", c.mapa().id, "revelar", true,
                "celulas", List.of(List.of(1, 1), List.of(2, 1))));
        Afirmar.verdade(c.mapa().revelada(1, 1), "revelada");
        Afirmar.verdade(!c.mapa().revelada(3, 3), "escondida");
        ap(c.mesa(), c.mestre(), acao("tipo", "mapa.rotulo", "mapaId", c.mapa().id, "x", 4, "y", 4, "texto", "Cofre"));
        String json = Json.escrever(c.mesa().paraMapa());
        Mesa copia = Mesa.deMapa(Json.comoMapa(Json.ler(json)));
        Afirmar.igual(json, Json.escrever(copia.paraMapa()), "ida e volta com mapa, névoa e tokens");
        Afirmar.verdade(copia.mapas.get(c.mapa().id).revelada(2, 1), "névoa preservada");
    }

    @Teste
    static void testeTokenNpcPegaRetratoDaFaccao() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "token.criar", "mapaId", c.mapa().id, "tipoToken", "npc",
                "refId", "maelstrom-capanga", "x", 2, "y", 2));
        Token t = c.mesa().tokens.values().stream().filter(o -> !o.ehPc()).findFirst().orElseThrow();
        Afirmar.igual("faccao-maelstrom", t.retrato, "retrato do NPC");
        Afirmar.igual("Capanga", c.mesa().npcs.get(t.refId).nivel, "nível do NPC");
        Afirmar.igual("faccao-maelstrom", Token.deMapa(Json.comoMapa(Json.ler(Json.escrever(t.paraMapa())))).retrato,
                "retrato vai e volta no JSON");
    }

    @Teste
    static void testeTokenPcPegaRetratoDaFichaOuArquetipo() {
        Cena c = montar();
        Afirmar.igual("", c.token().retrato, "ficha sem arquétipo nem retrato");
        ap(c.mesa(), c.rina(), acao("tipo", "ficha.arquetipo", "fichaId", c.ficha().id, "arquetipoId", "netrunner"));
        Afirmar.igual("arquetipo-netrunner", c.token().retrato, "segue o arquétipo");
        ap(c.mesa(), c.rina(), acao("tipo", "ficha.atualizar", "fichaId", c.ficha().id,
                "ficha", Map.of("retrato", "extra-civil")));
        Afirmar.igual("extra-civil", c.ficha().retrato, "ficha guardou");
        Afirmar.igual("extra-civil", c.token().retrato, "token existente mudou");
    }

    @Teste
    static void testeNpcAntigoSemNivelGanhaONivelDoCatalogo() {
        Cena c = montar();
        ap(c.mesa(), c.mestre(), acao("tipo", "token.criar", "mapaId", c.mapa().id, "tipoToken", "npc",
                "refId", "tyger-tenente", "x", 2, "y", 2));
        Npc n = c.mesa().npcs.values().iterator().next();
        n.nivel = ""; // NPC salvo pela v1, antes do campo existir
        Map<String, Object> npc = Json.comoMapa(Json.lista(Visao.para(c.mesa(), c.mestre().id(), C), "npcs").get(0));
        Afirmar.igual("Tenente", Json.texto(npc, "nivel", ""), "o mestre vê o nível do catálogo");
    }
}
