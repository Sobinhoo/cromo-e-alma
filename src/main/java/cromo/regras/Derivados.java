package cromo.regras;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tudo o que a ficha calcula sozinha a partir das escolhas (spec §6.6–6.9). */
public record Derivados(
        int caixasPorNivel,
        int totalCaixas,
        NivelFerimento nivel,
        int penalidade,
        int capacidadeMax,
        int capacidadeUsada,
        int ruidoBase,
        int ruidoEfetivo,
        FaixaRuido faixa,
        int adrenalinaMax,
        int iniciativa,
        int ramMax,
        int espacosHack,
        int blindagemArmadura,
        int blindagemImplantes,
        int blindagemAtual,
        int integridadeMax,
        Map<Pericia, Integer> pools,
        Map<Pericia, Integer> cromo,
        Map<String, Integer> poolsArmas,
        Map<String, Integer> cromoArmas,
        Map<String, Integer> espacosUsados,
        List<String> errosCriacao,
        List<String> quickhacksCarregados) {

    public static Derivados calcular(Ficha f, Catalogo c) {
        int corpo = f.atributo(Atributo.CORPO);
        int caixasPorNivel = 1 + corpo / 2;
        int totalCaixas = 5 * caixasPorNivel;
        NivelFerimento nivel = NivelFerimento.de(f.ferimentos, caixasPorNivel);
        int penalidade = nivel.penalidade();

        int capacidadeMax = 10 + (corpo + f.atributo(Atributo.TECNICA)) * 3;
        int capacidadeUsada = 0;
        int ramDeck = 0;
        int espacosHack = 0;
        int blindagemImplantes = 0;
        Map<String, Integer> bonus = new LinkedHashMap<>();
        Map<Pericia, Integer> cromo = new EnumMap<>(Pericia.class);
        Map<String, Integer> espacosUsados = new LinkedHashMap<>();
        List<String> armasDeImplante = new ArrayList<>();
        for (String id : f.implantes) {
            Catalogo.Implante imp = c.implantes.get(id);
            if (imp == null) {
                continue;
            }
            capacidadeUsada += imp.capacidade();
            ramDeck = Math.max(ramDeck, imp.ram());
            espacosHack = Math.max(espacosHack, imp.espacosHack());
            espacosUsados.merge(imp.parte(), 1, Integer::sum);
            for (Map.Entry<String, Integer> b : imp.bonus().entrySet()) {
                if (b.getKey().equals("BLINDAGEM")) {
                    blindagemImplantes += b.getValue();
                } else {
                    bonus.merge(b.getKey(), b.getValue(), Integer::sum);
                    Pericia p = Pericia.de(b.getKey());
                    if (p != null && imp.cromo() > 0) {
                        cromo.merge(p, imp.cromo(), Integer::sum);
                    }
                }
            }
            if (!imp.arma().isEmpty()) {
                armasDeImplante.add(imp.arma());
            }
        }

        int ancorasPerdidas = 0;
        for (Ancora a : f.ancoras) {
            if (a.perdida()) {
                ancorasPerdidas++;
            }
        }
        int ruidoBase = Math.min(10, capacidadeUsada / 10 + f.cicatrizes.size() + ancorasPerdidas);
        int ruidoEfetivo = Math.min(10, Math.max(f.ruido, ruidoBase));
        FaixaRuido faixa = FaixaRuido.de(ruidoEfetivo);

        int ramMax = ramDeck > 0 ? ramDeck + f.atributo(Atributo.INTELECTO) / 2 : 0;

        Catalogo.Armadura armadura = c.armaduras.get(f.armadura);
        int blindArmadura = armadura == null ? 0 : armadura.blindagem();
        int integridadeMax = blindArmadura * 3;
        int parteArmadura = f.integridadeMarcada >= integridadeMax ? 0 : blindArmadura;
        int blindagemAtual = parteArmadura + blindagemImplantes;

        Catalogo.Origem origem = c.origens.get(f.origem);
        Map<Pericia, Integer> pools = new EnumMap<>(Pericia.class);
        for (Pericia p : Pericia.values()) {
            int pool = f.atributo(p.atributo()) + f.pericia(p);
            if (origem != null && origem.pericias().contains(p)) {
                pool += 1;
            }
            pool += bonus.getOrDefault(p.name(), 0);
            pool += bonus.getOrDefault(p.atributo().name(), 0);
            pool -= penalidade;
            if (p.atributo() == Atributo.FRIEZA || p == Pericia.INTIMIDACAO) {
                pool -= faixa.penalidadeSocial();
            }
            pools.put(p, pool);
        }

        Map<String, Integer> poolsArmas = new LinkedHashMap<>();
        Map<String, Integer> cromoArmas = new LinkedHashMap<>();
        List<String> armas = new ArrayList<>();
        armas.add("punhos");
        armas.addAll(f.armas);
        armas.addAll(armasDeImplante);
        for (String id : armas) {
            Catalogo.Arma arma = c.armas.get(id);
            if (arma == null || poolsArmas.containsKey(id)) {
                continue;
            }
            poolsArmas.put(id, pools.get(arma.pericia()) + arma.cromo());
            cromoArmas.put(id, cromo.getOrDefault(arma.pericia(), 0) + arma.cromo());
        }

        return new Derivados(caixasPorNivel, totalCaixas, nivel, penalidade, capacidadeMax, capacidadeUsada,
                ruidoBase, ruidoEfetivo, faixa, f.atributo(Atributo.FRIEZA), f.atributo(Atributo.REFLEXOS), ramMax,
                espacosHack, blindArmadura, blindagemImplantes, blindagemAtual, integridadeMax, pools, cromo,
                poolsArmas, cromoArmas, espacosUsados, Criacao.validar(f, c), carregados(f, c, espacosHack));
    }

    /** Os quickhacks que valem: os escolhidos (conhecidos, sem repetir) até os espaços do deck; sem escolha, os mais baratos. */
    static List<String> carregados(Ficha f, Catalogo c, int espacos) {
        List<String> r = new ArrayList<>();
        for (String id : f.quickhacks) {
            if (r.size() < espacos && c.quickhacks.containsKey(id) && !r.contains(id)) {
                r.add(id);
            }
        }
        if (r.isEmpty() && f.quickhacks.isEmpty()) {
            c.quickhacks.values().stream()
                    .sorted(java.util.Comparator.comparingInt(Catalogo.Quickhack::ram))
                    .limit(espacos)
                    .forEach(q -> r.add(q.id()));
        }
        return List.copyOf(r);
    }

    public Map<String, Object> paraMapa() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("caixasPorNivel", caixasPorNivel);
        m.put("totalCaixas", totalCaixas);
        m.put("nivel", nivel.name());
        m.put("nivelNome", nivel.nome());
        m.put("penalidade", penalidade);
        m.put("capacidadeMax", capacidadeMax);
        m.put("capacidadeUsada", capacidadeUsada);
        m.put("ruidoBase", ruidoBase);
        m.put("ruidoEfetivo", ruidoEfetivo);
        m.put("faixa", faixa.name());
        m.put("faixaNome", faixa.nome());
        m.put("adrenalinaMax", adrenalinaMax);
        m.put("iniciativa", iniciativa);
        m.put("ramMax", ramMax);
        m.put("espacosHack", espacosHack);
        m.put("blindagemArmadura", blindagemArmadura);
        m.put("blindagemImplantes", blindagemImplantes);
        m.put("blindagemAtual", blindagemAtual);
        m.put("integridadeMax", integridadeMax);
        m.put("pools", pools);
        m.put("cromo", cromo);
        m.put("poolsArmas", poolsArmas);
        m.put("cromoArmas", cromoArmas);
        m.put("espacosUsados", espacosUsados);
        m.put("errosCriacao", errosCriacao);
        m.put("quickhacksCarregados", quickhacksCarregados);
        return m;
    }
}
