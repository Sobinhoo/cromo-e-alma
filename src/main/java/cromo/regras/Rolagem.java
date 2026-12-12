package cromo.regras;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** O Pool de Rua: rola d6, 5–6 acerta; dados de cromo valem 2 no 6 e geram Ruído no 1. */
public final class Rolagem {
    public static final int POOL_MAXIMO = 30;

    private static final Pattern COMANDO = Pattern.compile(
            "^\\s*(\\d{1,4})d6(?:\\s+dif\\s+(\\d{1,2}))?(?:\\s+cromo\\s+(\\d{1,4}))?\\s*$",
            Pattern.CASE_INSENSITIVE);

    private Rolagem() {
    }

    public static ResultadoRolagem rolar(Dados dados, PedidoRolagem p) {
        int dificuldade = Math.max(0, p.dificuldade());
        List<Integer> normais = new ArrayList<>();
        List<Integer> cromo = new ArrayList<>();
        int acertos = 0;
        int ruido = 0;
        boolean desesperada = p.pool() < 1;
        if (desesperada) {
            int d = dados.d6();
            normais.add(d);
            if (d == 6) {
                acertos = 1;
            }
        } else {
            int pool = Math.min(p.pool(), POOL_MAXIMO);
            int qtdCromo = Math.max(0, Math.min(p.cromo(), pool));
            for (int i = 0; i < pool - qtdCromo; i++) {
                int d = dados.d6();
                normais.add(d);
                if (d >= 5) {
                    acertos++;
                }
            }
            for (int i = 0; i < qtdCromo; i++) {
                int d = dados.d6();
                cromo.add(d);
                if (d == 6) {
                    acertos += 2;
                } else if (d == 5) {
                    acertos++;
                } else if (d == 1) {
                    ruido++;
                }
            }
        }
        int margem = acertos - dificuldade;
        boolean complicacao = acertos == 0 && dificuldade > 0;
        return new ResultadoRolagem(p.rotulo(), List.copyOf(normais), List.copyOf(cromo), acertos, dificuldade,
                margem, margem >= 0, ruido, desesperada, complicacao);
    }

    /** Adrenalina: rola de novo só os dados que não acertaram. O Ruído conta só os dados de cromo novos. */
    public static ResultadoRolagem rerolar(Dados dados, ResultadoRolagem r) {
        List<Integer> normais = new ArrayList<>();
        List<Integer> cromo = new ArrayList<>();
        int acertos = 0;
        int ruido = 0;
        if (r.desesperada()) {
            int d = r.normais().isEmpty() || r.normais().get(0) != 6 ? dados.d6() : 6;
            normais.add(d);
            acertos = d == 6 ? 1 : 0;
        } else {
            for (int d : r.normais()) {
                int v = d >= 5 ? d : dados.d6();
                normais.add(v);
                if (v >= 5) {
                    acertos++;
                }
            }
            for (int d : r.cromo()) {
                boolean novo = d < 5;
                int v = novo ? dados.d6() : d;
                cromo.add(v);
                if (v == 6) {
                    acertos += 2;
                } else if (v == 5) {
                    acertos++;
                } else if (v == 1 && novo) {
                    ruido++;
                }
            }
        }
        int margem = acertos - r.dificuldade();
        boolean complicacao = acertos == 0 && r.dificuldade() > 0;
        return new ResultadoRolagem(r.rotulo() + " (rerrolada)", List.copyOf(normais), List.copyOf(cromo), acertos,
                r.dificuldade(), margem, margem >= 0, ruido, r.desesperada(), complicacao);
    }

    /** Lê "7d6 dif 2 cromo 2". */
    public static PedidoRolagem interpretarComando(String comando) {
        Matcher m = COMANDO.matcher(comando == null ? "" : comando);
        if (!m.matches()) {
            throw new IllegalArgumentException("Comando de rolagem inválido");
        }
        int pool = Integer.parseInt(m.group(1));
        int dif = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        int cromo = m.group(3) == null ? 0 : Integer.parseInt(m.group(3));
        return new PedidoRolagem(comando.trim(), pool, cromo, dif);
    }
}
