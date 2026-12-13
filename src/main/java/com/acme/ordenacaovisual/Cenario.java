package com.acme.ordenacaovisual;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Model: um cenário de teste salvo na API (título, algoritmo recomendado,
 * lista de valores, dificuldade, descrição e e-mail do autor).
 *
 * Não conhece a interface nem o HTTP: a conversão para JSON fica no
 * {@link com.acme.ordenacaovisual.api.CenarioApiService}.
 */
public class Cenario {

    /** null enquanto o cenário ainda não foi salvo na API. */
    private Long id;
    private String titulo;
    private String algoritmo;
    private List<Integer> valores;
    private String dificuldade;
    private String descricao;
    private String emailAutor;

    public Cenario() {
        this.valores = new ArrayList<>();
    }

    public Cenario(Long id, String titulo, String algoritmo, List<Integer> valores,
                   String dificuldade, String descricao, String emailAutor) {
        this.id = id;
        this.titulo = titulo;
        this.algoritmo = algoritmo;
        this.valores = valores == null ? new ArrayList<>() : new ArrayList<>(valores);
        this.dificuldade = dificuldade;
        this.descricao = descricao;
        this.emailAutor = emailAutor;
    }

    /** Cópia independente (usada pela API simulada para não compartilhar listas). */
    public Cenario copiar() {
        return new Cenario(id, titulo, algoritmo, valores, dificuldade, descricao, emailAutor);
    }

    // ------------------------------------------------------------------
    // Conversões da lista de valores
    // ------------------------------------------------------------------

    /**
     * Converte o texto digitado no formulário ("5, 3, 8") em lista de inteiros.
     * Deve ser chamado depois do {@link ValidadorCenario#validarValores(String)}.
     */
    public static List<Integer> valoresDoTexto(String texto) {
        List<Integer> lista = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            return lista;
        }
        for (String parte : texto.split(",")) {
            lista.add(Integer.parseInt(parte.trim()));
        }
        return lista;
    }

    /** "5, 3, 8, 1, 9" — formato usado no campo do formulário. */
    public String getValoresComoTexto() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valores.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(valores.get(i));
        }
        return sb.toString();
    }

    /** Array primitivo para o Visualizador. */
    public int[] getValoresComoArray() {
        int[] array = new int[valores.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = valores.get(i);
        }
        return array;
    }

    // ------------------------------------------------------------------
    // Getters e setters
    // ------------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getAlgoritmo() { return algoritmo; }
    public void setAlgoritmo(String algoritmo) { this.algoritmo = algoritmo; }

    public List<Integer> getValores() { return Collections.unmodifiableList(valores); }
    public void setValores(List<Integer> valores) {
        this.valores = valores == null ? new ArrayList<>() : new ArrayList<>(valores);
    }

    public String getDificuldade() { return dificuldade; }
    public void setDificuldade(String dificuldade) { this.dificuldade = dificuldade; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getEmailAutor() { return emailAutor; }
    public void setEmailAutor(String emailAutor) { this.emailAutor = emailAutor; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cenario)) return false;
        Cenario outro = (Cenario) o;
        return id != null && id.equals(outro.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return titulo;
    }
}
