package cromo.mesa;

import static cromo.mesa.AcoesTeste.acao;

import cromo.Afirmar;
import cromo.DadosFixos;
import cromo.Teste;
import cromo.json.Json;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import cromo.regras.Ficha;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class MestreTeste {
    static final Catalogo C = Catalogo.carregar();

    static void ap(Mesa m, Jogador j, Map<String, Object> a) {
        Acoes.aplicar(m, j.id(), a, new DadosAleatorios(), C);
    }

    static int[] seis(int n) {
        int[] v = new int[n];
        Arrays.fill(v, 6);
        return v;
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> lista(Map<String, Object> visao, String chave) {
        return (List<Map<String, Object>>) (List<?>) visao.get(chave);
    }

    @Teste
    static void testeVisaoFiltraNevoaSegredosEShards() {
        Mesa m = new Mesa("VIS234", "Visão", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador a = m.entrar("Ana", null, null);
        Jogador b = m.entrar("Beto", null, null);
        ap(m, mestre, acao("tipo", "mapa.criar", "nome", "Cofre", "largura", 20, "altura", 20));
        Mapa mapa = m.mapas.values().iterator().next();
        ap(m, mestre, acao("tipo", "mapa.pintar", "mapaId", mapa.id, "celulas", List.of(List.of(5, 5, 2), List.of(1, 1, 1))));
        ap(m, mestre, acao("tipo", "mapa.rotulo", "mapaId", mapa.id, "x", 5, "y", 5, "texto", "Cofre secreto"));
        ap(m, mestre, acao("tipo", "nevoa.pintar", "mapaId", mapa.id, "revelar", true, "celulas", List.of(List.of(1, 1))));
        ap(m, mestre, acao("tipo", "token.criar", "mapaId", mapa.id, "tipoToken", "npc", "refId", "maelstrom-capanga",
                "x", 5, "y", 5));
        ap(m, mestre, acao("tipo", "shard.criar", "titulo", "Mensagem", "texto", "O cofre abre às 3h."));
        Shard shard = m.shards.values().iterator().next();
        ap(m, mestre, acao("tipo", "shard.entregar", "shardId", shard.id, "jogadorIds", List.of(a.id())));
        ap(m, mestre, acao("tipo", "relogio.criar", "nome", "Alarme", "segmentos", 4, "oculto", true));
        ap(m, mestre, acao("tipo", "bd.criar", "titulo", "Beco", "camadas", Map.of("Visual",
                List.of(Map.of("texto", "Sangue", "dificuldade", 1), Map.of("texto", "Faca", "dificuldade", 2)))));
        m.cenas.values().iterator().next().reveladas.put("Visual", 1);

        Map<String, Object> vb = Visao.para(m, b.id(), C);
        Map<String, Object> mapaB = lista(vb, "mapas").get(0);
        Afirmar.igual('0', Json.texto(mapaB, "celulas", "").charAt(5 * 20 + 5), "parede sob névoa vira 0");
        Afirmar.igual('1', Json.texto(mapaB, "celulas", "").charAt(1 * 20 + 1), "casa revelada fica");
        Afirmar.igual(0, Json.lista(mapaB, "rotulos").size(), "rótulo sob névoa some");
        Afirmar.igual(0, lista(vb, "tokens").size(), "token sob névoa some");
        Afirmar.igual(0, lista(vb, "shards").size(), "shard de outro não aparece");
        Afirmar.igual(0, lista(vb, "relogios").size(), "relógio oculto some");
        Map<String, Object> cenaB = lista(vb, "cenas").get(0);
        Afirmar.igual(1, Json.lista(Json.mapa(cenaB, "camadas"), "Visual").size(), "só a pista revelada");
        Map<String, Object> npcB = lista(vb, "npcs").get(0);
        Afirmar.verdade(!npcB.containsKey("blindagem") && !npcB.containsKey("ferimentos"), "NPC sem números");
        Afirmar.igual("Capanga", Json.texto(npcB, "nivel", ""), "nível do NPC");
        Afirmar.verdade(lista(vb, "chat").stream().noneMatch(c -> String.valueOf(c.get("texto")).contains("shard")),
                "aviso de entrega só para quem recebeu");

        Map<String, Object> va = Visao.para(m, a.id(), C);
        Afirmar.igual(1, lista(va, "shards").size(), "Ana vê o shard");
        Afirmar.verdade(lista(va, "chat").stream().anyMatch(c -> String.valueOf(c.get("texto")).contains("Mensagem")),
                "Ana recebe o aviso");

        Map<String, Object> vm = Visao.para(m, mestre.id(), C);
        Afirmar.igual('2', Json.texto(lista(vm, "mapas").get(0), "celulas", "").charAt(5 * 20 + 5), "mestre vê a parede");
        Afirmar.igual(1, lista(vm, "tokens").size(), "mestre vê o token");
        Afirmar.igual(1, lista(vm, "shards").size(), "mestre vê o shard");
        Afirmar.igual(1, lista(vm, "relogios").size(), "mestre vê o relógio");
        Afirmar.igual(2, Json.lista(Json.mapa(lista(vm, "cenas").get(0), "camadas"), "Visual").size(), "mestre vê as pistas");
        Afirmar.verdade(lista(vm, "npcs").get(0).containsKey("blindagem"), "mestre vê a blindagem");
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, a, acao("tipo", "shard.criar", "titulo", "x", "texto", "y")),
                "jogador não cria shard");
    }

    @Teste
    static void testeFichasDoMestreFicamComOMestre() {
        Mesa m = new Mesa("VIS234", "Visão", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador a = m.entrar("Ana", null, null);
        ap(m, mestre, acao("tipo", "ficha.criar"));
        ap(m, a, acao("tipo", "ficha.criar"));
        Afirmar.igual(1, lista(Visao.para(m, a.id(), C), "fichas").size(), "jogador só vê fichas de jogadores");
        Afirmar.igual(2, lista(Visao.para(m, mestre.id(), C), "fichas").size(), "mestre vê todas");
    }

    @Teste
    static void testeGigPagamento() {
        Map<String, Object> gig = GeradorGig.gerar(new DadosFixos(3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3), C.gigs, "Watson", 2);
        Afirmar.igual(1800, Json.inteiro(gig, "pagamento", 0), "500 × 3 + 100 × 3");
        for (String campo : List.of("distrito", "fixer", "cliente", "alvo", "local", "complicacao")) {
            Afirmar.verdade(!Json.texto(gig, campo, "").isBlank(), "campo " + campo);
        }
        Afirmar.verdade(Json.lista(Json.mapa(C.gigs, "fixers"), "Watson").contains(gig.get("fixer")), "fixer de Watson");
        Map<String, Object> sorteado = GeradorGig.gerar(new DadosAleatorios(), C.gigs, "", 0);
        Afirmar.verdade(Json.lista(C.gigs, "distritos").contains(sorteado.get("distrito")), "sorteia um distrito");

        Mesa m = new Mesa("GIG234", "Gig", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        ap(m, mestre, acao("tipo", "gig.gerar", "distrito", "Watson"));
        MensagemChat msg = m.chat.get(m.chat.size() - 1);
        Afirmar.verdade(msg.secreta && msg.autorId.equals(mestre.id()), "gig é segredo do mestre");
    }

    @Teste
    static void testeTraumaRelogio() {
        Mesa m = new Mesa("TRA234", "Trauma", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador rina = m.entrar("Rina", null, null);
        ap(m, rina, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, rina.id());
        f.planoTrauma = "Ouro";
        ap(m, mestre, acao("tipo", "mapa.criar", "nome", "Rua", "largura", 10, "altura", 10));
        Mapa mapa = m.mapas.values().iterator().next();
        ap(m, rina, acao("tipo", "token.criar", "mapaId", mapa.id, "tipoToken", "pc", "refId", f.id, "x", 1, "y", 1));
        ap(m, mestre, acao("tipo", "iniciativa.montar"));

        Acoes.aplicar(m, rina.id(), acao("tipo", "trauma.chamar", "fichaId", f.id, "local", "Watson"), new DadosFixos(4), C);
        Relogio r = m.relogios.values().iterator().next();
        Afirmar.igual(4, r.contagemPorTurno, "chega em 4 turnos");
        Afirmar.verdade(r.nome.contains("Trauma Team") && !r.oculto, "relógio visível da Trauma Team");
        for (int i = 0; i < 3; i++) {
            ap(m, mestre, acao("tipo", "iniciativa.avancar"));
        }
        Afirmar.verdade(m.chat.stream().noneMatch(c -> c.texto.contains("Trauma Team chegou")), "ainda não");
        ap(m, mestre, acao("tipo", "iniciativa.avancar"));
        Afirmar.verdade(m.chat.stream().anyMatch(c -> c.texto.contains("Trauma Team chegou")), "chegou");
        Afirmar.verdade(r.cheio(), "relógio cheio na chegada");

        int relogios = m.relogios.size();
        ap(m, rina, acao("tipo", "trauma.chamar", "fichaId", f.id, "local", "Dogtown"));
        Afirmar.verdade(m.chat.get(m.chat.size() - 1).texto.contains("A Trauma Team não entra aqui"), "recusa");
        Afirmar.igual(relogios, m.relogios.size(), "sem relógio novo");
        f.planoTrauma = "";
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, rina, acao("tipo", "trauma.chamar", "fichaId", f.id, "local", "Watson")),
                "sem plano");
    }

    @Teste
    static void testeHackAvancaRelogio() {
        Mesa m = new Mesa("HAC234", "Hack", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador kai = m.entrar("Kai", null, null);
        ap(m, kai, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, kai.id());
        ap(m, kai, acao("tipo", "ficha.arquetipo", "fichaId", f.id, "arquetipoId", "netrunner"));
        ap(m, kai, acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha", Map.of("quickhacks", List.of("curto-circuito"))));
        ap(m, mestre, acao("tipo", "relogio.criar", "nome", "Rastro do Arasaka", "segmentos", 4, "oculto", false));
        Relogio r = m.relogios.values().iterator().next();
        Acoes.aplicar(m, kai.id(), acao("tipo", "hack", "fichaId", f.id, "quickhackId", "curto-circuito", "ice", 1,
                "relogioId", r.id), new DadosFixos(seis(40)), C);
        Afirmar.igual(2, r.preenchidos, "curto-circuito deixa 2 de rastro");
        f.ramAtual = 10;
        Acoes.aplicar(m, kai.id(), acao("tipo", "hack", "fichaId", f.id, "quickhackId", "curto-circuito", "ice", 1,
                "relogioId", r.id), new DadosFixos(seis(40)), C);
        Afirmar.verdade(r.cheio(), "cheio");
        Afirmar.verdade(m.chat.stream().anyMatch(c -> c.texto.contains("Rastro completo")), "aviso de rastro completo");
    }

    @Teste
    static void testeBraindanceCriadaPeloMestreRevela() {
        Mesa m = new Mesa("BDR234", "BD", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador rina = m.entrar("Rina", null, null);
        ap(m, rina, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, rina.id());
        f.atributos.put(cromo.regras.Atributo.INTELECTO, 3);
        f.pericias.put(cromo.regras.Pericia.INVESTIGACAO, 3);
        // Igual ao que o navegador manda (JSON de verdade, com as três camadas).
        ap(m, mestre, Json.comoMapa(Json.ler("{\"tipo\":\"bd.criar\",\"titulo\":\"Beco\",\"descricao\":\"\",\"camadas\":{\"Visual\":"
                + "[{\"dificuldade\":1,\"texto\":\"Tatuagem\"},{\"dificuldade\":3,\"texto\":\"Placa\"}],\"Áudio\":[],\"Térmica\":[]}}")));
        CenaBD cena = m.cenas.values().iterator().next();
        Acoes.aplicar(m, rina.id(), acao("tipo", "bd.rolar", "fichaId", f.id, "cenaId", cena.id, "camada", "Visual"),
                new DadosFixos(seis(20)), C);
        Afirmar.igual(2, cena.reveladas.get("Visual"), "as duas pistas");
    }

    @Teste
    static void testeSoOMestreMudaReputacao() {
        Mesa m = new Mesa("REP234", "Rep", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador ana = m.entrar("Ana", null, null);
        ap(m, ana, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, ana.id());
        ap(m, ana, acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha", Map.of("reputacao", Map.of("Arasaka", 3), "notas", "oi")));
        Afirmar.verdade(f.reputacao.isEmpty(), "jogador não mexe na própria reputação");
        Afirmar.igual("oi", f.notas, "o resto da atualização vale");
        ap(m, mestre, acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha", Map.of("reputacao", Map.of("Arasaka", -2))));
        Afirmar.igual(-2, f.reputacao.get("Arasaka"), "mestre ajusta");
    }

    @Teste
    static void testeMestrePassaFichaParaJogadorNovo() {
        Mesa m = new Mesa("PAS234", "Pas", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador antigo = m.entrar("Ana", null, null);
        ap(m, antigo, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, antigo.id());
        Jogador novo = m.entrar("Ana", null, null);
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, novo, acao("tipo", "ficha.transferir", "fichaId", f.id, "jogadorId", novo.id())),
                "jogador não pega ficha dos outros");
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, mestre, acao("tipo", "ficha.transferir", "fichaId", f.id, "jogadorId", "ninguem")),
                "jogador inexistente");
        ap(m, mestre, acao("tipo", "ficha.transferir", "fichaId", f.id, "jogadorId", novo.id()));
        Afirmar.igual(novo.id(), f.donoId, "a ficha agora é do jogador novo");
        ap(m, novo, acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha", Map.of("notas", "voltei")));
        Afirmar.igual("voltei", f.notas, "e ele consegue editar");
        Jogador bia = m.entrar("Bia", null, null);
        ap(m, bia, acao("tipo", "ficha.criar"));
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, mestre, acao("tipo", "ficha.transferir", "fichaId", f.id, "jogadorId", bia.id())),
                "quem já tem ficha não recebe outra");
    }

    @Teste
    static void testeSoLancaQuickhackCarregado() {
        Mesa m = new Mesa("QHK234", "Qh", "neon");
        Jogador kai = m.entrar("Kai", null, null);
        ap(m, kai, acao("tipo", "ficha.criar"));
        Ficha f = AcoesTeste.fichaDe(m, kai.id());
        ap(m, kai, acao("tipo", "ficha.arquetipo", "fichaId", f.id, "arquetipoId", "netrunner"));
        f.ramAtual = 10;
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, kai, acao("tipo", "hack", "fichaId", f.id, "quickhackId", "detonacao", "ice", 1)),
                "Detonação não está no deck");
        ap(m, kai, acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha",
                Map.of("quickhacks", List.of("detonacao", "ping", "cegar", "contagio"))));
        Afirmar.igual(List.of("detonacao", "ping", "cegar"), f.quickhacks, "o deck guarda só 3");
        ap(m, kai, acao("tipo", "hack", "fichaId", f.id, "quickhackId", "detonacao", "ice", 1));
    }

    @Teste
    static void testeCalorECred() {
        Mesa m = new Mesa("CAL234", "Calor", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador a = m.entrar("Ana", null, null);
        ap(m, mestre, acao("tipo", "calor.definir", "valor", 9));
        ap(m, mestre, acao("tipo", "cred.definir", "valor", 4));
        Afirmar.igual(5, m.calor, "calor vai até 5");
        Afirmar.igual(4, m.credGrupo, "cred");
        Afirmar.lanca(AcaoNegada.class, () -> ap(m, a, acao("tipo", "calor.definir", "valor", 1)), "só o mestre");
        ap(m, mestre, acao("tipo", "shard.criar", "titulo", "Nota", "texto", "abc"));
        String json = Json.escrever(m.paraMapa());
        Afirmar.igual(json, Json.escrever(Mesa.deMapa(Json.comoMapa(Json.ler(json))).paraMapa()), "shards ida e volta");
    }
}
