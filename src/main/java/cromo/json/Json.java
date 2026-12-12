package cromo.json;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Leitor e escritor de JSON mínimos, sem dependências. */
public final class Json {
    private Json() {
    }

    /** Erro de sintaxe ao ler JSON. */
    public static final class ErroJson extends RuntimeException {
        public ErroJson(String msg) {
            super(msg);
        }
    }

    // ------------------------------------------------------------------ leitura

    public static Object ler(String texto) {
        if (texto == null) {
            throw new ErroJson("JSON vazio");
        }
        Leitor l = new Leitor(texto);
        l.espacos();
        Object v = l.valor();
        l.espacos();
        if (l.pos != texto.length()) {
            throw new ErroJson("Conteúdo inesperado na posição " + l.pos);
        }
        return v;
    }

    private static final class Leitor {
        final String s;
        int pos;

        Leitor(String s) {
            this.s = s;
        }

        void espacos() {
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == ' ' || c == '\n' || c == '\r' || c == '\t') {
                    pos++;
                } else {
                    break;
                }
            }
        }

        ErroJson erro(String msg) {
            return new ErroJson(msg + " na posição " + pos);
        }

        char atual() {
            if (pos >= s.length()) {
                throw erro("Fim inesperado do JSON");
            }
            return s.charAt(pos);
        }

        Object valor() {
            char c = atual();
            switch (c) {
                case '{':
                    return objeto();
                case '[':
                    return array();
                case '"':
                    return texto();
                case 't':
                    palavra("true");
                    return Boolean.TRUE;
                case 'f':
                    palavra("false");
                    return Boolean.FALSE;
                case 'n':
                    palavra("null");
                    return null;
                default:
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        return numero();
                    }
                    throw erro("Caractere inesperado '" + c + "'");
            }
        }

        void palavra(String p) {
            if (!s.startsWith(p, pos)) {
                throw erro("Palavra inválida");
            }
            pos += p.length();
        }

        Map<String, Object> objeto() {
            Map<String, Object> m = new LinkedHashMap<>();
            pos++;
            espacos();
            if (atual() == '}') {
                pos++;
                return m;
            }
            while (true) {
                espacos();
                if (atual() != '"') {
                    throw erro("Esperava chave entre aspas");
                }
                String chave = texto();
                espacos();
                if (atual() != ':') {
                    throw erro("Esperava ':'");
                }
                pos++;
                espacos();
                m.put(chave, valor());
                espacos();
                char c = atual();
                pos++;
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw erro("Esperava ',' ou '}'");
                }
            }
        }

        List<Object> array() {
            List<Object> lista = new ArrayList<>();
            pos++;
            espacos();
            if (atual() == ']') {
                pos++;
                return lista;
            }
            while (true) {
                espacos();
                lista.add(valor());
                espacos();
                char c = atual();
                pos++;
                if (c == ']') {
                    return lista;
                }
                if (c != ',') {
                    throw erro("Esperava ',' ou ']'");
                }
            }
        }

        String texto() {
            pos++;
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = atual();
                pos++;
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    char e = atual();
                    pos++;
                    switch (e) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            if (pos + 4 > s.length()) {
                                throw erro("Escape \\u incompleto");
                            }
                            try {
                                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                            } catch (NumberFormatException ex) {
                                throw erro("Escape \\u inválido");
                            }
                            pos += 4;
                            break;
                        default:
                            throw erro("Escape inválido");
                    }
                } else {
                    sb.append(c);
                }
            }
        }

        Object numero() {
            int inicio = pos;
            if (atual() == '-') {
                pos++;
            }
            boolean decimal = false;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c >= '0' && c <= '9') {
                    pos++;
                } else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') {
                    decimal = true;
                    pos++;
                } else {
                    break;
                }
            }
            String t = s.substring(inicio, pos);
            try {
                if (!decimal) {
                    return Long.parseLong(t);
                }
                return Double.parseDouble(t);
            } catch (NumberFormatException ex) {
                throw new ErroJson("Número inválido '" + t + "' na posição " + inicio);
            }
        }
    }

    // ------------------------------------------------------------------ escrita

    public static String escrever(Object valor) {
        StringBuilder sb = new StringBuilder();
        escrever(sb, valor);
        return sb.toString();
    }

    private static void escrever(StringBuilder sb, Object v) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String s) {
            texto(sb, s);
        } else if (v instanceof Boolean || v instanceof Integer || v instanceof Long
                || v instanceof Short || v instanceof Byte) {
            sb.append(v);
        } else if (v instanceof Number n) {
            double d = n.doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                sb.append("null");
            } else if (d == Math.rint(d) && Math.abs(d) < 1e15) {
                sb.append((long) d);
            } else {
                sb.append(d);
            }
        } else if (v instanceof Enum<?> e) {
            texto(sb, e.name());
        } else if (v instanceof Map<?, ?> m) {
            sb.append('{');
            boolean primeiro = true;
            for (Map.Entry<?, ?> en : m.entrySet()) {
                if (!primeiro) {
                    sb.append(',');
                }
                primeiro = false;
                Object k = en.getKey();
                texto(sb, k instanceof Enum<?> ek ? ek.name() : String.valueOf(k));
                sb.append(':');
                escrever(sb, en.getValue());
            }
            sb.append('}');
        } else if (v instanceof Iterable<?> it) {
            sb.append('[');
            boolean primeiro = true;
            for (Object o : it) {
                if (!primeiro) {
                    sb.append(',');
                }
                primeiro = false;
                escrever(sb, o);
            }
            sb.append(']');
        } else if (v instanceof int[] a) {
            sb.append('[');
            for (int i = 0; i < a.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(a[i]);
            }
            sb.append(']');
        } else if (v instanceof boolean[] a) {
            sb.append('[');
            for (int i = 0; i < a.length; i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(a[i]);
            }
            sb.append(']');
        } else if (v instanceof Object[] a) {
            escrever(sb, java.util.Arrays.asList(a));
        } else {
            escrever(sb, viaParaMapa(v));
        }
    }

    private static Object viaParaMapa(Object v) {
        try {
            Method m = v.getClass().getMethod("paraMapa");
            return m.invoke(v);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Não sei escrever em JSON: " + v.getClass().getName());
        }
    }

    private static void texto(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    // ------------------------------------------------------------------ ajudantes

    public static String texto(Map<String, Object> m, String chave, String padrao) {
        Object v = m == null ? null : m.get(chave);
        return v == null ? padrao : String.valueOf(v);
    }

    public static int inteiro(Map<String, Object> m, String chave, int padrao) {
        Object v = m == null ? null : m.get(chave);
        if (v instanceof Number n) {
            return (int) Math.round(n.doubleValue());
        }
        if (v instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException e) {
                return padrao;
            }
        }
        return padrao;
    }

    public static boolean logico(Map<String, Object> m, String chave, boolean padrao) {
        Object v = m == null ? null : m.get(chave);
        return v instanceof Boolean b ? b : padrao;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> lista(Map<String, Object> m, String chave) {
        Object v = m == null ? null : m.get(chave);
        return v instanceof List<?> l ? (List<Object>) l : Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> mapa(Map<String, Object> m, String chave) {
        Object v = m == null ? null : m.get(chave);
        return v instanceof Map<?, ?> mm ? (Map<String, Object>) mm : Collections.emptyMap();
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> comoMapa(Object v) {
        return v instanceof Map<?, ?> mm ? (Map<String, Object>) mm : Collections.emptyMap();
    }
}
