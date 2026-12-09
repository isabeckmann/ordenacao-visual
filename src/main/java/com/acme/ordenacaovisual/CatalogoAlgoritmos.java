package com.acme.ordenacaovisual;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Ponto único de registro dos algoritmos disponíveis no app.
 *
 * O Visualizador (combo de algoritmos) e as outras telas (combo do formulário
 * e filtro da lista de cenários) leem daqui, então todas mostram os mesmos
 * nomes.
 *
 * PESSOA 3: ao terminar cada algoritmo, basta adicioná-lo em {@link #criar()}.
 */
public final class CatalogoAlgoritmos {

    private static final List<AlgoritmoOrdenacao> ALGORITMOS = criar();

    private CatalogoAlgoritmos() { }

    private static List<AlgoritmoOrdenacao> criar() {
        List<AlgoritmoOrdenacao> lista = new ArrayList<>();
        // TODO (Pessoa 3): registrar os algoritmos aqui, por exemplo:
        // lista.add(new BubbleSort());
        // lista.add(new SelectionSort());
        // lista.add(new InsertionSort());
        return Collections.unmodifiableList(lista);
    }

    /** Todos os algoritmos registrados, na ordem em que aparecem na tela. */
    public static List<AlgoritmoOrdenacao> todos() {
        return ALGORITMOS;
    }

    /** Apenas os nomes, útil para preencher ComboBox de outras telas. */
    public static List<String> nomes() {
        List<String> nomes = new ArrayList<>();
        for (AlgoritmoOrdenacao alg : ALGORITMOS) {
            nomes.add(alg.getInfo().getNome());
        }
        return nomes;
    }

    /** Busca por nome, ignorando maiúsculas/minúsculas e espaços nas pontas. */
    public static Optional<AlgoritmoOrdenacao> porNome(String nome) {
        if (nome == null) {
            return Optional.empty();
        }
        String alvo = nome.trim();
        for (AlgoritmoOrdenacao alg : ALGORITMOS) {
            if (alg.getInfo().getNome().equalsIgnoreCase(alvo)) {
                return Optional.of(alg);
            }
        }
        return Optional.empty();
    }
}
