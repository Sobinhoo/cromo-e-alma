package cromo.mesa;

import cromo.Afirmar;
import cromo.DadosFixos;
import cromo.Teste;
import cromo.json.Json;
import cromo.regras.Atributo;
import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import cromo.regras.Ficha;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AcoesTeste {
    static final Catalogo C = Catalogo.carregar();

    public static Map<String, Object> acao(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put((String) pares[i], pares[i + 1]);
        }
        return m;
    }

    static Ficha fichaDe(Mesa m, String jogadorId) {
        for (Ficha f : m.fichas.values()) {
            if (f.donoId.equals(jogadorId)) {
                return f;
            }
        }
        throw new AssertionError("sem ficha");
    }

    static Ficha criarFicha(Mesa m, Jogador j) {
        Acoes.aplicar(m, j.id(), acao("tipo", "ficha.criar"), new DadosAleatorios(), C);
        return fichaDe(m, j.id());
    }

    @Teste
    static void testeReentrarComMesmoTokenMantemJogador() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Jogador de_novo = m.entrar("Kai", a.token(), null);
        Afirmar.igual(a.id(), de_novo.id(), "mesmo id");
        Afirmar.igual(1, m.jogadores.size(), "um jogador só");
        Afirmar.verdade(!a.mestre(), "não é mestre");
    }

    @Teste
    static void testeSenhaFazMestre() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Afirmar.verdade(m.entrar("Mestra", null, "neon").mestre(), "senha certa");
        int antes = m.jogadores.size();
        Afirmar.igual("Senha de mestre errada", Afirmar.lanca(AcaoNegada.class, () -> m.entrar("Intruso", null, "x"), "senha errada").getMessage(), "mensagem");
        Afirmar.igual(antes, m.jogadores.size(), "senha errada não cria jogador");
        Afirmar.verdade(!m.entrar("Kai", null, null).mestre(), "sem senha é jogador");
        Afirmar.verdade(m.verificarSenha("neon"), "verifica");
        Afirmar.verdade(!m.verificarSenha("Neon"), "diferencia maiúsculas");
    }

    @Teste
    static void testeRolarPericiaAplicaRuidoDeCromo() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Ficha f = criarFicha(m, a);
        Acoes.aplicar(m, a.id(), acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha",
                acao("atributos", acao("REFLEXOS", 3))), new DadosAleatorios(), C);
        Acoes.aplicar(m, a.id(), acao("tipo", "ficha.implante", "fichaId", f.id, "implanteId", "mantis",
                "instalar", true), new DadosAleatorios(), C);
        Afirmar.verdade(f.implantes.contains("mantis"), "mantis instalada");
        int chatAntes = m.chat.size();
        Acoes.aplicar(m, a.id(), acao("tipo", "rolar.pericia", "fichaId", f.id, "pericia", "LAMINAS",
                "dificuldade", 1), new DadosFixos(4, 1, 1), C);
        Afirmar.igual(3, f.ruido, "ruído base 1 + 2 dos dados de cromo");
        MensagemChat ultima = m.chat.get(chatAntes);
        Afirmar.igual("rolagem", ultima.tipo, "tipo rolagem");
        Afirmar.verdade(m.chat.get(m.chat.size() - 1).texto.contains("Ruído"), "aviso de ruído");
        Afirmar.igual(2L, ((Number) ultima.rolagem.get("ruidoGerado")).longValue(), "ruído na mensagem");
    }

    @Teste
    static void testeImplanteBloqueadoNegado() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Ficha f = criarFicha(m, a);
        Acoes.aplicar(m, a.id(), acao("tipo", "ficha.implante", "fichaId", f.id, "implanteId", "cyberdeck-basico",
                "instalar", true), new DadosAleatorios(), C);
        Afirmar.lanca(AcaoNegada.class, () -> Acoes.aplicar(m, a.id(), acao("tipo", "ficha.implante", "fichaId", f.id,
                "implanteId", "sandevistan", "instalar", true), new DadosAleatorios(), C), "só um SO");
        Acoes.aplicar(m, a.id(), acao("tipo", "ficha.implante", "fichaId", f.id, "implanteId", "cyberdeck-basico",
                "instalar", false), new DadosAleatorios(), C);
        Afirmar.verdade(f.implantes.isEmpty(), "removido");
    }

    @Teste
    static void testeJogadorNaoEditaFichaAlheia() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Jogador b = m.entrar("Lia", null, null);
        Ficha fa = criarFicha(m, a);
        try {
            Acoes.aplicar(m, b.id(), acao("tipo", "ficha.atualizar", "fichaId", fa.id, "ficha", acao("nome", "X")),
                    new DadosAleatorios(), C);
            throw new AssertionError("devia negar");
        } catch (AcaoNegada e) {
            Afirmar.igual("Você não pode mexer nesta ficha", e.getMessage(), "mensagem");
        }
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Acoes.aplicar(m, mestre.id(), acao("tipo", "ficha.atualizar", "fichaId", fa.id, "ficha", acao("nome", "Kai")),
                new DadosAleatorios(), C);
        Afirmar.igual("Kai", fa.nome, "mestre edita");
    }

    @Teste
    static void testeAtualizarNaoTrocaDono() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Jogador b = m.entrar("Lia", null, null);
        Ficha fa = criarFicha(m, a);
        Acoes.aplicar(m, a.id(), acao("tipo", "ficha.atualizar", "fichaId", fa.id, "ficha",
                acao("donoId", b.id(), "id", "outro", "atributos", acao("CORPO", 99))), new DadosAleatorios(), C);
        Afirmar.igual(a.id(), fa.donoId, "dono mantido");
        Afirmar.verdade(m.fichas.containsKey(fa.id), "id mantido");
        Afirmar.igual(6, fa.atributo(Atributo.CORPO), "limitado");
    }

    @Teste
    static void testeJogadorTemUmaFicha() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        criarFicha(m, a);
        Afirmar.lanca(AcaoNegada.class, () -> Acoes.aplicar(m, a.id(), acao("tipo", "ficha.criar"),
                new DadosAleatorios(), C), "segunda ficha");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Acoes.aplicar(m, mestre.id(), acao("tipo", "ficha.criar"), new DadosAleatorios(), C);
        Acoes.aplicar(m, mestre.id(), acao("tipo", "ficha.criar"), new DadosAleatorios(), C);
        Afirmar.igual(3, m.fichas.size(), "mestre tem várias");
    }

    @Teste
    static void testeAcaoDesconhecidaNegada() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        try {
            Acoes.aplicar(m, a.id(), acao("tipo", "xyz"), new DadosAleatorios(), C);
            throw new AssertionError("devia negar");
        } catch (AcaoNegada e) {
            Afirmar.verdade(e.getMessage().contains("Ação desconhecida"), e.getMessage());
        }
        Afirmar.lanca(AcaoNegada.class, () -> Acoes.aplicar(m, "ninguem", acao("tipo", "chat", "texto", "oi"),
                new DadosAleatorios(), C), "jogador desconhecido");
        Afirmar.lanca(AcaoNegada.class, () -> Acoes.aplicar(m, a.id(), acao("tipo", "sessao.nova"),
                new DadosAleatorios(), C), "só mestre");
        Afirmar.igual(0L, m.versao, "nada aplicado");
    }

    @Teste
    static void testeRolagemSecretaSoParaMestre() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador b = m.entrar("Lia", null, null);
        Acoes.aplicar(m, mestre.id(), acao("tipo", "chat", "texto", "/rs 3d6"), new DadosFixos(1, 2, 3), C);
        Acoes.aplicar(m, b.id(), acao("tipo", "chat", "texto", "/r 2d6 dif 1"), new DadosFixos(5, 6), C);
        Afirmar.igual(2, m.chat.size(), "duas mensagens");
        Afirmar.verdade(m.chat.get(0).secreta, "primeira secreta");
        List<Object> chatB = Json.lista(Visao.para(m, b.id(), C), "chat");
        Afirmar.igual(1, chatB.size(), "jogador só vê a pública");
        List<Object> chatM = Json.lista(Visao.para(m, mestre.id(), C), "chat");
        Afirmar.igual(2, chatM.size(), "mestre vê tudo");
        Afirmar.lanca(AcaoNegada.class, () -> Acoes.aplicar(m, b.id(), acao("tipo", "chat", "texto", "/r banana"),
                new DadosAleatorios(), C), "comando inválido");
    }

    @Teste
    static void testeChatLimitadoA300() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        for (int i = 0; i < 350; i++) {
            Acoes.aplicar(m, a.id(), acao("tipo", "chat", "texto", "msg " + i), new DadosAleatorios(), C);
        }
        Afirmar.igual(300, m.chat.size(), "limite");
        Afirmar.igual("msg 349", m.chat.get(299).texto, "a última fica");
    }

    @Teste
    static void testeAcoesConcorrentesNaoSePerdem() throws Exception {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        List<Jogador> js = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            js.add(m.entrar("J" + i, null, null));
        }
        List<Thread> threads = new ArrayList<>();
        for (Jogador j : js) {
            threads.add(Thread.ofVirtual().start(() -> {
                for (int k = 0; k < 50; k++) {
                    Acoes.aplicar(m, j.id(), acao("tipo", "chat", "texto", "oi"), new DadosAleatorios(), C);
                }
            }));
        }
        for (Thread t : threads) {
            t.join();
        }
        Afirmar.igual(400L, m.versao, "todas aplicadas");
        Afirmar.igual(300, m.chat.size(), "chat no limite");
    }

    @Teste
    static void testeVisaoNaoVazaSenha() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador mestre = m.entrar("Mestra", null, "neon");
        Jogador a = m.entrar("Kai", null, null);
        criarFicha(m, a);
        String visao = Json.escrever(Visao.para(m, a.id(), C));
        Afirmar.verdade(!visao.contains("senhaHash"), "sem senhaHash");
        Afirmar.verdade(!visao.contains(m.senhaHash), "sem hash");
        Afirmar.verdade(m.sal.isEmpty() || !visao.contains(m.sal), "sem sal");
        Afirmar.verdade(!visao.contains("pbkdf2"), "sem pedaço do hash");
        Afirmar.verdade(!visao.contains(a.token()), "sem token próprio");
        Afirmar.verdade(!visao.contains(mestre.token()), "sem token do mestre");
        Afirmar.verdade(visao.contains("\"derivados\""), "fichas com derivados");
        Afirmar.verdade(visao.contains("\"eu\""), "eu");
        String visaoMestre = Json.escrever(Visao.para(m, mestre.id(), C));
        Afirmar.verdade(!visaoMestre.contains(a.token()), "mestre também não vê tokens");
    }

    @Teste
    static void testeAdrenalinaRerolaEReduz() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Ficha f = criarFicha(m, a);
        f.atributos.put(Atributo.FRIEZA, 2);
        Acoes.aplicar(m, a.id(), acao("tipo", "rolar.pericia", "fichaId", f.id, "pericia", "BRIGA",
                "dificuldade", 1), new DadosFixos(2), C);
        Afirmar.verdade(!Boolean.TRUE.equals(m.chat.get(m.chat.size() - 1).rolagem.get("sucesso")), "falhou");
        Acoes.aplicar(m, a.id(), acao("tipo", "adrenalina", "fichaId", f.id, "uso", "rerolar"), new DadosFixos(6), C);
        MensagemChat rerolada = m.chat.get(m.chat.size() - 1);
        Afirmar.verdade(Boolean.TRUE.equals(rerolada.rolagem.get("sucesso")), "rerolada acertou");
        Afirmar.igual(1, f.adrenalinaGasta, "gastou 1");

        Acoes.aplicar(m, a.id(), acao("tipo", "dano", "fichaId", f.id, "bruto", 3, "ignoraBlindagem", 0),
                new DadosAleatorios(), C);
        Afirmar.igual(3, f.ferimentos, "3 ferimentos");
        Acoes.aplicar(m, a.id(), acao("tipo", "adrenalina", "fichaId", f.id, "uso", "reduzir"), new DadosAleatorios(), C);
        Afirmar.igual(1, f.ferimentos, "reduziu 2");
        Afirmar.lanca(AcaoNegada.class, () -> Acoes.aplicar(m, a.id(), acao("tipo", "adrenalina", "fichaId", f.id,
                "uso", "reduzir"), new DadosAleatorios(), C), "sem adrenalina");
    }

    @Teste
    static void testeSurtoAvisaNoChat() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Ficha f = criarFicha(m, a);
        Acoes.aplicar(m, a.id(), acao("tipo", "ruido", "fichaId", f.id, "n", 10), new DadosAleatorios(), C);
        Afirmar.verdade(m.chat.get(m.chat.size() - 1).texto.contains("⚠ SURTO"), "aviso de surto");
        Acoes.aplicar(m, a.id(), acao("tipo", "surto.resolver", "fichaId", f.id, "cicatriz", "Medo de espelhos"),
                new DadosAleatorios(), C);
        Afirmar.igual(6, f.ruido, "volta a 6");
        Afirmar.igual(List.of("Medo de espelhos"), f.cicatrizes, "cicatriz");
    }

    @Teste
    static void testeHackEBraindance() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Ficha f = criarFicha(m, a);
        Acoes.aplicar(m, a.id(), acao("tipo", "ficha.arquetipo", "fichaId", f.id, "arquetipoId", "netrunner"),
                new DadosAleatorios(), C);
        Afirmar.verdade(f.ramAtual > 0, "RAM cheia ao aplicar arquétipo");
        int ram = f.ramAtual;
        Acoes.aplicar(m, a.id(), acao("tipo", "hack", "fichaId", f.id, "quickhackId", "ping", "ice", 1),
                new DadosFixos(6, 6, 6, 6, 6, 6, 6, 6), C);
        Afirmar.igual(ram - 1, f.ramAtual, "ping gasta 1");

        CenaBD cena = new CenaBD();
        cena.titulo = "Cofre";
        cena.camadas.put("Visual", List.of(new CenaBD.Pista("Tatuagem", 1)));
        m.cenas.put(cena.id, cena);
        Acoes.aplicar(m, a.id(), acao("tipo", "bd.rolar", "fichaId", f.id, "cenaId", cena.id, "camada", "Visual"),
                new DadosFixos(6, 6, 6, 6, 6, 6, 6, 6), C);
        Afirmar.igual(1, cena.reveladas.get("Visual"), "revelou");
        Afirmar.verdade(m.chat.get(m.chat.size() - 1).texto.contains("Tatuagem"), "pista no chat");
    }

    @Teste
    static void testeMesaIdaEVolta() {
        Mesa m = new Mesa("ABC234", "Teste", "neon");
        Jogador a = m.entrar("Kai", null, null);
        Ficha f = criarFicha(m, a);
        f.nome = "Kai Ñandú";
        Acoes.aplicar(m, a.id(), acao("tipo", "chat", "texto", "olá, çà"), new DadosAleatorios(), C);
        String json = Json.escrever(m.paraMapa());
        Mesa copia = Mesa.deMapa(Json.comoMapa(Json.ler(json)));
        Afirmar.igual(json, Json.escrever(copia.paraMapa()), "ida e volta");
        Afirmar.verdade(copia.verificarSenha("neon"), "senha preservada");
        Afirmar.igual(a.id(), copia.entrar("Kai", a.token(), null).id(), "token preservado");
    }

    @Teste
    static void testeRetratoInvalidoEhIgnorado() {
        Mesa m = new Mesa("RETR01", "Retrato", "neon");
        Jogador rina = m.entrar("Rina", null, null);
        Ficha f = criarFicha(m, rina);
        Acoes.aplicar(m, rina.id(), acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha", Map.of("retrato", "extra-civil")),
                new DadosAleatorios(), C);
        for (String ruim : new String[] {"../../x", "nao-existe", "a".repeat(5000)}) {
            Acoes.aplicar(m, rina.id(), acao("tipo", "ficha.atualizar", "fichaId", f.id, "ficha", Map.of("retrato", ruim)),
                    new DadosAleatorios(), C);
            Afirmar.igual("extra-civil", f.retrato, "ignorou " + ruim.substring(0, Math.min(12, ruim.length())));
        }
        Afirmar.igual("extra-civil", Ficha.deMapa(f.paraMapa()).retrato, "retrato vai e volta");
    }
}
