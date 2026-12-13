package cromo.regras;

import cromo.json.Json;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Retratos de pixel art em web/img/retratos, listados em indice.json (lido uma vez). */
public final class Retratos {
    private static final Pattern ID_VALIDO = Pattern.compile("[a-z0-9-]{1,40}");
    private static final Set<String> IDS = carregar();

    private Retratos() {
    }

    /** Todos os ids do índice, na ordem do arquivo. */
    public static Set<String> ids() {
        return IDS;
    }

    /** Verdade só para ids bem formados que estão no índice. */
    public static boolean existe(String id) {
        return id != null && ID_VALIDO.matcher(id).matches() && IDS.contains(id);
    }

    /** "6th Street" → "faccao-6th-street"; null se a facção não tem retrato. */
    public static String daFaccao(String faccao) {
        return faccao == null ? null : achar("faccao-" + slug(faccao));
    }

    /** "netrunner" → "arquetipo-netrunner"; null se não houver. */
    public static String doArquetipo(String arquetipoId) {
        return arquetipoId == null ? null : achar("arquetipo-" + slug(arquetipoId));
    }

    /** O retrato que a ficha mostra: o escolhido, senão o do arquétipo, senão vazio. */
    public static String daFicha(Ficha f) {
        if (existe(f.retrato)) {
            return f.retrato;
        }
        String arq = doArquetipo(f.arquetipo);
        return arq == null ? "" : arq;
    }

    private static String achar(String id) {
        return existe(id) ? id : null;
    }

    static String slug(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).trim().replace(' ', '-');
    }

    private static Set<String> carregar() {
        String caminho = "/web/img/retratos/indice.json";
        try (InputStream in = Retratos.class.getResourceAsStream(caminho)) {
            if (in == null) {
                throw new IllegalStateException("Índice de retratos não encontrado: " + caminho);
            }
            Set<String> ids = new LinkedHashSet<>();
            Object lido = Json.ler(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            if (!(lido instanceof java.util.List<?> lista)) {
                throw new IllegalStateException("O índice de retratos precisa ser uma lista: " + caminho);
            }
            for (Object o : lista) {
                String id = Json.texto(Json.comoMapa(o), "id", "");
                if (ID_VALIDO.matcher(id).matches()) {
                    ids.add(id);
                }
            }
            return Collections.unmodifiableSet(ids);
        } catch (IOException e) {
            throw new IllegalStateException("Erro lendo " + caminho, e);
        } catch (Json.ErroJson e) {
            throw new IllegalStateException("JSON inválido em " + caminho + ": " + e.getMessage(), e);
        }
    }
}
