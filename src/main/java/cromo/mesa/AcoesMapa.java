package cromo.mesa;

import cromo.json.Json;
import cromo.regras.Atributo;
import cromo.regras.Catalogo;
import cromo.regras.Catalogo.Ameaca;
import cromo.regras.Dados;
import cromo.regras.Ficha;
import cromo.regras.Netrunning;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Ações de mapa, tokens, névoa, NPCs e iniciativa. Chamado por {@link Acoes} dentro do synchronized. */
final class AcoesMapa {
    private static final int LIMITE_CASAS = 6400;

    private AcoesMapa() {
    }

    /** Devolve false se o tipo não é uma ação de mapa. */
    static boolean executar(Mesa mesa, Jogador j, String tipo, Map<String, Object> a, Dados dados, Catalogo c) {
        switch (tipo) {
            case "mapa.criar" -> {
                Acoes.exigirMestre(j);
                adicionar(mesa, Mapa.novo(Json.texto(a, "nome", "Mapa"), Json.inteiro(a, "largura", 40),
                        Json.inteiro(a, "altura", 30)));
            }
            case "mapa.exemplo" -> {
                Acoes.exigirMestre(j);
                int i = Json.inteiro(a, "indice", -1);
                if (i < 0 || i >= c.mapasExemplo.size()) {
                    throw new AcaoNegada("Mapa de exemplo inexistente");
                }
                adicionar(mesa, Mapa.deExemplo(Json.comoMapa(c.mapasExemplo.get(i))));
            }
            case "mapa.ativar" -> {
                Acoes.exigirMestre(j);
                mesa.mapaAtivo = mapa(mesa, a).id;
            }
            case "mapa.remover" -> {
                Acoes.exigirMestre(j);
                Mapa m = mapa(mesa, a);
                mesa.mapas.remove(m.id);
                for (Token t : new ArrayList<>(mesa.tokens.values())) {
                    if (t.mapaId.equals(m.id)) {
                        removerToken(mesa, t);
                    }
                }
                if (m.id.equals(mesa.mapaAtivo)) {
                    mesa.mapaAtivo = mesa.mapas.isEmpty() ? null : mesa.mapas.keySet().iterator().next();
                }
            }
            case "mapa.pintar" -> {
                Acoes.exigirMestre(j);
                mapa(mesa, a).pintar(casas(a, 3));
            }
            case "mapa.desfazer" -> {
                Acoes.exigirMestre(j);
                mapa(mesa, a).desfazerUltima();
            }
            case "mapa.rotulo" -> {
                Acoes.exigirMestre(j);
                mapa(mesa, a).rotular(Json.inteiro(a, "x", -1), Json.inteiro(a, "y", -1), Json.texto(a, "texto", ""));
            }
            case "nevoa.pintar" -> {
                Acoes.exigirMestre(j);
                mapa(mesa, a).alterarNevoa(casas(a, 2), Json.logico(a, "revelar", true));
            }
            case "porta.alternar" -> alternarPorta(mesa, j, a);
            case "token.criar" -> criarToken(mesa, j, a, c);
            case "token.mover" -> moverToken(mesa, j, a);
            case "token.remover" -> {
                Acoes.exigirMestre(j);
                removerToken(mesa, token(mesa, a));
            }
            case "token.ocultar" -> {
                Acoes.exigirMestre(j);
                Token t = token(mesa, a);
                t.oculto = Json.logico(a, "oculto", !t.oculto);
            }
            case "npc.dano" -> {
                Acoes.exigirMestre(j);
                Npc n = mesa.npcs.get(Json.texto(a, "npcId", ""));
                if (n == null) {
                    throw new AcaoNegada("NPC inexistente");
                }
                boolean jaCaido = n.caido;
                n.receberDano(Acoes.faixa(Json.inteiro(a, "bruto", 0), 0, 100));
                if (n.caido && !jaCaido) {
                    mesa.sistema("💀 " + n.nome + " caiu.");
                }
            }
            case "iniciativa.montar" -> montarIniciativa(mesa, j, dados, c);
            case "iniciativa.avancar" -> avancarIniciativa(mesa, j, c);
            case "iniciativa.limpar" -> {
                Acoes.exigirMestre(j);
                mesa.iniciativa.limpar();
                mesa.sistema("⚔ Fim do combate.");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void adicionar(Mesa mesa, Mapa m) {
        mesa.mapas.put(m.id, m);
        if (mesa.mapaAtivo == null) {
            mesa.mapaAtivo = m.id;
        }
    }

    private static Mapa mapa(Mesa mesa, Map<String, Object> a) {
        Mapa m = mesa.mapas.get(Json.texto(a, "mapaId", ""));
        if (m == null) {
            throw new AcaoNegada("Mapa inexistente");
        }
        return m;
    }

    private static Token token(Mesa mesa, Map<String, Object> a) {
        Token t = mesa.tokens.get(Json.texto(a, "tokenId", ""));
        if (t == null) {
            throw new AcaoNegada("Token inexistente");
        }
        return t;
    }

    /** Lê [[x, y, ...], ...] com pelo menos {@code minimo} números por casa. */
    private static List<int[]> casas(Map<String, Object> a, int minimo) {
        List<int[]> r = new ArrayList<>();
        for (Object o : Json.lista(a, "celulas")) {
            if (r.size() >= LIMITE_CASAS || !(o instanceof List<?> l) || l.size() < minimo) {
                continue;
            }
            int[] v = new int[Math.min(l.size(), 4)];
            for (int k = 0; k < v.length; k++) {
                v[k] = l.get(k) instanceof Number n ? n.intValue() : -1;
            }
            r.add(v);
        }
        return r;
    }

    /** O jogador só mexe no token da própria ficha; o mestre mexe em todos. */
    private static boolean dono(Mesa mesa, Jogador j, Token t) {
        if (j.mestre()) {
            return true;
        }
        if (!t.ehPc()) {
            return false;
        }
        Ficha f = mesa.fichas.get(t.refId);
        return f != null && f.donoId.equals(j.id());
    }

    private static void criarToken(Mesa mesa, Jogador j, Map<String, Object> a, Catalogo c) {
        Mapa m = mapa(mesa, a);
        int x = Json.inteiro(a, "x", 0), y = Json.inteiro(a, "y", 0);
        if (!m.dentro(x, y)) {
            throw new AcaoNegada("Fora do mapa");
        }
        Token t = new Token();
        t.mapaId = m.id;
        t.x = x;
        t.y = y;
        String ref = Json.texto(a, "refId", "");
        if ("npc".equals(Json.texto(a, "tipoToken", "pc"))) {
            Acoes.exigirMestre(j);
            Ameaca am = c.ameacas.get(ref);
            if (am == null) {
                throw new AcaoNegada("Ameaça desconhecida");
            }
            Npc n = Npc.de(am);
            long iguais = mesa.npcs.values().stream().filter(o -> o.ameacaId.equals(am.id())).count();
            if (iguais > 0) {
                n.nome = am.nome() + " " + (iguais + 1);
            }
            mesa.npcs.put(n.id, n);
            t.tipo = "npc";
            t.refId = n.id;
            t.nome = n.nome;
            t.cor = "#e0483a";
            String r = cromo.regras.Retratos.daFaccao(am.faccao());
            t.retrato = r == null ? "" : r;
            t.oculto = Json.logico(a, "oculto", false);
        } else {
            Ficha f = mesa.fichas.get(ref);
            if (f == null) {
                throw new AcaoNegada("Ficha inexistente");
            }
            if (!j.mestre() && !f.donoId.equals(j.id())) {
                throw new AcaoNegada("Você só põe no mapa o seu personagem");
            }
            for (Token o : mesa.tokens.values()) {
                if (o.ehPc() && o.refId.equals(f.id) && o.mapaId.equals(m.id)) {
                    throw new AcaoNegada("Esse personagem já está no mapa");
                }
            }
            t.refId = f.id;
            t.nome = f.nome;
            Jogador dono = mesa.jogadores.get(f.donoId);
            t.cor = dono != null && dono.mestre() ? "#f0ad2e" : "#e6e1d6";
            t.retrato = cromo.regras.Retratos.daFicha(f);
        }
        mesa.tokens.put(t.id, t);
    }

    private static void moverToken(Mesa mesa, Jogador j, Map<String, Object> a) {
        Token t = token(mesa, a);
        if (!dono(mesa, j, t)) {
            throw new AcaoNegada("Esse token não é seu");
        }
        Mapa m = mesa.mapas.get(t.mapaId);
        int x = Json.inteiro(a, "x", -1), y = Json.inteiro(a, "y", -1);
        if (m == null || !m.dentro(x, y)) {
            throw new AcaoNegada("Fora do mapa");
        }
        if (!j.mestre() && m.bloqueia(x, y)) {
            throw new AcaoNegada("Caminho bloqueado");
        }
        t.x = x;
        t.y = y;
    }

    private static void alternarPorta(Mesa mesa, Jogador j, Map<String, Object> a) {
        Mapa m = mapa(mesa, a);
        int x = Json.inteiro(a, "x", -1), y = Json.inteiro(a, "y", -1);
        int cel = m.celula(x, y);
        if (!m.dentro(x, y) || (cel != Mapa.PORTA_FECHADA && cel != Mapa.PORTA_ABERTA)) {
            throw new AcaoNegada("Aqui não há porta");
        }
        if (!j.mestre()) {
            boolean perto = mesa.tokens.values().stream().anyMatch(t -> t.mapaId.equals(m.id) && dono(mesa, j, t)
                    && Math.max(Math.abs(t.x - x), Math.abs(t.y - y)) <= 1);
            if (!perto) {
                throw new AcaoNegada("Chegue perto da porta primeiro");
            }
        }
        m.celulas[y * m.largura + x] = cel == Mapa.PORTA_FECHADA ? Mapa.PORTA_ABERTA : Mapa.PORTA_FECHADA;
    }

    private static void removerToken(Mesa mesa, Token t) {
        mesa.tokens.remove(t.id);
        if (!t.ehPc()) {
            mesa.npcs.remove(t.refId);
        }
        mesa.iniciativa.remover(t.id);
    }

    private static void montarIniciativa(Mesa mesa, Jogador j, Dados dados, Catalogo c) {
        Acoes.exigirMestre(j);
        if (mesa.mapaAtivo == null) {
            throw new AcaoNegada("Abra um mapa antes do combate");
        }
        record Lugar(Token t, int reflexos, int frieza, int d6) {
        }
        List<Lugar> lugares = new ArrayList<>();
        for (Token t : mesa.tokens.values()) {
            if (!t.mapaId.equals(mesa.mapaAtivo)) {
                continue;
            }
            int[] rf = reflexosEFrieza(mesa, t, c);
            if (rf != null) {
                lugares.add(new Lugar(t, rf[0], rf[1], dados.d6()));
            }
        }
        if (lugares.isEmpty()) {
            throw new AcaoNegada("Não há ninguém no mapa");
        }
        lugares.sort(Comparator.comparingInt(Lugar::reflexos).thenComparingInt(Lugar::frieza)
                .thenComparingInt(Lugar::d6).reversed());
        Iniciativa ini = mesa.iniciativa;
        ini.limpar();
        for (Lugar l : lugares) {
            ini.ordem.add(l.t().id);
        }
        ini.rodada = 1;
        List<String> nomes = new ArrayList<>();
        for (Lugar l : lugares) {
            nomes.add(l.t().oculto ? "?" : nome(mesa, l.t()));
        }
        mesa.sistema("⚔ Combate! Ordem: " + String.join(", ", nomes) + ".");
        comecarVez(mesa, c);
    }

    /** {reflexos, frieza} do token, ou null se é um NPC caído ou não tem ficha. */
    private static int[] reflexosEFrieza(Mesa mesa, Token t, Catalogo c) {
        if (t.ehPc()) {
            Ficha f = mesa.fichas.get(t.refId);
            return f == null || f.morto ? null : new int[] {f.atributo(Atributo.REFLEXOS), f.atributo(Atributo.FRIEZA)};
        }
        Npc n = mesa.npcs.get(t.refId);
        if (n == null || n.caido) {
            return null;
        }
        Ameaca am = c.ameacas.get(n.ameacaId);
        return am == null ? new int[] {1, 1} : new int[] {am.reflexos(), am.frieza()};
    }

    private static void avancarIniciativa(Mesa mesa, Jogador j, Catalogo c) {
        Iniciativa ini = mesa.iniciativa;
        if (ini.ordem.isEmpty()) {
            throw new AcaoNegada("Não há combate");
        }
        if (!j.mestre()) {
            Token daVez = mesa.tokens.get(ini.daVez());
            if (daVez == null || !dono(mesa, j, daVez)) {
                throw new AcaoNegada("Não é a sua vez");
            }
        }
        ini.indice++;
        if (ini.indice >= ini.ordem.size()) {
            ini.indice = 0;
            ini.rodada++;
            contarRelogios(mesa);
        }
        comecarVez(mesa, c);
    }

    /** No começo da vez de um personagem: a RAM volta e quem está Morrendo é lembrado. */
    private static void comecarVez(Mesa mesa, Catalogo c) {
        Token t = mesa.tokens.get(mesa.iniciativa.daVez());
        if (t == null || !t.ehPc()) {
            return;
        }
        Ficha f = mesa.fichas.get(t.refId);
        if (f == null) {
            return;
        }
        Netrunning.recuperar(f, c);
        if (f.turnosMorrendo > 0 && !f.morto) {
            mesa.sistema("⚠ " + f.nome + " precisa rolar Morrendo.");
        }
    }

    /** Relógios em contagem regressiva perdem 1 a cada rodada. */
    private static void contarRelogios(Mesa mesa) {
        for (Relogio r : mesa.relogios.values()) {
            if (r.contagemPorTurno > 0) {
                r.contagemPorTurno--;
                r.avancar(1);
                if (r.contagemPorTurno == 0) {
                    r.preenchidos = r.segmentos;
                    mesa.sistema(r.aoZerar.isBlank() ? "⏰ " + r.nome + ": chegou a hora." : r.aoZerar);
                }
            }
        }
    }

    private static String nome(Mesa mesa, Token t) {
        if (t.ehPc()) {
            Ficha f = mesa.fichas.get(t.refId);
            return f == null ? t.nome : f.nome;
        }
        Npc n = mesa.npcs.get(t.refId);
        return n == null ? t.nome : n.nome;
    }

}
