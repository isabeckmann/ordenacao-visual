package com.acme.ordenacaovisual;

import java.util.Arrays;

public class MergeSort implements AlgoritmoOrdenacao {

    private static final InfoAlgoritmo INFO = new InfoAlgoritmo(
            "Merge Sort",
            "O(n log n)",
            "O(n log n)",
            "O(n log n)",
            "Usa divisão e conquista: divide o array ao meio, ordena cada metade recursivamente "
            + "e depois intercala (merge) as duas metades ordenadas em uma só. Garante O(n log n) "
            + "em todos os casos, mas precisa de um array auxiliar de tamanho n. Na animação, "
            + "cada escrita de volta no array aparece como uma \"troca\".",
            Arrays.asList(
                    /*  0 */ "mergeSort(A, esq, dir)",
                    /*  1 */ "    se esq ≥ dir: retorne",
                    /*  2 */ "    meio ← (esq + dir) / 2",
                    /*  3 */ "    mergeSort(A, esq, meio)",
                    /*  4 */ "    mergeSort(A, meio+1, dir)",
                    /*  5 */ "    intercalar(A, esq, meio, dir)",
                    /*  6 */ "intercalar(A, esq, meio, dir)",
                    /*  7 */ "    aux ← cópia de A[esq..dir]",
                    /*  8 */ "    i ← esq; j ← meio+1; k ← esq",
                    /*  9 */ "    enquanto i ≤ meio e j ≤ dir",
                    /* 10 */ "        se aux[i] ≤ aux[j]",
                    /* 11 */ "            A[k] ← aux[i]; i ← i+1",
                    /* 12 */ "        senão",
                    /* 13 */ "            A[k] ← aux[j]; j ← j+1",
                    /* 14 */ "        k ← k + 1",
                    /* 15 */ "    copiar o que sobrou de aux para A"
            ));

    @Override
    public InfoAlgoritmo getInfo() {
        return INFO;
    }

    @Override
    public void ordenar(int[] a, VisualizadorCallback cb) throws InterruptedException {
        if (a.length == 0) {
            return;
        }
        int[] aux = new int[a.length];
        mergeSort(a, aux, 0, a.length - 1, cb);
    }

    private void mergeSort(int[] a, int[] aux, int esq, int dir, VisualizadorCallback cb)
            throws InterruptedException {
        if (esq >= dir) {
            if (esq == dir && a.length == 1) {
                cb.onMarcarOrdenado(esq);
            }
            return;
        }
        int meio = (esq + dir) / 2;
        mergeSort(a, aux, esq, meio, cb);
        mergeSort(a, aux, meio + 1, dir, cb);
        intercalar(a, aux, esq, meio, dir, cb);
    }

    private void intercalar(int[] a, int[] aux, int esq, int meio, int dir, VisualizadorCallback cb)
            throws InterruptedException {
        System.arraycopy(a, esq, aux, esq, dir - esq + 1);
        // Na última intercalação (array inteiro) cada posição escrita já é definitiva.
        boolean ultima = (esq == 0 && dir == a.length - 1);

        int i = esq, j = meio + 1, k = esq;
        while (i <= meio && j <= dir) {
            cb.onComparar(i, j, 10);
            if (aux[i] <= aux[j]) {
                a[k] = aux[i++];
                cb.onTrocar(k, a[k], k, a[k], 11);
            } else {
                a[k] = aux[j++];
                cb.onTrocar(k, a[k], k, a[k], 13);
            }
            if (ultima) cb.onMarcarOrdenado(k);
            k++;
        }
        while (i <= meio) {
            a[k] = aux[i++];
            cb.onTrocar(k, a[k], k, a[k], 15);
            if (ultima) cb.onMarcarOrdenado(k);
            k++;
        }
        while (j <= dir) {
            a[k] = aux[j++];
            cb.onTrocar(k, a[k], k, a[k], 15);
            if (ultima) cb.onMarcarOrdenado(k);
            k++;
        }
    }
}
