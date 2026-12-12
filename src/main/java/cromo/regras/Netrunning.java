package cromo.regras;

/** Corrida de Rastro: quickhacks gastam RAM e avançam o relógio de Rastro (spec §6.11). */
public final class Netrunning {
    private Netrunning() {
    }

    public record ResultadoHack(ResultadoRolagem rolagem, int ramGasta, int rastroAvanco) {
    }

    public static ResultadoHack executar(Dados dados, Ficha f, Catalogo c, Catalogo.Quickhack q, int ice) {
        int custo = Math.max(1, q.ram() - f.reducaoBrecha);
        if (f.ramAtual < custo) {
            throw new IllegalStateException("RAM insuficiente");
        }
        ResultadoRolagem r = rolar(dados, f, c, q.nome(), ice);
        f.ramAtual -= custo;
        return new ResultadoHack(r, custo, q.rastro());
    }

    public static ResultadoHack brecha(Dados dados, Ficha f, Catalogo c, int ice) {
        ResultadoRolagem r = rolar(dados, f, c, "Brecha", ice);
        f.reducaoBrecha += r.acertos();
        return new ResultadoHack(r, 0, 1);
    }

    public static void recuperar(Ficha f, Catalogo c) {
        int max = Derivados.calcular(f, c).ramMax();
        f.ramAtual = Math.min(max, f.ramAtual + 2);
    }

    private static ResultadoRolagem rolar(Dados dados, Ficha f, Catalogo c, String rotulo, int ice) {
        Derivados d = Derivados.calcular(f, c);
        int pool = d.pools().get(Pericia.NETRUNNING);
        int cromo = d.cromo().getOrDefault(Pericia.NETRUNNING, 0);
        return Rolagem.rolar(dados, new PedidoRolagem(rotulo, pool, cromo, Math.max(0, Math.min(4, ice))));
    }
}
