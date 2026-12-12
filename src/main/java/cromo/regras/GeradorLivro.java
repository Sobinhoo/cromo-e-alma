package cromo.regras;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gera os capítulos de referência do livro a partir dos catálogos, para o livro nunca
 * divergir do que a ficha calcula. Roda no build: java cromo.regras.GeradorLivro out/classes/livro
 * (lê NN-nome.cabecalho.md e escreve NN-nome.md na mesma pasta).
 */
public final class GeradorLivro {
    private GeradorLivro() {
    }

    public static void main(String[] args) throws IOException {
        Path pasta = Path.of(args.length > 0 ? args[0] : "out/classes/livro");
        Catalogo c = Catalogo.carregar();
        escrever(pasta, "13-equipamento", cab -> equipamento(c, cab));
        escrever(pasta, "15-ameacas", cab -> ameacas(c, cab));
    }

    private interface Gerar {
        String com(String cabecalho);
    }

    private static void escrever(Path pasta, String nome, Gerar gerar) throws IOException {
        Path cab = pasta.resolve(nome + ".cabecalho.md");
        String cabecalho = Files.exists(cab) ? Files.readString(cab, StandardCharsets.UTF_8) : "";
        Files.writeString(pasta.resolve(nome + ".md"), gerar.com(cabecalho), StandardCharsets.UTF_8);
        System.out.println("Livro: " + nome + ".md gerado");
    }

    /** Texto seguro dentro de uma célula de tabela Markdown. */
    static String celula(String t) {
        return t == null ? "" : t.replace("|", "/").replace("\r", "").replace("\n", " ").strip();
    }

    private static String preco(int eddies) {
        return "€$ " + String.format("%,d", eddies).replace(',', '.');
    }

    private static String linha(Object... colunas) {
        StringBuilder sb = new StringBuilder("|");
        for (Object o : colunas) {
            sb.append(' ').append(celula(String.valueOf(o))).append(" |");
        }
        return sb.append('\n').toString();
    }

    private static String cabecaTabela(String... colunas) {
        StringBuilder sb = new StringBuilder(linha((Object[]) colunas)).append('|');
        for (int i = 0; i < colunas.length; i++) {
            sb.append("---|");
        }
        return sb.append('\n').toString();
    }

    private static final Map<String, String> ALCANCES = Map.of(
            "curta", "Curta", "media", "Média", "longa", "Longa", "extrema", "Extrema", "corpo", "Corpo a corpo");

    public static String equipamento(Catalogo c, String cabecalho) {
        StringBuilder md = new StringBuilder(cabecalho.strip()).append("\n\n");

        md.append("## Armas\n\n");
        md.append("Dano final = dano base + margem − Blindagem do alvo (mínimo 0). \"+Corpo\" soma o Corpo do atacante ao dano. ")
                .append("\"Fura\" é quanto da Blindagem a arma ignora.\n\n");
        md.append(cabecaTabela("Arma", "Perícia", "Dano", "Fura", "Alcance", "Cromo", "Preço", "Nota"));
        for (Catalogo.Arma a : c.armas.values()) {
            md.append(linha(a.nome(), a.pericia().nome(), a.dano() + (a.somaCorpo() ? " +Corpo" : ""),
                    a.ignoraBlindagem() > 0 ? a.ignoraBlindagem() : "—", ALCANCES.getOrDefault(a.alcance(), a.alcance()),
                    a.cromo() > 0 ? a.cromo() : "—", preco(a.preco()), a.nota()));
        }

        md.append("\n## Armaduras\n\nIntegridade = Blindagem × 3 caixas. Cada ataque que a armadura reduz marca 1 caixa; zerada, ela vale 0 até ser consertada (Técnica + Engenharia).\n\n");
        md.append(cabecaTabela("Armadura", "Blindagem", "Integridade", "Preço"));
        for (Catalogo.Armadura a : c.armaduras.values()) {
            md.append(linha(a.nome(), a.blindagem(), a.blindagem() * 3, preco(a.preco())));
        }

        md.append("\n## Implantes\n\nCapacidade de ciberware = 10 + (Corpo + Técnica) × 3. Ruído base = capacidade usada ÷ 10, arredondado para baixo. ")
                .append("Só um Sistema Operacional por personagem.\n");
        Map<String, List<Catalogo.Implante>> porParte = new LinkedHashMap<>();
        for (String parte : Catalogo.ESPACOS.keySet()) {
            porParte.put(parte, new ArrayList<>());
        }
        for (Catalogo.Implante i : c.implantes.values()) {
            porParte.computeIfAbsent(i.parte(), k -> new ArrayList<>()).add(i);
        }
        for (Map.Entry<String, List<Catalogo.Implante>> e : porParte.entrySet()) {
            if (e.getValue().isEmpty()) {
                continue;
            }
            md.append("\n### ").append(e.getKey()).append(" (")
                    .append(Catalogo.ESPACOS.getOrDefault(e.getKey(), 0)).append(" espaços)\n\n");
            md.append(cabecaTabela("Implante", "Capacidade", "Cromo", "Bônus", "Preço", "Efeito"));
            for (Catalogo.Implante i : e.getValue()) {
                md.append(linha(i.nome(), i.capacidade(), i.cromo() > 0 ? i.cromo() : "—", bonus(i), preco(i.preco()), i.efeito()));
            }
        }

        md.append("\n## Quickhacks\n\nCada quickhack é uma ação: Intelecto + Netrunning contra o ICE do alvo. Gasta RAM e avança o Rastro.\n");
        Map<String, List<Catalogo.Quickhack>> porCategoria = new LinkedHashMap<>();
        for (Catalogo.Quickhack q : c.quickhacks.values()) {
            porCategoria.computeIfAbsent(q.categoria(), k -> new ArrayList<>()).add(q);
        }
        for (Map.Entry<String, List<Catalogo.Quickhack>> e : porCategoria.entrySet()) {
            md.append("\n### ").append(e.getKey()).append("\n\n");
            md.append(cabecaTabela("Quickhack", "RAM", "Rastro", "Efeito"));
            for (Catalogo.Quickhack q : e.getValue()) {
                md.append(linha(q.nome(), q.ram(), "+" + q.rastro(), q.efeito()));
            }
        }

        md.append("\n## Talentos\n\nCusto: 4 XP. Exigências por tier: Pivete atributo 2; Mercenário atributo 3 e Street Cred 3; ")
                .append("Veterano atributo 4 e Cred 6; Lenda atributo 5 e Cred 9.\n");
        for (Atributo at : Atributo.values()) {
            md.append("\n### ").append(at.nome()).append("\n\n");
            md.append(cabecaTabela("Talento", "Tier", "Efeito"));
            for (Catalogo.Talento t : c.talentos.values()) {
                if (t.atributo() == at) {
                    md.append(linha(t.nome(), t.tier(), t.efeito()));
                }
            }
        }
        return md.toString();
    }

    private static String bonus(Catalogo.Implante i) {
        List<String> partes = new ArrayList<>();
        if (i.bonus() != null) {
            i.bonus().forEach((k, v) -> {
                Pericia p = Pericia.de(k);
                String nome = p != null ? p.nome() : nomeAtributo(k);
                partes.add((v > 0 ? "+" : "") + v + " " + nome);
            });
        }
        if (i.ram() > 0) {
            partes.add("RAM " + i.ram());
        }
        if (i.espacosHack() > 0) {
            partes.add(i.espacosHack() + " espaços de hack");
        }
        if (i.ruidoUso() > 0) {
            partes.add("+" + i.ruidoUso() + " Ruído por uso");
        }
        return partes.isEmpty() ? "—" : String.join(", ", partes);
    }

    private static String nomeAtributo(String k) {
        try {
            return Atributo.valueOf(k).nome();
        } catch (IllegalArgumentException e) {
            return k;
        }
    }

    public static String ameacas(Catalogo c, String cabecalho) {
        StringBuilder md = new StringBuilder(cabecalho.strip()).append("\n\n");
        Map<String, List<Catalogo.Ameaca>> porFaccao = new LinkedHashMap<>();
        for (Catalogo.Ameaca a : c.ameacas.values()) {
            porFaccao.computeIfAbsent(a.faccao(), k -> new ArrayList<>()).add(a);
        }
        for (Map.Entry<String, List<Catalogo.Ameaca>> e : porFaccao.entrySet()) {
            md.append("## ").append(e.getKey()).append("\n\n");
            md.append(cabecaTabela("Ameaça", "Nível", "Reflexos", "Frieza", "Ataque", "Defesa", "Dano", "Blindagem", "Caixas"));
            for (Catalogo.Ameaca a : e.getValue()) {
                md.append(linha(a.nome(), a.nivel(), a.reflexos(), a.frieza(), a.ataque() + "d6", a.defesa() + "d6",
                        a.dano(), a.blindagem(), a.caixasTotal()));
            }
            md.append('\n');
            for (Catalogo.Ameaca a : e.getValue()) {
                md.append("- **").append(a.nome()).append(":** ").append(a.taticas());
                if (!a.implantes().isEmpty()) {
                    List<String> nomes = new ArrayList<>();
                    for (String id : a.implantes()) {
                        Catalogo.Implante i = c.implantes.get(id);
                        nomes.add(i == null ? id : i.nome());
                    }
                    md.append(" *Implantes: ").append(String.join(", ", nomes)).append(".*");
                }
                md.append(" [[rolar ").append(a.ataque()).append("d6]]\n");
            }
            md.append('\n');
        }
        return md.toString();
    }
}
