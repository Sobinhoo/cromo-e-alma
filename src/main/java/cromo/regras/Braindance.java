package cromo.regras;

import cromo.mesa.CenaBD;
import java.util.ArrayList;
import java.util.List;

/** Editor de braindance: acertos revelam pistas camada por camada (spec §6.11). */
public final class Braindance {
    private Braindance() {
    }

    public static List<String> revelar(CenaBD cena, String camada, int acertos) {
        List<CenaBD.Pista> pistas = cena.camadas.get(camada);
        List<String> novas = new ArrayList<>();
        if (pistas == null) {
            return novas;
        }
        int i = cena.reveladas.getOrDefault(camada, 0);
        int resto = acertos;
        while (i < pistas.size() && resto >= pistas.get(i).dificuldade()) {
            resto -= pistas.get(i).dificuldade();
            novas.add(pistas.get(i).texto());
            i++;
        }
        cena.reveladas.put(camada, i);
        return novas;
    }
}
