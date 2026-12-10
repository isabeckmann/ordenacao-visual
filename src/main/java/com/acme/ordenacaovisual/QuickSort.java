package com.acme.ordenacaovisual;

import java.util.Arrays;

public class QuickSort implements AlgoritmoOrdenacao {

    private static final InfoAlgoritmo INFO = new InfoAlgoritmo(
            "Quick Sort",
            "O(n log n)",
            "O(n log n)",
            "O(n²)",
            "Escolhe um pivô (aqui, o último elemento) e particiona o array: elementos menores ou "
            + "iguais ao pivô ficam à esquerda e os maiores à direita. O pivô fica então na sua "
            + "posição definitiva, e o processo se repete recursivamente nos dois lados. O pior "
            + "caso (O(n²)) ocorre quando as partições ficam muito desbalanceadas, por exemplo "
            + "em arrays já ordenados com esse pivô.",
            Arrays.asList(
                    /*  0 */ "quickSort(A, ini, fim)",
                    /*  1 */ "    se ini < fim",
                    /*  2 */ "        p ← particionar(A, ini, fim)",
                    /*  3 */ "        quickSort(A, ini, p-1)",
                    /*  4 */ "        quickSort(A, p+1, fim)",
                    /*  5 */ "particionar(A, ini, fim)",
                    /*  6 */ "    pivo ← A[fim]; i ← ini - 1",
                    /*  7 */ "    para j de ini até fim-1",
                    /*  8 */ "        se A[j] ≤ pivo",
                    /*  9 */ "            i ← i + 1",
                    /* 10 */ "            trocar A[i] e A[j]",
                    /* 11 */ "    trocar A[i+1] e A[fim]",
                    /* 12 */ "    retorne i + 1"
            ));

    @Override
    public InfoAlgoritmo getInfo() {
        return INFO;
    }

    @Override
    public void ordenar(int[] a, VisualizadorCallback cb) throws InterruptedException {
        quickSort(a, 0, a.length - 1, cb);
    }

    private void quickSort(int[] a, int ini, int fim, VisualizadorCallback cb) throws InterruptedException {
        if (ini < fim) {
            int p = particionar(a, ini, fim, cb);
            cb.onMarcarOrdenado(p);
            quickSort(a, ini, p - 1, cb);
            quickSort(a, p + 1, fim, cb);
        } else if (ini == fim) {
            cb.onMarcarOrdenado(ini); // partição de 1 elemento já está no lugar
        }
    }

    private int particionar(int[] a, int ini, int fim, VisualizadorCallback cb) throws InterruptedException {
        int pivo = a[fim];
        int i = ini - 1;
        for (int j = ini; j < fim; j++) {
            cb.onComparar(j, fim, 8);
            if (a[j] <= pivo) {
                i++;
                if (i != j) {
                    trocar(a, i, j, 10, cb);
                }
            }
        }
        if (i + 1 != fim) {
            trocar(a, i + 1, fim, 11, cb);
        }
        return i + 1;
    }

    private void trocar(int[] a, int x, int y, int linha, VisualizadorCallback cb) throws InterruptedException {
        int tmp = a[x];
        a[x] = a[y];
        a[y] = tmp;
        cb.onTrocar(x, a[x], y, a[y], linha);
    }
}
