package com.acme.ordenacaovisual;

import java.util.Arrays;

public class BubbleSort implements AlgoritmoOrdenacao {

    private static final InfoAlgoritmo INFO = new InfoAlgoritmo(
            "Bubble Sort",
            "O(n)",
            "O(n²)",
            "O(n²)",
            "Percorre o array várias vezes comparando pares de elementos vizinhos e trocando-os "
            + "quando estão fora de ordem. A cada passada o maior elemento restante \"flutua\" "
            + "até o fim, onde fica na posição definitiva. Se uma passada não faz nenhuma troca, "
            + "o array já está ordenado e o algoritmo para (por isso o melhor caso é O(n)).",
            Arrays.asList(
                    /* 0 */ "para i de 0 até n-2",
                    /* 1 */ "    trocou ← falso",
                    /* 2 */ "    para j de 0 até n-2-i",
                    /* 3 */ "        se A[j] > A[j+1]",
                    /* 4 */ "            trocar A[j] e A[j+1]",
                    /* 5 */ "            trocou ← verdadeiro",
                    /* 6 */ "    se não trocou: pare"
            ));

    @Override
    public InfoAlgoritmo getInfo() {
        return INFO;
    }

    @Override
    public void ordenar(int[] a, VisualizadorCallback cb) throws InterruptedException {
        int n = a.length;
        for (int i = 0; i < n - 1; i++) {
            boolean trocou = false;
            for (int j = 0; j < n - 1 - i; j++) {
                cb.onComparar(j, j + 1, 3);
                if (a[j] > a[j + 1]) {
                    int tmp = a[j];
                    a[j] = a[j + 1];
                    a[j + 1] = tmp;
                    trocou = true;
                    cb.onTrocar(j, a[j], j + 1, a[j + 1], 4);
                }
            }
            cb.onMarcarOrdenado(n - 1 - i);
            if (!trocou) {
                // nenhuma troca: o restante (0..n-2-i) já está em ordem
                for (int k = 0; k < n - 1 - i; k++) {
                    cb.onMarcarOrdenado(k);
                }
                return;
            }
        }
        if (n > 0) {
            cb.onMarcarOrdenado(0);
        }
    }
}
