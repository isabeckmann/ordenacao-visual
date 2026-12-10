package com.acme.ordenacaovisual;

/**
 * Contrato que todo algoritmo de ordenação do AlgoLab deve seguir.
 *
 * O algoritmo NÃO conhece a interface gráfica: ele apenas ordena o array e
 * avisa o {@link VisualizadorCallback} a cada passo relevante (comparação,
 * troca, atribuição). É o callback que decide como animar e quanto esperar.
 *
 * Implementações (Pessoa 3): BubbleSort, SelectionSort, InsertionSort.
 * Depois de criar a classe, registre-a em {@link CatalogoAlgoritmos}.
 */
public interface AlgoritmoOrdenacao {
<<<<<<< HEAD

    /** Metadados didáticos: nome, Big O, descrição e pseudocódigo. */
    InfoAlgoritmo getInfo();

    /**
     * Ordena o array em ordem crescente, IN-PLACE.
     *
     * Roda numa thread de fundo, nunca na JavaFX Application Thread.
     * Os métodos do callback podem bloquear (pausa / passo a passo) e lançam
     * InterruptedException quando o usuário cancela: basta propagar a exceção.
     *
     * @param array    valores a ordenar (alterados no próprio array)
     * @param callback quem recebe cada passo para animar
     */
=======
    
    InfoAlgoritmo getInfo();
    
>>>>>>> stash
    void ordenar(int[] array, VisualizadorCallback callback) throws InterruptedException;
}
