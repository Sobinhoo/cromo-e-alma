package cromo.regras;

import cromo.Afirmar;
import cromo.Teste;
import java.util.Map;

public final class CatalogoTeste {
    static final Catalogo C = Catalogo.carregar();

    @Teste
    static void testeCarregaTudo() {
        Afirmar.verdade(C.origens.size() >= 3, "origens: " + C.origens.size());
        Afirmar.verdade(C.arquetipos.size() >= 6, "arquétipos: " + C.arquetipos.size());
        Afirmar.verdade(C.armas.size() >= 20, "armas: " + C.armas.size());
        Afirmar.verdade(C.armaduras.size() >= 5, "armaduras: " + C.armaduras.size());
        Afirmar.verdade(C.implantes.size() >= 40, "implantes: " + C.implantes.size());
        Afirmar.verdade(C.quickhacks.size() >= 12, "quickhacks: " + C.quickhacks.size());
        Afirmar.verdade(C.talentos.size() >= 40, "talentos: " + C.talentos.size());
        Afirmar.verdade(C.ameacas.size() >= 30, "ameaças: " + C.ameacas.size());
        Afirmar.verdade(!C.gigs.isEmpty(), "gigs");
        Afirmar.verdade(C.mapasExemplo.size() >= 3, "mapas de exemplo");
        for (String id : new String[] {"cyberdeck-basico", "cyberdeck-militar", "sandevistan", "berserk",
                "kerenzikov", "mantis", "bracos-gorila", "monofio", "lancador-projeteis", "kiroshi", "subdermica"}) {
            Afirmar.verdade(C.implantes.containsKey(id), "implante obrigatório " + id);
        }
        for (String id : new String[] {"pistola", "revolver", "submetralhadora", "rifle", "escopeta", "sniper",
                "katana", "faca", "punhos"}) {
            Afirmar.verdade(C.armas.containsKey(id), "arma obrigatória " + id);
        }
        Afirmar.igual(3, C.armas.get("pistola").dano(), "dano da pistola");
        Afirmar.igual(7, C.armas.get("sniper").dano(), "dano do sniper");
        Afirmar.verdade(C.armas.get("katana").somaCorpo(), "katana soma Corpo");
    }

    @Teste
    static void testeArquetiposRespeitamCriacao() {
        for (Catalogo.Arquetipo a : C.arquetipos.values()) {
            int somaAtr = 0;
            for (Atributo at : Atributo.values()) {
                int v = a.atributos().getOrDefault(at, 1);
                Afirmar.verdade(v >= 1 && v <= 4, a.id() + " atributo " + at + " = " + v);
                somaAtr += v;
            }
            Afirmar.igual(14, somaAtr, a.id() + " soma de atributos");
            int somaPer = 0;
            for (Map.Entry<Pericia, Integer> e : a.pericias().entrySet()) {
                Afirmar.verdade(e.getValue() >= 0 && e.getValue() <= 3, a.id() + " perícia " + e.getKey());
                somaPer += e.getValue();
            }
            Afirmar.igual(14, somaPer, a.id() + " soma de perícias");
        }
    }

    @Teste
    static void testeImplantesEmPartesValidas() {
        for (Catalogo.Implante i : C.implantes.values()) {
            Afirmar.verdade(Catalogo.ESPACOS.containsKey(i.parte()), i.id() + " parte inválida: " + i.parte());
            for (String chave : i.bonus().keySet()) {
                boolean valida = chave.equals("BLINDAGEM") || Pericia.de(chave) != null || atributoValido(chave);
                Afirmar.verdade(valida, i.id() + " bônus inválido: " + chave);
            }
        }
        for (Catalogo.Talento t : C.talentos.values()) {
            Afirmar.verdade(Catalogo.TIERS.contains(t.tier()), t.id() + " tier inválido " + t.tier());
        }
    }

    @Teste
    static void testeReferenciasExistem() {
        for (Catalogo.Arquetipo a : C.arquetipos.values()) {
            Catalogo.Talento t = C.talentos.get(a.talento());
            Afirmar.verdade(t != null, a.id() + " talento inexistente " + a.talento());
            Afirmar.igual("Pivete", t.tier(), a.id() + " talento inicial precisa ser Pivete");
            for (String item : a.equipamento()) {
                Afirmar.verdade(C.existeItem(item), a.id() + " item inexistente " + item);
            }
        }
        for (Catalogo.Origem o : C.origens.values()) {
            Afirmar.igual(2, o.pericias().size(), o.id() + " dá 2 perícias");
            for (String item : o.equipamento()) {
                Afirmar.verdade(C.existeItem(item), o.id() + " item inexistente " + item);
            }
        }
        for (Catalogo.Ameaca am : C.ameacas.values()) {
            for (String imp : am.implantes()) {
                Afirmar.verdade(C.implantes.containsKey(imp), am.id() + " implante inexistente " + imp);
            }
            if (am.nivel().equals("Capanga")) {
                Afirmar.igual(3, am.caixasTotal(), am.id() + " capanga com 3 caixas");
            }
        }
    }

    private static boolean atributoValido(String s) {
        try {
            Atributo.valueOf(s);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
