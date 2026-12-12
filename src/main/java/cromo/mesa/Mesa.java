package cromo.mesa;

import cromo.json.Json;
import cromo.regras.Ficha;
import cromo.regras.ResultadoRolagem;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Todo o estado de uma mesa de jogo. Só é alterada por {@link Acoes} dentro de synchronized(mesa). */
public final class Mesa {
    public static final int LIMITE_CHAT = 300;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    public String codigo;
    public String nome;
    public String senhaHash = "";
    public String sal = "";
    public final Map<String, Jogador> jogadores = new LinkedHashMap<>();
    public final Map<String, Ficha> fichas = new LinkedHashMap<>();
    public final List<MensagemChat> chat = new ArrayList<>();
    public final Map<String, Relogio> relogios = new LinkedHashMap<>();
    public final Map<String, CenaBD> cenas = new LinkedHashMap<>();
    public final Map<String, Mapa> mapas = new LinkedHashMap<>();
    public final Map<String, Shard> shards = new LinkedHashMap<>();
    /** Mapa que todos veem; null = nenhum. */
    public String mapaAtivo;
    public final Map<String, Token> tokens = new LinkedHashMap<>();
    public final Map<String, Npc> npcs = new LinkedHashMap<>();
    public Iniciativa iniciativa = new Iniciativa();
    public int calor;
    public int credGrupo;
    public long versao;

    /** Última rolagem de cada jogador (para a Adrenalina); não é salva. */
    public record UltimaRolagem(String fichaId, ResultadoRolagem resultado, boolean secreta) {
    }

    public final Map<String, UltimaRolagem> ultimasRolagens = new HashMap<>();

    public Mesa(String codigo, String nome, String senhaMestre) {
        this.codigo = codigo;
        this.nome = nome == null || nome.isBlank() ? "Mesa sem nome" : limitar(nome.strip(), 60);
        byte[] s = new byte[16];
        ALEATORIO.nextBytes(s);
        this.sal = HexFormat.of().formatHex(s);
        this.senhaHash = hash(sal, senhaMestre == null ? "" : senhaMestre);
    }

    private Mesa() {
    }

    static String hash(String sal, String senha) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest((sal + senha).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean verificarSenha(String senha) {
        if (senha == null || senha.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(hash(sal, senha).getBytes(StandardCharsets.UTF_8),
                senhaHash.getBytes(StandardCharsets.UTF_8));
    }

    /** Entra ou volta: um token conhecido devolve o mesmo jogador; a senha certa faz a pessoa mestre. */
    public synchronized Jogador entrar(String nomeJogador, String token, String senha) {
        boolean ehMestre = verificarSenha(senha);
        if (token != null && !token.isBlank()) {
            for (Jogador j : jogadores.values()) {
                if (j.token().equals(token)) {
                    if (ehMestre && !j.mestre()) {
                        Jogador promovido = new Jogador(j.id(), j.nome(), j.token(), true);
                        jogadores.put(j.id(), promovido);
                        return promovido;
                    }
                    return j;
                }
            }
        }
        String n = nomeJogador == null || nomeJogador.isBlank() ? "Anônimo" : limitar(nomeJogador.strip(), 40);
        Jogador j = new Jogador(UUID.randomUUID().toString(), n, UUID.randomUUID().toString(), ehMestre);
        jogadores.put(j.id(), j);
        return j;
    }

    public Jogador porToken(String token) {
        if (token == null) {
            return null;
        }
        for (Jogador j : jogadores.values()) {
            if (j.token().equals(token)) {
                return j;
            }
        }
        return null;
    }

    public void publicar(MensagemChat m) {
        chat.add(m);
        while (chat.size() > LIMITE_CHAT) {
            chat.remove(0);
        }
    }

    public void sistema(String texto) {
        publicar(MensagemChat.sistema(texto));
    }

    private static List<Object> lista(List<Map<String, Object>> itens) {
        return new ArrayList<>(itens);
    }

    static String limitar(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codigo", codigo);
        m.put("nome", nome);
        m.put("senhaHash", senhaHash);
        m.put("sal", sal);
        List<Object> js = new ArrayList<>();
        for (Jogador j : jogadores.values()) {
            js.add(j.paraMapa());
        }
        m.put("jogadores", js);
        List<Object> fs = new ArrayList<>();
        for (Ficha f : fichas.values()) {
            fs.add(f.paraMapa());
        }
        m.put("fichas", fs);
        List<Object> cs = new ArrayList<>();
        for (MensagemChat c : chat) {
            cs.add(c.paraMapa());
        }
        m.put("chat", cs);
        List<Object> rs = new ArrayList<>();
        for (Relogio r : relogios.values()) {
            rs.add(r.paraMapa());
        }
        m.put("relogios", rs);
        List<Object> bds = new ArrayList<>();
        for (CenaBD c : cenas.values()) {
            bds.add(c.paraMapa());
        }
        m.put("cenas", bds);
        m.put("mapas", lista(mapas.values().stream().map(Mapa::paraMapa).toList()));
        m.put("mapaAtivo", mapaAtivo == null ? "" : mapaAtivo);
        m.put("tokens", lista(tokens.values().stream().map(Token::paraMapa).toList()));
        m.put("npcs", lista(npcs.values().stream().map(Npc::paraMapa).toList()));
        m.put("iniciativa", iniciativa.paraMapa());
        m.put("shards", lista(shards.values().stream().map(Shard::paraMapa).toList()));
        m.put("calor", calor);
        m.put("credGrupo", credGrupo);
        m.put("versao", versao);
        return m;
    }

    public static Mesa deMapa(Map<String, Object> m) {
        Mesa me = new Mesa();
        me.codigo = Json.texto(m, "codigo", "");
        me.nome = Json.texto(m, "nome", "");
        me.senhaHash = Json.texto(m, "senhaHash", "");
        me.sal = Json.texto(m, "sal", "");
        for (Object o : Json.lista(m, "jogadores")) {
            Jogador j = Jogador.deMapa(Json.comoMapa(o));
            me.jogadores.put(j.id(), j);
        }
        for (Object o : Json.lista(m, "fichas")) {
            Ficha f = Ficha.deMapa(Json.comoMapa(o));
            me.fichas.put(f.id, f);
        }
        for (Object o : Json.lista(m, "chat")) {
            me.chat.add(MensagemChat.deMapa(Json.comoMapa(o)));
        }
        for (Object o : Json.lista(m, "relogios")) {
            Relogio r = Relogio.deMapa(Json.comoMapa(o));
            me.relogios.put(r.id, r);
        }
        for (Object o : Json.lista(m, "cenas")) {
            CenaBD c = CenaBD.deMapa(Json.comoMapa(o));
            me.cenas.put(c.id, c);
        }
        for (Object o : Json.lista(m, "mapas")) {
            Mapa mp = Mapa.deMapa(Json.comoMapa(o));
            me.mapas.put(mp.id, mp);
        }
        String ativo = Json.texto(m, "mapaAtivo", "");
        me.mapaAtivo = me.mapas.containsKey(ativo) ? ativo : null;
        for (Object o : Json.lista(m, "tokens")) {
            Token t = Token.deMapa(Json.comoMapa(o));
            me.tokens.put(t.id, t);
        }
        for (Object o : Json.lista(m, "npcs")) {
            Npc n = Npc.deMapa(Json.comoMapa(o));
            me.npcs.put(n.id, n);
        }
        me.iniciativa = Iniciativa.deMapa(m.get("iniciativa") instanceof Map<?, ?> ? Json.comoMapa(m.get("iniciativa")) : null);
        for (Object o : Json.lista(m, "shards")) {
            Shard s = Shard.deMapa(Json.comoMapa(o));
            me.shards.put(s.id, s);
        }
        me.calor = Json.inteiro(m, "calor", 0);
        me.credGrupo = Json.inteiro(m, "credGrupo", 0);
        Object v = m.get("versao");
        me.versao = v instanceof Number n ? n.longValue() : 0;
        return me;
    }
}
