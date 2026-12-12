package cromo.regras;

/** Ruído, surtos, âncoras e adrenalina (spec §6.9–6.10). */
public final class Ciberpsique {
    private Ciberpsique() {
    }

    /** Soma Ruído. Devolve true se chegou ao Surto (10). */
    public static boolean adicionar(Ficha f, Catalogo c, int n) {
        int efetivo = Derivados.calcular(f, c).ruidoEfetivo();
        f.ruido = Math.max(0, Math.min(10, efetivo + n));
        return f.ruido >= 10;
    }

    public static void resolverSurto(Ficha f, String cicatriz) {
        f.ruido = 6;
        String texto = cicatriz == null || cicatriz.isBlank() ? "Cicatriz sem nome" : cicatriz.strip();
        f.cicatrizes.add(texto);
    }

    public static void visitar(Ficha f, Catalogo c, int indiceAncora) {
        Ancora a = ancora(f, indiceAncora);
        if (a.perdida()) {
            throw new IllegalStateException("Âncora perdida");
        }
        Derivados d = Derivados.calcular(f, c);
        f.ruido = Math.max(d.ruidoBase(), d.ruidoEfetivo() - 2 * a.laco);
    }

    public static void lembrar(Ficha f, Catalogo c, int indiceAncora) {
        Ancora a = ancora(f, indiceAncora);
        if (a.laco <= 0) {
            throw new IllegalStateException("Âncora perdida");
        }
        Derivados d = Derivados.calcular(f, c);
        f.ruido = Math.max(d.ruidoBase(), d.ruidoEfetivo() - 3);
        a.laco--;
    }

    public static void gastarAdrenalina(Ficha f, Catalogo c) {
        if (f.adrenalinaGasta >= Derivados.calcular(f, c).adrenalinaMax()) {
            throw new IllegalStateException("Sem adrenalina");
        }
        f.adrenalinaGasta++;
    }

    public static void novaSessao(Ficha f) {
        f.adrenalinaGasta = 0;
    }

    private static Ancora ancora(Ficha f, int i) {
        if (i < 0 || i >= f.ancoras.size()) {
            throw new IllegalStateException("Âncora inexistente");
        }
        return f.ancoras.get(i);
    }
}
