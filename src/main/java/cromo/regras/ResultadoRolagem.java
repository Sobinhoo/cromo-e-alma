package cromo.regras;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Resultado de uma rolagem do Pool de Rua. */
public record ResultadoRolagem(
        String rotulo,
        List<Integer> normais,
        List<Integer> cromo,
        int acertos,
        int dificuldade,
        int margem,
        boolean sucesso,
        int ruidoGerado,
        boolean desesperada,
        boolean complicacao) {

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rotulo", rotulo);
        m.put("normais", normais);
        m.put("cromo", cromo);
        m.put("acertos", acertos);
        m.put("dificuldade", dificuldade);
        m.put("margem", margem);
        m.put("sucesso", sucesso);
        m.put("ruidoGerado", ruidoGerado);
        m.put("desesperada", desesperada);
        m.put("complicacao", complicacao);
        return m;
    }
}
