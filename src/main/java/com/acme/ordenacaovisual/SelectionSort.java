package com.acme.ordenacaovisual;

import java.util.Arrays;

public class SelectionSort implements AlgoritmoOrdenacao {

    private static final InfoAlgoritmo INFO = new InfoAlgoritmo(
            "Selection Sort",
            "O(n²)",
            "O(n²)",
            "O(n²)",
            "Em cada passada procura o menor elemento da parte ainda não ordenada e o troca com "
            + "o primeiro elemento dessa parte. Assim, o prefixo ordenado cresce uma posição por "
            + "passada. Faz sempre o mesmo número de comparações, independentemente da entrada, "
            + "mas realiza no máximo n-1 trocas.",
            Arrays.asList(
                    /* 0 */ "para i de 0 até n-2",
                    /* 1 */ "    min ← i",
                    /* 2 */ "    para j de i+1 até n-1",
                    /* 3 */ "        se A[j] < A[min]",
                    /* 4 */ "            min ← j",
                    /* 5 */ "    se min ≠ i",
                    /* 6 */ "        trocar A[i] e A[min]"
            ));

    @Override
    public InfoAlgoritmo getInfo() {
        return INFO;
    }

    @Override
    public void ordenar(int[] a, VisualizadorCallback cb) throws InterruptedException {
        int n = a.length;
        for (int i = 0; i < n - 1; i++) {
            int min = i;
            for (int j = i + 1; j < n; j++) {
                cb.onComparar(j, min, 3);
                if (a[j] < a[min]) {
                    min = j;
                }
            }
            if (min != i) {
                int tmp = a[i];
                a[i] = a[min];
                a[min] = tmp;
                cb.onTrocar(i, a[i], min, a[min], 6);
            }
            cb.onMarcarOrdenado(i);
        }
        if (n > 0) {
            cb.onMarcarOrdenado(n - 1);
        }
    }
}
