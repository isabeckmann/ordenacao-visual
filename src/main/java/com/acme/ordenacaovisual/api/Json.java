package com.acme.ordenacaovisual.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Leitor/escritor de JSON mínimo, sem bibliotecas externas.
 *
 * Mapeamento:
 *   objeto -> Map&lt;String, Object&gt; (LinkedHashMap, mantém a ordem)
 *   array  -> List&lt;Object&gt;
 *   texto  -> String
 *   número -> Long (inteiro) ou Double
 *   true/false -> Boolean, null -> null
 */
public final class Json {

    private Json() { }

    // ==================================================================
    // Escrita
    // ==================================================================

    public static String escrever(Object valor) {
        StringBuilder sb = new StringBuilder();
        escrever(valor, sb);
        return sb.toString();
    }

    private static void escrever(Object valor, StringBuilder sb) {
        if (valor == null) {
            sb.append("null");
        } else if (valor instanceof String) {
            escreverTexto((String) valor, sb);
        } else if (valor instanceof Number || valor instanceof Boolean) {
            sb.append(valor);
        } else if (valor instanceof Map) {
            sb.append('{');
            boolean primeiro = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) valor).entrySet()) {
                if (!primeiro) sb.append(',');
                primeiro = false;
                escreverTexto(String.valueOf(e.getKey()), sb);
                sb.append(':');
                escrever(e.getValue(), sb);
            }
            sb.append('}');
        } else if (valor instanceof Iterable) {
            sb.append('[');
            boolean primeiro = true;
            for (Object item : (Iterable<?>) valor) {
                if (!primeiro) sb.append(',');
                primeiro = false;
                escrever(item, sb);
            }
            sb.append(']');
        } else {
            escreverTexto(valor.toString(), sb);
        }
    }

    private static void escreverTexto(String s, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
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

    // ==================================================================
    // Leitura
    // ==================================================================

    /** @throws IllegalArgumentException se o texto não for JSON válido */
    public static Object ler(String texto) {
        if (texto == null) {
            throw new IllegalArgumentException("JSON vazio");
        }
        Leitor leitor = new Leitor(texto);
        Object valor = leitor.lerValor();
        leitor.pularEspacos();
        if (!leitor.fim()) {
            throw leitor.erro("conteúdo extra depois do JSON");
        }
        return valor;
    }

    private static final class Leitor {
        private final String s;
        private int pos;

        Leitor(String s) {
            this.s = s;
        }

        boolean fim() {
            return pos >= s.length();
        }

        void pularEspacos() {
            while (!fim() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        IllegalArgumentException erro(String msg) {
            return new IllegalArgumentException("JSON inválido (posição " + pos + "): " + msg);
        }

        char atual() {
            if (fim()) throw erro("fim inesperado");
            return s.charAt(pos);
        }

        void esperar(char c) {
            pularEspacos();
            if (atual() != c) throw erro("esperado '" + c + "'");
            pos++;
        }

        Object lerValor() {
            pularEspacos();
            char c = atual();
            switch (c) {
                case '{': return lerObjeto();
                case '[': return lerArray();
                case '"': return lerTexto();
                case 't': lerPalavra("true"); return Boolean.TRUE;
                case 'f': lerPalavra("false"); return Boolean.FALSE;
                case 'n': lerPalavra("null"); return null;
                default:
                    if (c == '-' || Character.isDigit(c)) return lerNumero();
                    throw erro("caractere inesperado '" + c + "'");
            }
        }

        Map<String, Object> lerObjeto() {
            Map<String, Object> mapa = new LinkedHashMap<>();
            esperar('{');
            pularEspacos();
            if (atual() == '}') {
                pos++;
                return mapa;
            }
            while (true) {
                pularEspacos();
                String chave = lerTexto();
                esperar(':');
                mapa.put(chave, lerValor());
                pularEspacos();
                char c = atual();
                pos++;
                if (c == '}') return mapa;
                if (c != ',') throw erro("esperado ',' ou '}'");
            }
        }

        List<Object> lerArray() {
            List<Object> lista = new ArrayList<>();
            esperar('[');
            pularEspacos();
            if (atual() == ']') {
                pos++;
                return lista;
            }
            while (true) {
                lista.add(lerValor());
                pularEspacos();
                char c = atual();
                pos++;
                if (c == ']') return lista;
                if (c != ',') throw erro("esperado ',' ou ']'");
            }
        }

        String lerTexto() {
            if (atual() != '"') throw erro("esperado texto entre aspas");
            pos++;
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = atual();
                pos++;
                if (c == '"') return sb.toString();
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                char esc = atual();
                pos++;
                switch (esc) {
                    case '"':  sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/':  sb.append('/'); break;
                    case 'n':  sb.append('\n'); break;
                    case 'r':  sb.append('\r'); break;
                    case 't':  sb.append('\t'); break;
                    case 'b':  sb.append('\b'); break;
                    case 'f':  sb.append('\f'); break;
                    case 'u':
                        if (pos + 4 > s.length()) throw erro("escape \\u incompleto");
                        try {
                            sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException e) {
                            throw erro("escape \\u inválido");
                        }
                        pos += 4;
                        break;
                    default:
                        throw erro("escape inválido '\\" + esc + "'");
                }
            }
        }

        Number lerNumero() {
            int inicio = pos;
            if (atual() == '-') pos++;
            while (!fim() && "0123456789.eE+-".indexOf(s.charAt(pos)) >= 0) pos++;
            String num = s.substring(inicio, pos);
            try {
                if (num.contains(".") || num.contains("e") || num.contains("E")) {
                    return Double.parseDouble(num);
                }
                return Long.parseLong(num);
            } catch (NumberFormatException e) {
                throw erro("número inválido '" + num + "'");
            }
        }

        void lerPalavra(String palavra) {
            if (!s.startsWith(palavra, pos)) throw erro("esperado '" + palavra + "'");
            pos += palavra.length();
        }
    }
}
