package com.acme.ordenacaovisual.api;

import com.acme.ordenacaovisual.Cenario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Conversão Cenario &lt;-&gt; JSON. Usada pelo cliente ({@link CenarioApiService})
 * e pela {@link ApiSimulada}, então os dois lados falam exatamente o mesmo formato:
 *
 * <pre>
 * {
 *   "id": 1,
 *   "titulo": "Array invertido",
 *   "algoritmo": "Bubble Sort",
 *   "valores": [50, 40, 30, 20, 10],
 *   "dificuldade": "Fácil",
 *   "descricao": "Pior caso do Bubble Sort.",
 *   "emailAutor": "grupo@unijui.edu.br"
 * }
 * </pre>
 */
public final class CenarioJson {

    private CenarioJson() { }

    public static Map<String, Object> paraMapa(Cenario c) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (c.getId() != null) {
            m.put("id", c.getId());
        }
        m.put("titulo", c.getTitulo());
        m.put("algoritmo", c.getAlgoritmo());
        m.put("valores", new ArrayList<>(c.getValores()));
        m.put("dificuldade", c.getDificuldade());
        m.put("descricao", c.getDescricao());
        m.put("emailAutor", c.getEmailAutor());
        return m;
    }

    public static String paraJson(Cenario c) {
        return Json.escrever(paraMapa(c));
    }

    public static String listaParaJson(List<Cenario> lista) {
        List<Object> itens = new ArrayList<>();
        for (Cenario c : lista) {
            itens.add(paraMapa(c));
        }
        return Json.escrever(itens);
    }

    /** @throws IllegalArgumentException se o JSON não tiver o formato de um cenário */
    public static Cenario doJson(String json) {
        return doObjeto(Json.ler(json));
    }

    /** @throws IllegalArgumentException se o JSON não for uma lista de cenários */
    public static List<Cenario> listaDoJson(String json) {
        Object raiz = Json.ler(json);
        if (!(raiz instanceof List)) {
            throw new IllegalArgumentException("esperada uma lista de cenários");
        }
        List<Cenario> lista = new ArrayList<>();
        for (Object item : (List<?>) raiz) {
            lista.add(doObjeto(item));
        }
        return lista;
    }

    private static Cenario doObjeto(Object obj) {
        if (!(obj instanceof Map)) {
            throw new IllegalArgumentException("esperado um objeto de cenário");
        }
        Map<?, ?> m = (Map<?, ?>) obj;
        Cenario c = new Cenario();

        Object id = m.get("id");
        if (id instanceof Number) {
            c.setId(((Number) id).longValue());
        }
        c.setTitulo(texto(m.get("titulo")));
        c.setAlgoritmo(texto(m.get("algoritmo")));
        c.setDificuldade(texto(m.get("dificuldade")));
        c.setDescricao(texto(m.get("descricao")));
        c.setEmailAutor(texto(m.get("emailAutor")));

        List<Integer> valores = new ArrayList<>();
        Object v = m.get("valores");
        if (v instanceof List) {
            for (Object n : (List<?>) v) {
                if (!(n instanceof Number)) {
                    throw new IllegalArgumentException("\"valores\" deve conter apenas números");
                }
                valores.add(((Number) n).intValue());
            }
        } else if (v != null) {
            throw new IllegalArgumentException("\"valores\" deve ser uma lista");
        }
        c.setValores(valores);
        return c;
    }

    private static String texto(Object o) {
        return o == null ? null : o.toString();
    }
}
