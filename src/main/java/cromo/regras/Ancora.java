package cromo.regras;

import java.util.LinkedHashMap;
import java.util.Map;

/** Pessoa, lugar ou memória que segura o personagem: o Laço vai de 0 a 3. */
public final class Ancora {
    public String nome;
    public int laco;

    public Ancora() {
        this("", 2);
    }

    public Ancora(String nome, int laco) {
        this.nome = nome;
        this.laco = laco;
    }

    public boolean perdida() {
        return laco <= 0;
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nome", nome);
        m.put("laco", laco);
        return m;
    }
}
