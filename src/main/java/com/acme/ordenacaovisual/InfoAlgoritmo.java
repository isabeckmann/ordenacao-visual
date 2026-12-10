package com.acme.ordenacaovisual;

<<<<<<< HEAD
import java.util.Collections;
import java.util.List;

/**
 * Metadados didáticos de um algoritmo, exibidos no painel lateral do
 * Visualizador. Objeto imutável.
 *
 * O índice de cada linha em {@code pseudocodigo} é o número usado no
 * parâmetro {@code linhaPseudocodigo} do {@link VisualizadorCallback}
 * (primeira linha = 0).
 */
public final class InfoAlgoritmo {

    private final String nome;
    private final String complexidadeMelhor;
    private final String complexidadeMedia;
    private final String complexidadePior;
    private final String descricao;
    private final List<String> pseudocodigo;

    public InfoAlgoritmo(String nome,
                         String complexidadeMelhor,
                         String complexidadeMedia,
                         String complexidadePior,
                         String descricao,
                         List<String> pseudocodigo) {
        this.nome = nome;
        this.complexidadeMelhor = complexidadeMelhor;
        this.complexidadeMedia = complexidadeMedia;
        this.complexidadePior = complexidadePior;
        this.descricao = descricao;
        this.pseudocodigo = pseudocodigo == null
                ? Collections.emptyList()
                : List.copyOf(pseudocodigo);
    }

    public String getNome() { return nome; }
    public String getComplexidadeMelhor() { return complexidadeMelhor; }
    public String getComplexidadeMedia() { return complexidadeMedia; }
    public String getComplexidadePior() { return complexidadePior; }
    public String getDescricao() { return descricao; }
    public List<String> getPseudocodigo() { return pseudocodigo; }

    @Override
    public String toString() { return nome; }
=======
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class InfoAlgoritmo {

    private final String nome;
    private final String complexidadeMelhor;
    private final String complexidadeMedia;
    private final String complexidadePior;
    private final String descricao;
    private final List<String> pseudocodigo;

    public InfoAlgoritmo(String nome, String complexidadeMelhor, String complexidadeMedia,
                         String complexidadePior, String descricao, List<String> pseudocodigo) {
        this.nome = nome;
        this.complexidadeMelhor = complexidadeMelhor;
        this.complexidadeMedia = complexidadeMedia;
        this.complexidadePior = complexidadePior;
        this.descricao = descricao;
        this.pseudocodigo = Collections.unmodifiableList(new ArrayList<>(pseudocodigo));
    }

    public String getNome() { return nome; }
    public String getComplexidadeMelhor() { return complexidadeMelhor; }
    public String getComplexidadeMedia() { return complexidadeMedia; }
    public String getComplexidadePior() { return complexidadePior; }
    public String getDescricao() { return descricao; }
    public List<String> getPseudocodigo() { return pseudocodigo; }
>>>>>>> stash
}

