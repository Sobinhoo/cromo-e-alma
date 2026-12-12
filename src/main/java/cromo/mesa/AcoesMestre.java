package cromo.mesa;

import cromo.json.Json;
import cromo.regras.Catalogo;
import cromo.regras.Dados;
import cromo.regras.Ficha;
import cromo.regras.TraumaTeam;
import java.util.OptionalInt;
import java.util.Map;

/** Ferramentas do mestre: shards, gigs, braindance, relógios, Trauma Team, Calor e Cred. */
final class AcoesMestre {
    private AcoesMestre() {
    }

    /** Devolve false se o tipo não é uma destas ações. */
    static boolean executar(Mesa mesa, Jogador j, String tipo, Map<String, Object> a, Dados dados, Catalogo c) {
        switch (tipo) {
            case "shard.criar" -> {
                Acoes.exigirMestre(j);
                Shard s = new Shard();
                s.titulo = Mesa.limitar(Json.texto(a, "titulo", "Shard").strip(), 80);
                s.texto = Mesa.limitar(Json.texto(a, "texto", ""), 20000);
                mesa.shards.put(s.id, s);
            }
            case "shard.entregar" -> {
                Acoes.exigirMestre(j);
                Shard s = mesa.shards.get(Json.texto(a, "shardId", ""));
                if (s == null) {
                    throw new AcaoNegada("Shard inexistente");
                }
                MensagemChat aviso = MensagemChat.sistema("📨 Chegou um shard para você: \"" + s.titulo + "\". Veja na aba Shards.");
                for (Object o : Json.lista(a, "jogadorIds")) {
                    String id = String.valueOf(o);
                    if (mesa.jogadores.containsKey(id) && !s.destinatarios.contains(id)) {
                        s.destinatarios.add(id);
                        aviso.destinatarios.add(id);
                    }
                }
                if (!aviso.destinatarios.isEmpty()) {
                    mesa.publicar(aviso);
                }
            }
            case "shard.remover" -> {
                Acoes.exigirMestre(j);
                mesa.shards.remove(Json.texto(a, "shardId", ""));
            }
            case "gig.gerar" -> {
                Acoes.exigirMestre(j);
                Map<String, Object> g = GeradorGig.gerar(dados, c.gigs, Json.texto(a, "distrito", ""), mesa.credGrupo);
                MensagemChat m = new MensagemChat();
                m.autorId = j.id();
                m.autorNome = j.nome();
                m.tipo = "gig";
                m.secreta = true;
                m.texto = GeradorGig.texto(g);
                mesa.publicar(m);
            }
            case "bd.criar" -> {
                Acoes.exigirMestre(j);
                CenaBD cena = CenaBD.deMapa(Map.of("titulo", Json.texto(a, "titulo", "Braindance"),
                        "descricao", Json.texto(a, "descricao", ""), "camadas", Json.mapa(a, "camadas")));
                cena.camadas.keySet().removeIf(k -> !CenaBD.CAMADAS.contains(k));
                mesa.cenas.put(cena.id, cena);
            }
            case "bd.remover" -> {
                Acoes.exigirMestre(j);
                mesa.cenas.remove(Json.texto(a, "cenaId", ""));
            }
            case "relogio.criar" -> {
                Acoes.exigirMestre(j);
                Relogio r = Relogio.novo(Json.texto(a, "nome", "Relógio"), Json.inteiro(a, "segmentos", 6),
                        Json.logico(a, "oculto", false));
                mesa.relogios.put(r.id, r);
            }
            case "relogio.avancar" -> {
                Acoes.exigirMestre(j);
                Relogio r = mesa.relogios.get(Json.texto(a, "relogioId", ""));
                if (r == null) {
                    throw new AcaoNegada("Relógio inexistente");
                }
                if (r.avancar(Acoes.faixa(Json.inteiro(a, "n", 1), -12, 12)) && !r.oculto) {
                    mesa.sistema("⏰ " + r.nome + " encheu.");
                }
            }
            case "relogio.ocultar" -> {
                Acoes.exigirMestre(j);
                Relogio r = mesa.relogios.get(Json.texto(a, "relogioId", ""));
                if (r != null) {
                    r.oculto = Json.logico(a, "oculto", !r.oculto);
                }
            }
            case "relogio.remover" -> {
                Acoes.exigirMestre(j);
                mesa.relogios.remove(Json.texto(a, "relogioId", ""));
            }
            case "trauma.chamar" -> chamarTrauma(mesa, j, a, dados);
            case "calor.definir" -> {
                Acoes.exigirMestre(j);
                mesa.calor = Acoes.faixa(Json.inteiro(a, "valor", 0), 0, 5);
            }
            case "cred.definir" -> {
                Acoes.exigirMestre(j);
                mesa.credGrupo = Acoes.faixa(Json.inteiro(a, "valor", 0), 0, 10);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void chamarTrauma(Mesa mesa, Jogador j, Map<String, Object> a, Dados dados) {
        Ficha f = Acoes.ficha(mesa, j, a);
        if (f.planoTrauma == null || f.planoTrauma.isBlank()) {
            throw new AcaoNegada(f.nome + " não tem plano da Trauma Team");
        }
        String local = Json.texto(a, "local", "");
        OptionalInt turnos = TraumaTeam.chegada(dados, f.planoTrauma, local);
        if (turnos.isEmpty()) {
            mesa.sistema("📵 A Trauma Team não entra aqui (" + (local.isBlank() ? "local sem cobertura" : local) + ").");
            return;
        }
        int t = Math.max(1, turnos.getAsInt());
        Relogio r = Relogio.novo("Trauma Team: " + f.nome, Math.max(2, t), false);
        r.preenchidos = r.segmentos - t;
        r.contagemPorTurno = t;
        r.aoZerar = "🚑 Trauma Team chegou para atender " + f.nome + ".";
        mesa.relogios.put(r.id, r);
        mesa.sistema("🚑 Trauma Team (" + f.planoTrauma + ") a caminho de " + f.nome + ": chega em " + t
                + (t == 1 ? " turno." : " turnos."));
    }
}
