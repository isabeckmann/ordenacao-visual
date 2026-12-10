package com.acme.ordenacaovisual;

/**
<<<<<<< HEAD
 * Canal entre o algoritmo (Model) e o Visualizador (Controller/View).
 *
 * Implementado pelo {@link VisualizadorController}. Cada chamada que pode
 * bloquear aplica o delay da velocidade ou espera o "Próximo passo" quando
 * a execução está pausada. Por isso lançam InterruptedException: é assim
 * que o cancelamento chega até o algoritmo.
=======
 * Contrato entre os algoritmos de ordenação e a tela de animação.
 * Os métodos podem bloquear (pausa / passo a passo / delay), por isso
 * lançam InterruptedException quando a ordenação é cancelada.
>>>>>>> stash
 */
public interface VisualizadorCallback {

<<<<<<< HEAD
    /** Duas posições estão sendo comparadas. */
    void onComparar(int indice1, int indice2, int linhaPseudocodigo) throws InterruptedException;

    /**
     * Duas posições trocaram de valor. Informe os valores já trocados,
     * ou seja, o conteúdo de array[indice1] e array[indice2] depois da troca.
     */
    void onTrocar(int indice1, int novoValor1, int indice2, int novoValor2, int linhaPseudocodigo)
            throws InterruptedException;

    /**
     * Uma única posição recebeu um novo valor (deslocamento do InsertionSort,
     * por exemplo, {@code a[j + 1] = a[j]}).
     */
    void onAtribuir(int indice, int novoValor, int linhaPseudocodigo) throws InterruptedException;

    /**
     * Destaca uma linha do pseudocódigo sem mexer nas barras (ex.: início de
     * laço, atualização do índice mínimo no SelectionSort).
     */
    void onDestacarLinha(int linhaPseudocodigo) throws InterruptedException;

    /** A posição já está na sua posição final (pinta a barra de verde). Não bloqueia. */
    void onMarcarOrdenado(int indice);
}
=======
    /** Dois elementos estão sendo comparados.
     * @param indice1
     * @param indice2
     * @param linhaPseudocodigo
     * @throws java.lang.InterruptedException */
    void onComparar(int indice1, int indice2, int linhaPseudocodigo) throws InterruptedException;

    /** Dois valores mudaram de lugar (valores já com a troca aplicada).
     * @param indice1
     * @param novoValor1
     * @param indice2
     * @param novoValor2
     * @param linhaPseudocodigo
     * @throws java.lang.InterruptedException */
    void onTrocar(int indice1, int novoValor1, int indice2, int novoValor2, int linhaPseudocodigo)
            throws InterruptedException;

    /** O elemento do índice chegou à posição definitiva.
     * @param indice */
    void onMarcarOrdenado(int indice);
}
>>>>>>> stash
