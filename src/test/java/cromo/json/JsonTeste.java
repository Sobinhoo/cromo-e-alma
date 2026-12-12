package cromo.json;

import cromo.Afirmar;
import cromo.Teste;
import java.util.Arrays;
import java.util.Map;

public final class JsonTeste {
    @Teste
    static void testeLerObjetoAninhado() {
        Object lido = Json.ler("{\"a\":[1,2.5,true,null],\"b\":{\"c\":\"x\"}}");
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) lido;
        Afirmar.igual(Arrays.asList(1L, 2.5, true, null), m.get("a"), "array a");
        @SuppressWarnings("unchecked")
        Map<String, Object> b = (Map<String, Object>) m.get("b");
        Afirmar.igual("x", b.get("c"), "b.c");
    }

    @Teste
    static void testeUnicodeIdaEVolta() {
        String original = "Ação ç ã — \"neon\"\n\t\\";
        String json = Json.escrever(Map.of("nome", original));
        @SuppressWarnings("unchecked")
        Map<String, Object> volta = (Map<String, Object>) Json.ler(json);
        Afirmar.igual(original, volta.get("nome"), "ida e volta");
        Afirmar.igual("ç", Json.ler("\"\\u00e7\""), "escape unicode");
    }

    @Teste
    static void testeEscreverArraysPrimitivos() {
        Afirmar.igual("[1,2]", Json.escrever(new int[] {1, 2}), "int[]");
        Afirmar.igual("[true,false]", Json.escrever(new boolean[] {true, false}), "boolean[]");
    }

    @Teste
    static void testeJsonInvalidoDaErro() {
        Afirmar.lanca(Json.ErroJson.class, () -> Json.ler("{\"a\":"), "objeto incompleto");
        Afirmar.lanca(Json.ErroJson.class, () -> Json.ler("[1,]"), "vírgula sobrando");
        Afirmar.lanca(Json.ErroJson.class, () -> Json.ler("nope"), "palavra solta");
        Afirmar.lanca(Json.ErroJson.class, () -> Json.ler("{} extra"), "lixo depois");
    }
}
