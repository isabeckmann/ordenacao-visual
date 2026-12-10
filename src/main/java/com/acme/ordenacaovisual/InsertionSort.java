package com.acme.ordenacaovisual;

import java.util.Arrays;

public class InsertionSort implements AlgoritmoOrdenacao {

    private static final InfoAlgoritmo INFO = new InfoAlgoritmo(
            "Insertion Sort",
            "O(n)",
            "O(n²)",
            "O(n²)",
            "Mantém um prefixo ordenado no início do array. Para cada novo elemento, ele é "
            + "\"empurrado\" para a esquerda, trocando com o vizinho maior, até encontrar sua "
            + "posição dentro do prefixo ordenado (como ordenar cartas na mão). É muito rápido "
            + "em arrays quase ordenados.",
            Arrays.asList(
                    /* 0 */ "para i de 1 até n-1",
                    /* 1 */ "    j ← i",
                    /* 2 */ "    enquanto j > 0 e A[j-1] > A[j]",
                    /* 3 */ "        trocar A[j-1] e A[j]",
                    /* 4 */ "        j ← j - 1"
            ));

    @Override
    public InfoAlgoritmo getInfo() {
        return INFO;
    }

    @Override
    public void ordenar(int[] a, VisualizadorCallback cb) throws InterruptedException {
        int n = a.length;
        for (int i = 1; i < n; i++) {
            int j = i;
            while (j > 0) {
                cb.onComparar(j - 1, j, 2);
                if (a[j - 1] <= a[j]) {
                    break;
                }
                int tmp = a[j - 1];
                a[j - 1] = a[j];
                a[j] = tmp;
                cb.onTrocar(j - 1, a[j - 1], j, a[j], 3);
                j--;
            }
        }
        // Só no final cada elemento está garantidamente na posição definitiva.
        for (int k = 0; k < n; k++) {
            cb.onMarcarOrdenado(k);
        }
    }
}
