package cromo.mesa;

import cromo.json.Json;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mapa quadriculado de 1 casa = 2 metros. Células: 0 vazio, 1 piso, 2 parede, 3 meia cobertura,
 * 4 cobertura total, 5 porta fechada, 6 porta aberta, 7 perigoso.
 * No JSON, células, pisos e névoa viram textos de um caractere por casa, para o estado não pesar.
 */
public final class Mapa {
    public static final int VAZIO = 0, PISO = 1, PAREDE = 2, MEIA = 3, TOTAL = 4, PORTA_FECHADA = 5,
            PORTA_ABERTA = 6, PERIGOSO = 7;
    public static final int LIMITE_DESFAZER = 20;
    private static final String SIMBOLOS = " .#+=Dd~";

    public String id = UUID.randomUUID().toString().substring(0, 8);
    public String nome = "Mapa";
    public int largura;
    public int altura;
    public int[] celulas;
    /** Estilo visual do piso de cada casa (0–9). */
    public int[] pisos;
    public boolean[] revelado;
    public final List<Map<String, Object>> rotulos = new ArrayList<>();
    /** Cada item guarda {x, y, códigoAntigo, pisoAntigo} das casas de uma pintura. Não é salvo. */
    public final Deque<List<int[]>> desfazer = new ArrayDeque<>();

    private Mapa(String nome, int largura, int altura) {
        this.nome = nome == null || nome.isBlank() ? "Mapa" : Mesa.limitar(nome.strip(), 60);
        this.largura = largura;
        this.altura = altura;
        this.celulas = new int[largura * altura];
        this.pisos = new int[largura * altura];
        this.revelado = new boolean[largura * altura];
    }

    /** Mapa vazio. Largura e altura ficam entre 10 e 80 (0 ou menos vira 40×30). */
    public static Mapa novo(String nome, int largura, int altura) {
        int l = largura <= 0 ? 40 : Math.max(10, Math.min(80, largura));
        int a = altura <= 0 ? 30 : Math.max(10, Math.min(80, altura));
        return new Mapa(nome, l, a);
    }

    /** Monta um mapa a partir de um mapa de exemplo do catálogo (formato "linhas"). */
    public static Mapa deExemplo(Map<String, Object> ex) {
        List<Object> linhas = Json.lista(ex, "linhas");
        int a = Math.max(1, Math.min(80, linhas.size()));
        int l = 1;
        for (Object o : linhas) {
            l = Math.max(l, String.valueOf(o).length());
        }
        l = Math.min(80, l);
        Mapa m = new Mapa(Json.texto(ex, "nome", "Mapa"), l, a);
        for (int y = 0; y < a; y++) {
            String linha = String.valueOf(linhas.get(y));
            for (int x = 0; x < l && x < linha.length(); x++) {
                int cod = SIMBOLOS.indexOf(linha.charAt(x));
                m.celulas[y * l + x] = Math.max(0, cod);
            }
        }
        for (Object o : Json.lista(ex, "rotulos")) {
            Map<String, Object> r = Json.comoMapa(o);
            m.rotular(Json.inteiro(r, "x", 0), Json.inteiro(r, "y", 0), Json.texto(r, "texto", ""));
        }
        return m;
    }

    public boolean dentro(int x, int y) {
        return x >= 0 && y >= 0 && x < largura && y < altura;
    }

    public int celula(int x, int y) {
        return dentro(x, y) ? celulas[y * largura + x] : VAZIO;
    }

    public boolean revelada(int x, int y) {
        return dentro(x, y) && revelado[y * largura + x];
    }

    /** Jogadores não atravessam parede nem porta fechada. */
    public boolean bloqueia(int x, int y) {
        int c = celula(x, y);
        return c == PAREDE || c == PORTA_FECHADA;
    }

    /** Pinta casas ({x, y, código, piso?}) e guarda o que havia antes para desfazer. */
    public void pintar(List<int[]> casas) {
        List<int[]> antes = new ArrayList<>();
        for (int[] c : casas) {
            if (c.length < 3 || !dentro(c[0], c[1])) {
                continue;
            }
            int i = c[1] * largura + c[0];
            antes.add(new int[] {c[0], c[1], celulas[i], pisos[i]});
            celulas[i] = Math.max(0, Math.min(7, c[2]));
            if (c.length > 3) {
                pisos[i] = Math.max(0, Math.min(9, c[3]));
            }
        }
        if (antes.isEmpty()) {
            return;
        }
        desfazer.push(antes);
        while (desfazer.size() > LIMITE_DESFAZER) {
            desfazer.removeLast();
        }
    }

    public void desfazerUltima() {
        if (desfazer.isEmpty()) {
            throw new IllegalStateException("Nada para desfazer");
        }
        List<int[]> antes = desfazer.pop();
        for (int k = antes.size() - 1; k >= 0; k--) {
            int[] c = antes.get(k);
            int i = c[1] * largura + c[0];
            celulas[i] = c[2];
            pisos[i] = c[3];
        }
    }

    public void alterarNevoa(List<int[]> casas, boolean revelar) {
        for (int[] c : casas) {
            if (c.length >= 2 && dentro(c[0], c[1])) {
                revelado[c[1] * largura + c[0]] = revelar;
            }
        }
    }

    /** Põe um rótulo numa casa; texto vazio tira o rótulo dela. */
    public void rotular(int x, int y, String texto) {
        if (!dentro(x, y)) {
            throw new IllegalArgumentException("Fora do mapa");
        }
        rotulos.removeIf(r -> Json.inteiro(r, "x", -1) == x && Json.inteiro(r, "y", -1) == y);
        if (texto != null && !texto.isBlank()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("x", x);
            r.put("y", y);
            r.put("texto", Mesa.limitar(texto.strip(), 40));
            rotulos.add(r);
        }
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("nome", nome);
        m.put("largura", largura);
        m.put("altura", altura);
        m.put("celulas", digitos(celulas));
        m.put("pisos", digitos(pisos));
        StringBuilder n = new StringBuilder(revelado.length);
        for (boolean b : revelado) {
            n.append(b ? '1' : '0');
        }
        m.put("revelado", n.toString());
        m.put("rotulos", new ArrayList<Object>(rotulos));
        return m;
    }

    public static Mapa deMapa(Map<String, Object> m) {
        Mapa mp = novo(Json.texto(m, "nome", "Mapa"), Json.inteiro(m, "largura", 40), Json.inteiro(m, "altura", 30));
        mp.id = Json.texto(m, "id", mp.id);
        lerDigitos(Json.texto(m, "celulas", ""), mp.celulas, 7);
        lerDigitos(Json.texto(m, "pisos", ""), mp.pisos, 9);
        String n = Json.texto(m, "revelado", "");
        for (int i = 0; i < mp.revelado.length && i < n.length(); i++) {
            mp.revelado[i] = n.charAt(i) == '1';
        }
        for (Object o : Json.lista(m, "rotulos")) {
            Map<String, Object> r = Json.comoMapa(o);
            if (mp.dentro(Json.inteiro(r, "x", -1), Json.inteiro(r, "y", -1))) {
                mp.rotular(Json.inteiro(r, "x", 0), Json.inteiro(r, "y", 0), Json.texto(r, "texto", ""));
            }
        }
        return mp;
    }

    private static String digitos(int[] v) {
        StringBuilder s = new StringBuilder(v.length);
        for (int x : v) {
            s.append((char) ('0' + x));
        }
        return s.toString();
    }

    private static void lerDigitos(String s, int[] destino, int max) {
        for (int i = 0; i < destino.length && i < s.length(); i++) {
            int d = s.charAt(i) - '0';
            destino[i] = d < 0 || d > max ? 0 : d;
        }
    }
}
