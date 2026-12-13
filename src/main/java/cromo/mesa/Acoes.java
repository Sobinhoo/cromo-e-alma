package cromo.mesa;

import cromo.json.Json;
import cromo.regras.Catalogo;
import cromo.regras.Ciberpsique;
import cromo.regras.Ciberware;
import cromo.regras.Combate;
import cromo.regras.Criacao;
import cromo.regras.Dados;
import cromo.regras.Derivados;
import cromo.regras.Braindance;
import cromo.regras.Ficha;
import cromo.regras.Netrunning;
import cromo.regras.Pericia;
import cromo.regras.PedidoRolagem;
import cromo.regras.Progressao;
import cromo.regras.ResultadoRolagem;
import cromo.regras.Rolagem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Aplica as ações que chegam dos navegadores. É o único lugar que muda uma {@link Mesa}. */
public final class Acoes {
    private Acoes() {
    }

    public static void aplicar(Mesa mesa, String jogadorId, Map<String, Object> acao, Dados dados, Catalogo c) {
        synchronized (mesa) {
            Jogador j = mesa.jogadores.get(jogadorId);
            if (j == null) {
                throw new AcaoNegada("Jogador desconhecido nesta mesa");
            }
            String tipo = Json.texto(acao, "tipo", "");
            try {
                executar(mesa, j, tipo, acao == null ? Map.of() : acao, dados, c);
            } catch (IllegalStateException | IllegalArgumentException e) {
                throw new AcaoNegada(e.getMessage());
            }
            mesa.versao++;
        }
    }

    private static void executar(Mesa mesa, Jogador j, String tipo, Map<String, Object> a, Dados dados, Catalogo c) {
        switch (tipo) {
            case "chat" -> chat(mesa, j, a, dados);
            case "rolar" -> {
                Ficha f = a.containsKey("fichaId") ? ficha(mesa, j, a) : null;
                PedidoRolagem p = new PedidoRolagem(rotulo(a, "Rolagem"), Json.inteiro(a, "pool", 1),
                        Json.inteiro(a, "cromo", 0), faixa(Json.inteiro(a, "dificuldade", 0), 0, 6));
                rolarEPublicar(mesa, j, f, p, Json.logico(a, "secreta", false), dados, c);
            }
            case "ficha.criar" -> {
                if (!j.mestre()) {
                    for (Ficha f : mesa.fichas.values()) {
                        if (f.donoId.equals(j.id())) {
                            throw new AcaoNegada("Você já tem uma ficha");
                        }
                    }
                }
                Ficha f = new Ficha();
                f.id = UUID.randomUUID().toString().substring(0, 8);
                f.donoId = j.id();
                f.nome = j.mestre() ? "Novo NPC" : j.nome();
                mesa.fichas.put(f.id, f);
            }
            case "ficha.atualizar" -> {
                Ficha f = ficha(mesa, j, a);
                Map<String, Object> dadosFicha = new LinkedHashMap<>(Json.mapa(a, "ficha"));
                dadosFicha.remove("id");
                dadosFicha.remove("donoId");
                if (!j.mestre()) {
                    dadosFicha.remove("reputacao");
                }
                f.atualizarDe(dadosFicha);
                f.limitar();
                atualizarRetratos(mesa, f);
                if (dadosFicha.containsKey("quickhacks")) {
                    List<String> valem = Derivados.calcular(f, c).quickhacksCarregados();
                    f.quickhacks.clear();
                    f.quickhacks.addAll(valem);
                }
            }
            case "ficha.remover" -> {
                Ficha f = ficha(mesa, j, a);
                if (!j.mestre()) {
                    throw new AcaoNegada("Só o mestre remove fichas");
                }
                mesa.fichas.remove(f.id);
            }
            case "ficha.transferir" -> {
                if (!j.mestre()) {
                    throw new AcaoNegada("Só o mestre passa fichas de um jogador para outro");
                }
                Ficha f = ficha(mesa, j, a);
                Jogador destino = mesa.jogadores.get(Json.texto(a, "jogadorId", ""));
                if (destino == null) {
                    throw new AcaoNegada("Jogador desconhecido");
                }
                if (!destino.mestre()) {
                    for (Ficha outra : mesa.fichas.values()) {
                        if (outra != f && outra.donoId.equals(destino.id())) {
                            throw new AcaoNegada(destino.nome() + " já tem uma ficha");
                        }
                    }
                }
                f.donoId = destino.id();
            }
            case "ficha.arquetipo" -> {
                Ficha f = ficha(mesa, j, a);
                Catalogo.Arquetipo arq = c.arquetipos.get(Json.texto(a, "arquetipoId", ""));
                if (arq == null) {
                    throw new AcaoNegada("Arquétipo desconhecido");
                }
                Criacao.aplicarArquetipo(f, arq);
                atualizarRetratos(mesa, f);
                f.ramAtual = Derivados.calcular(f, c).ramMax();
            }
            case "ficha.implante" -> {
                Ficha f = ficha(mesa, j, a);
                String id = Json.texto(a, "implanteId", "");
                if (Json.logico(a, "instalar", true)) {
                    Optional<String> motivo = Ciberware.motivoBloqueio(f, c, id);
                    if (motivo.isPresent()) {
                        throw new AcaoNegada(motivo.get());
                    }
                    f.implantes.add(id);
                } else if (!f.implantes.remove(id)) {
                    throw new AcaoNegada("Implante não está instalado");
                }
                Derivados d = Derivados.calcular(f, c);
                f.ramAtual = Math.min(f.ramAtual, d.ramMax());
            }
            case "rolar.pericia" -> {
                Ficha f = ficha(mesa, j, a);
                Pericia p = Pericia.de(Json.texto(a, "pericia", ""));
                if (p == null) {
                    throw new AcaoNegada("Perícia desconhecida");
                }
                Derivados d = Derivados.calcular(f, c);
                PedidoRolagem pedido = new PedidoRolagem(f.nome + ": " + p.nome(), d.pools().get(p),
                        d.cromo().getOrDefault(p, 0), faixa(Json.inteiro(a, "dificuldade", 0), 0, 6));
                rolarEPublicar(mesa, j, f, pedido, Json.logico(a, "secreta", false), dados, c);
            }
            case "rolar.arma" -> {
                Ficha f = ficha(mesa, j, a);
                String armaId = Json.texto(a, "armaId", "");
                Derivados d = Derivados.calcular(f, c);
                Catalogo.Arma arma = c.armas.get(armaId);
                if (arma == null || !d.poolsArmas().containsKey(armaId)) {
                    throw new AcaoNegada("Arma não está na ficha");
                }
                PedidoRolagem pedido = new PedidoRolagem(f.nome + ": " + arma.nome(), d.poolsArmas().get(armaId),
                        d.cromoArmas().getOrDefault(armaId, 0), faixa(Json.inteiro(a, "dificuldade", 1), 0, 12));
                ResultadoRolagem r = rolarEPublicar(mesa, j, f, pedido, Json.logico(a, "secreta", false), dados, c);
                if (r.sucesso()) {
                    int bruto = Combate.danoBruto(arma, f, r.margem());
                    String ign = arma.ignoraBlindagem() > 0 ? " (ignora " + arma.ignoraBlindagem() + " de blindagem)" : "";
                    mesa.sistema("💥 " + f.nome + " acertou com " + arma.nome() + ": dano bruto " + bruto + ign + ".");
                }
            }
            case "dano" -> {
                Ficha f = ficha(mesa, j, a);
                int bruto = faixa(Json.inteiro(a, "bruto", 0), 0, 100);
                Combate.ResultadoDano r = Combate.aplicarDano(f, c, bruto, faixa(Json.inteiro(a, "ignoraBlindagem", 0), 0, 20));
                StringBuilder sb = new StringBuilder();
                sb.append("🩸 ").append(f.nome).append(" recebeu ").append(r.danoFinal()).append(" de dano");
                if (r.absorvido() > 0) {
                    sb.append(" (a blindagem segurou ").append(r.absorvido()).append(")");
                }
                sb.append(". Agora: ").append(r.nivelDepois().nome()).append(".");
                mesa.sistema(sb.toString());
                if (r.morreu()) {
                    mesa.sistema("☠ " + f.nome + " morreu.");
                } else if (r.entrouMorrendo()) {
                    mesa.sistema("⚠ " + f.nome + " está Morrendo. Role o teste de Morrendo a cada turno.");
                }
            }
            case "morrendo.testar" -> {
                Ficha f = ficha(mesa, j, a);
                if (f.morto || f.turnosMorrendo <= 0) {
                    throw new AcaoNegada("Este personagem não está morrendo");
                }
                ResultadoRolagem r = Combate.testeMorrendo(dados, f);
                publicarRolagem(mesa, j, f, r, false);
                mesa.sistema(r.sucesso() ? "❤ " + f.nome + " resiste mais um turno."
                        : "☠ " + f.nome + " morreu.");
            }
            case "estabilizar" -> {
                Ficha f = ficha(mesa, j, a);
                Combate.estabilizar(f);
                mesa.sistema("✚ " + f.nome + " foi estabilizado.");
            }
            case "ruido" -> {
                Ficha f = ficha(mesa, j, a);
                aplicarRuido(mesa, f, faixa(Json.inteiro(a, "n", 0), -10, 10), c);
            }
            case "surto.resolver" -> {
                Ficha f = ficha(mesa, j, a);
                Ciberpsique.resolverSurto(f, Json.texto(a, "cicatriz", ""));
                mesa.sistema(f.nome + " volta a si. Nova cicatriz: " + f.cicatrizes.get(f.cicatrizes.size() - 1) + ".");
            }
            case "ancora.visitar" -> {
                Ficha f = ficha(mesa, j, a);
                int i = Json.inteiro(a, "indice", -1);
                Ciberpsique.visitar(f, c, i);
                mesa.sistema("🕯 " + f.nome + " passou um tempo com " + f.ancoras.get(i).nome + ".");
            }
            case "ancora.lembrar" -> {
                Ficha f = ficha(mesa, j, a);
                int i = Json.inteiro(a, "indice", -1);
                Ciberpsique.lembrar(f, c, i);
                avisarLembranca(mesa, f, i);
            }
            case "adrenalina" -> adrenalina(mesa, j, a, dados, c);
            case "hack", "brecha" -> hack(mesa, j, tipo, a, dados, c);
            case "bd.rolar" -> {
                Ficha f = ficha(mesa, j, a);
                CenaBD cena = mesa.cenas.get(Json.texto(a, "cenaId", ""));
                if (cena == null) {
                    throw new AcaoNegada("Cena de braindance não encontrada");
                }
                String camada = Json.texto(a, "camada", "");
                if (!CenaBD.CAMADAS.contains(camada)) {
                    throw new AcaoNegada("Camada desconhecida");
                }
                Derivados d = Derivados.calcular(f, c);
                PedidoRolagem pedido = new PedidoRolagem(f.nome + ": Braindance (" + camada + ")",
                        d.pools().get(Pericia.INVESTIGACAO), d.cromo().getOrDefault(Pericia.INVESTIGACAO, 0), 0);
                ResultadoRolagem r = rolarEPublicar(mesa, j, f, pedido, false, dados, c);
                List<String> novas = Braindance.revelar(cena, camada, r.acertos());
                mesa.sistema(novas.isEmpty() ? "🎞 Nada de novo na camada " + camada + "."
                        : "🎞 Pistas em " + camada + ": " + String.join(" | ", novas));
            }
            case "xp.comprar" -> {
                Ficha f = ficha(mesa, j, a);
                Progressao.comprar(f, c, Json.texto(a, "tipo", ""), Json.texto(a, "alvo", ""));
            }
            case "sessao.nova" -> {
                exigirMestre(j);
                for (Ficha f : mesa.fichas.values()) {
                    Ciberpsique.novaSessao(f);
                    f.ramAtual = Derivados.calcular(f, c).ramMax();
                    f.reducaoBrecha = 0;
                }
                mesa.sistema("▶ Nova sessão: Adrenalina e RAM renovadas.");
            }
            default -> {
                if (!AcoesMapa.executar(mesa, j, tipo, a, dados, c) && !AcoesMestre.executar(mesa, j, tipo, a, dados, c)) {
                    throw new AcaoNegada("Ação desconhecida: " + tipo);
                }
            }
        }
    }

    // ------------------------------------------------------------------ partes

    private static void chat(Mesa mesa, Jogador j, Map<String, Object> a, Dados dados) {
        String texto = Json.texto(a, "texto", "").strip();
        if (texto.isEmpty()) {
            throw new AcaoNegada("Mensagem vazia");
        }
        texto = Mesa.limitar(texto, 2000);
        if (texto.startsWith("/r ") || texto.startsWith("/rs ")) {
            boolean secreta = texto.startsWith("/rs ");
            PedidoRolagem p;
            try {
                p = Rolagem.interpretarComando(texto.substring(secreta ? 4 : 3));
            } catch (IllegalArgumentException e) {
                throw new AcaoNegada("Comando de rolagem inválido. Exemplo: /r 6d6 dif 2 cromo 1");
            }
            rolarEPublicar(mesa, j, null, new PedidoRolagem(p.rotulo(), p.pool(), p.cromo(),
                    faixa(p.dificuldade(), 0, 6)), secreta, dados, null);
            return;
        }
        MensagemChat m = new MensagemChat();
        m.autorId = j.id();
        m.autorNome = j.nome();
        m.texto = texto;
        mesa.publicar(m);
    }

    private static void adrenalina(Mesa mesa, Jogador j, Map<String, Object> a, Dados dados, Catalogo c) {
        Ficha f = ficha(mesa, j, a);
        String uso = Json.texto(a, "uso", "");
        switch (uso) {
            case "rerolar" -> {
                Mesa.UltimaRolagem u = mesa.ultimasRolagens.get(j.id());
                if (u == null || !f.id.equals(u.fichaId())) {
                    throw new AcaoNegada("Não há rolagem desta ficha para rerrolar");
                }
                Ciberpsique.gastarAdrenalina(f, c);
                ResultadoRolagem nova = Rolagem.rerolar(dados, u.resultado());
                publicarRolagem(mesa, j, f, nova, u.secreta());
                mesa.ultimasRolagens.remove(j.id());
                if (nova.ruidoGerado() > 0) {
                    aplicarRuido(mesa, f, nova.ruidoGerado(), c);
                }
            }
            case "reduzir" -> {
                if (f.ultimoDano <= 0 || f.morto) {
                    throw new AcaoNegada("Não há dano recente para reduzir");
                }
                Ciberpsique.gastarAdrenalina(f, c);
                int reduz = Math.min(2, f.ultimoDano);
                f.ferimentos = Math.max(0, f.ferimentos - reduz);
                f.ultimoDano -= reduz;
                Derivados d = Derivados.calcular(f, c);
                if (d.nivel() != cromo.regras.NivelFerimento.MORRENDO) {
                    f.turnosMorrendo = 0;
                }
                mesa.sistema("⚡ " + f.nome + " usou Adrenalina e ignorou " + reduz + " de dano.");
            }
            default -> throw new AcaoNegada("Uso de adrenalina desconhecido");
        }
    }

    private static void hack(Mesa mesa, Jogador j, String tipo, Map<String, Object> a, Dados dados, Catalogo c) {
        Ficha f = ficha(mesa, j, a);
        if (Derivados.calcular(f, c).ramMax() <= 0) {
            throw new AcaoNegada("Sem cyberdeck instalado");
        }
        int ice = faixa(Json.inteiro(a, "ice", 1), 0, 4);
        String relogioId = Json.texto(a, "relogioId", "");
        Relogio relogio = relogioId.isEmpty() ? null : mesa.relogios.get(relogioId);
        if (!relogioId.isEmpty() && relogio == null) {
            throw new AcaoNegada("Relógio não encontrado");
        }
        Netrunning.ResultadoHack r;
        String efeito = "";
        if (tipo.equals("hack")) {
            Catalogo.Quickhack q = c.quickhacks.get(Json.texto(a, "quickhackId", ""));
            if (q == null) {
                throw new AcaoNegada("Quickhack desconhecido");
            }
            if (!Derivados.calcular(f, c).quickhacksCarregados().contains(q.id())) {
                throw new AcaoNegada(q.nome() + " não está carregado no deck (aba Netrunning)");
            }
            r = Netrunning.executar(dados, f, c, q, ice);
            efeito = r.rolagem().sucesso() ? "⌁ " + q.nome() + ": " + q.efeito() : "⌁ " + q.nome() + " falhou.";
        } else {
            r = Netrunning.brecha(dados, f, c, ice);
            efeito = "⌁ Brecha: os próximos quickhacks custam " + f.reducaoBrecha + " de RAM a menos.";
        }
        publicarRolagem(mesa, j, f, r.rolagem(), false);
        mesa.sistema(efeito);
        if (r.rolagem().ruidoGerado() > 0) {
            aplicarRuido(mesa, f, r.rolagem().ruidoGerado(), c);
        }
        if (relogio != null && relogio.avancar(r.rastroAvanco())) {
            mesa.sistema("🚨 Rastro completo: " + relogio.nome + ". O alvo sabe onde " + f.nome + " está.");
        }
    }

    private static void avisarLembranca(Mesa mesa, Ficha f, int i) {
        String nome = f.ancoras.get(i).nome;
        if (f.ancoras.get(i).perdida()) {
            mesa.sistema("💔 " + f.nome + " se agarrou à lembrança de " + nome + " até ela se apagar. Âncora perdida.");
        } else {
            mesa.sistema("🕯 " + f.nome + " se agarrou à lembrança de " + nome + ".");
        }
    }

    /** Rola, publica no chat e aplica o Ruído dos dados de cromo na ficha. */
    static ResultadoRolagem rolarEPublicar(Mesa mesa, Jogador j, Ficha f, PedidoRolagem p, boolean secreta,
            Dados dados, Catalogo c) {
        ResultadoRolagem r = Rolagem.rolar(dados, p);
        publicarRolagem(mesa, j, f, r, secreta);
        mesa.ultimasRolagens.put(j.id(), new Mesa.UltimaRolagem(f == null ? "" : f.id, r, secreta));
        if (f != null && c != null && r.ruidoGerado() > 0) {
            aplicarRuido(mesa, f, r.ruidoGerado(), c);
        }
        return r;
    }

    private static void publicarRolagem(Mesa mesa, Jogador j, Ficha f, ResultadoRolagem r, boolean secreta) {
        MensagemChat m = new MensagemChat();
        m.autorId = j.id();
        m.autorNome = j.nome();
        m.tipo = "rolagem";
        m.texto = r.rotulo();
        m.rolagem = new LinkedHashMap<>(r.paraMapa());
        if (f != null) {
            m.rolagem.put("fichaId", f.id);
        }
        m.secreta = secreta;
        mesa.publicar(m);
    }

    private static void aplicarRuido(Mesa mesa, Ficha f, int n, Catalogo c) {
        boolean surto = Ciberpsique.adicionar(f, c, n);
        if (surto) {
            mesa.sistema("⚠ SURTO: " + f.nome + " chegou a 10 de Ruído. O mestre assume por um momento; "
                    + "depois, resolva o surto e anote a cicatriz.");
        } else if (n > 0) {
            mesa.sistema("📶 " + f.nome + " ganhou " + n + " de Ruído (agora " + f.ruido + ").");
        }
    }

    static Ficha ficha(Mesa mesa, Jogador j, Map<String, Object> a) {
        Ficha f = mesa.fichas.get(Json.texto(a, "fichaId", ""));
        if (f == null) {
            throw new AcaoNegada("Ficha não encontrada");
        }
        if (!j.mestre() && !f.donoId.equals(j.id())) {
            throw new AcaoNegada("Você não pode mexer nesta ficha");
        }
        return f;
    }

    static void exigirMestre(Jogador j) {
        if (!j.mestre()) {
            throw new AcaoNegada("Só o mestre pode fazer isso");
        }
    }

    private static String rotulo(Map<String, Object> a, String padrao) {
        String r = Json.texto(a, "rotulo", padrao).strip();
        return r.isEmpty() ? padrao : Mesa.limitar(r, 80);
    }

    static int faixa(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    /** Os tokens de PC da ficha mostram o retrato dela (o escolhido ou o do arquétipo). */
    static void atualizarRetratos(Mesa mesa, Ficha f) {
        String r = cromo.regras.Retratos.daFicha(f);
        for (Token t : mesa.tokens.values()) {
            if (t.ehPc() && t.refId.equals(f.id)) {
                t.retrato = r;
            }
        }
    }
}
