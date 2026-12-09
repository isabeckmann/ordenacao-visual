package com.acme.ordenacaovisual;

/**
 * Canal entre o algoritmo (Model) e o Visualizador (Controller/View).
 *
 * Implementado pelo {@link VisualizadorController}. Cada chamada que pode
 * bloquear aplica o delay da velocidade ou espera o "Próximo passo" quando
 * a execução está pausada. Por isso lançam InterruptedException: é assim
 * que o cancelamento chega até o algoritmo.
 */
public interface VisualizadorCallback {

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
