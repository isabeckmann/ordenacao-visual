package com.acme.ordenacaovisual;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PrimaryController implements VisualizadorCallback {

    @FXML private ComboBox<String> comboAlgoritmos;
    @FXML private ComboBox<String> comboCenario;
    @FXML private Slider sliderVelocidade;
    @FXML private Slider sliderTamanho;
    @FXML private Button btnGerar;
    @FXML private Button btnOrdenar;
    @FXML private Button btnPausar;
    @FXML private Button btnProximoPasso;

    @FXML private HBox containerBarras;
    @FXML private ListView<String> listPseudocodigo;

    @FXML private Label lblStatus;
    @FXML private Label lblComparacoes;
    @FXML private Label lblTrocas;
    @FXML private Label lblComplexidade;
    @FXML private Label lblDescricao;

    // --- Variáveis de Estado e Dados ---
    private int[] array;
    private Rectangle[] barras;
    private final List<AlgoritmoOrdenacao> algoritmosDisponiveis = new ArrayList<>();

    // --- Variáveis de Controle de Concorrência e Métricas ---
    private Thread threadOrdenacao;
    private final Object lockPausa = new Object();
    private volatile boolean pausado = false;
    private volatile boolean proximoPassoSolicitado = false;
    private volatile boolean cancelado = false;

    private int totalComparacoes = 0;
    private int totalTrocas = 0;

    // --- Cores Padrão ---
    private final Color COR_PADRAO = Color.CORNFLOWERBLUE;
    private final Color COR_COMPARANDO = Color.CRIMSON;
    private final Color COR_TROCANDO = Color.DARKORANGE;
    private final Color COR_ORDENADO = Color.SEAGREEN;

    @FXML
    public void initialize() {
        comboCenario.getItems().addAll("Aleatório", "Quase Ordenado", "Inversamente Ordenado", "Poucos Valores Únicos");
        comboCenario.getSelectionModel().selectFirst();

        carregarAlgoritmos();

        comboAlgoritmos.setOnAction(e -> atualizarPainelDidatico());

        sliderTamanho.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!isOrdenando()) {
                gerarNovoArray();
            }
        });

        atualizarPainelDidatico();
        gerarNovoArray();
        atualizarEstadoBotoes(false);
    }

    private void carregarAlgoritmos() {

        algoritmosDisponiveis.clear();
        algoritmosDisponiveis.add(new BubbleSort());
        algoritmosDisponiveis.add(new SelectionSort());
        algoritmosDisponiveis.add(new InsertionSort());
        algoritmosDisponiveis.add(new MergeSort());
        algoritmosDisponiveis.add(new QuickSort());

        comboAlgoritmos.getItems().clear();
        for (AlgoritmoOrdenacao alg : algoritmosDisponiveis) {
            comboAlgoritmos.getItems().add(alg.getInfo().getNome());
        }
        if (!comboAlgoritmos.getItems().isEmpty()) {
            comboAlgoritmos.getSelectionModel().selectFirst();
        }
    }

    private void atualizarPainelDidatico() {
        int idx = comboAlgoritmos.getSelectionModel().getSelectedIndex();
        if (idx < 0 || idx >= algoritmosDisponiveis.size()) {
            lblDescricao.setText("Nenhum algoritmo registrado ainda.");
            return;
        }

        InfoAlgoritmo info = algoritmosDisponiveis.get(idx).getInfo();
        lblComplexidade.setText(String.format("Melhor: %s | Médio: %s | Pior: %s",
                info.getComplexidadeMelhor(), info.getComplexidadeMedia(), info.getComplexidadePior()));
        lblDescricao.setText(info.getDescricao());

        listPseudocodigo.getItems().setAll(info.getPseudocodigo());
    }


    @FXML
    private void gerarNovoArray() {
        pararExecucaoAtual();

        int tamanho = (int) sliderTamanho.getValue();
        if (tamanho < 5) tamanho = 30; // Fallback caso o slider ainda não tenha valor

        array = new int[tamanho];
        barras = new Rectangle[tamanho];
        containerBarras.getChildren().clear();

        preencherArrayPorCenario(comboCenario.getValue(), tamanho);

        // Calcula largura proporcional para caber bem na tela
        double larguraBarra = Math.max(4.0, (600.0 / tamanho) - 2.0);

        for (int i = 0; i < tamanho; i++) {
            Rectangle rect = new Rectangle(larguraBarra, array[i]);
            rect.setFill(COR_PADRAO);
            rect.setArcWidth(4);
            rect.setArcHeight(4);
            barras[i] = rect;
            containerBarras.getChildren().add(rect);
        }

        resetarMetricas();
        lblStatus.setText("Array gerado. Pronto para ordenar.");
    }

    private void preencherArrayPorCenario(String cenario, int tamanho) {
        Random rand = new Random();
        int alturaMax = 280;
        int alturaMin = 20;

        for (int i = 0; i < tamanho; i++) {
            int valorProporcional = alturaMin + (int) (((double) i / tamanho) * (alturaMax - alturaMin));

            if ("Inversamente Ordenado".equals(cenario)) {
                array[i] = alturaMax - (int) (((double) i / tamanho) * (alturaMax - alturaMin));
            } else if ("Quase Ordenado".equals(cenario)) {
                int ruido = rand.nextInt(30) - 15;
                array[i] = Math.max(alturaMin, Math.min(alturaMax, valorProporcional + ruido));
            } else if ("Poucos Valores Únicos".equals(cenario)) {
                int[] degraus = {40, 100, 160, 220, 280};
                array[i] = degraus[rand.nextInt(degraus.length)];
            } else { // Aleatório
                array[i] = rand.nextInt(alturaMax - alturaMin) + alturaMin;
            }
        }
    }

    @FXML
    private void iniciarOrdenacao() {
        int idx = comboAlgoritmos.getSelectionModel().getSelectedIndex();
        if (idx < 0) {
            lblStatus.setText("Selecione um algoritmo válido antes de iniciar.");
            return;
        }

        AlgoritmoOrdenacao algoritmoSelecionado = algoritmosDisponiveis.get(idx);
        resetarMetricas();
        pausado = false;
        cancelado = false;
        proximoPassoSolicitado = false;
        atualizarEstadoBotoes(true);
        lblStatus.setText("Ordenando com " + algoritmoSelecionado.getInfo().getNome() + "...");

        threadOrdenacao = new Thread(() -> {
            try {
                algoritmoSelecionado.ordenar(array, this);

                if (!cancelado) {
                    Platform.runLater(() -> {
                        for (Rectangle barra : barras) {
                            barra.setFill(COR_ORDENADO);
                        }
                        listPseudocodigo.getSelectionModel().clearSelection();
                        lblStatus.setText("Ordenação concluída com sucesso!");
                    });
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                Platform.runLater(() -> atualizarEstadoBotoes(false));
            }
        });

        threadOrdenacao.setDaemon(true); // Garante que a thread feche se a janela for fechada
        threadOrdenacao.start();
    }

    @FXML
    private void alternarPausa() {
        synchronized (lockPausa) {
            pausado = !pausado;
            btnPausar.setText(pausado ? "Retomar" : "Pausar");
            btnProximoPasso.setDisable(!pausado);
            lblStatus.setText(pausado ? "Execução pausada." : "Executando...");

            if (!pausado) {
                lockPausa.notifyAll(); // Acorda a thread se estava pausada
            }
        }
    }

    @FXML
    private void avancarProximoPasso() {
        synchronized (lockPausa) {
            if (pausado) {
                proximoPassoSolicitado = true;
                lockPausa.notifyAll(); // Libera apenas 1 ciclo do controleDeFluxo()
            }
        }
    }

    // --- Implementação do Contrato VisualizadorCallback ---

    @Override
    public void onComparar(int indice1, int indice2, int linhaPseudocodigo) throws InterruptedException {
        totalComparacoes++;

        Platform.runLater(() -> {
            lblComparacoes.setText(String.valueOf(totalComparacoes));
            destacarLinhaCodigo(linhaPseudocodigo);
            barras[indice1].setFill(COR_COMPARANDO);
            barras[indice2].setFill(COR_COMPARANDO);
        });

        controleDeFluxo();

        Platform.runLater(() -> {
            if (barras[indice1].getFill() == COR_COMPARANDO) barras[indice1].setFill(COR_PADRAO);
            if (barras[indice2].getFill() == COR_COMPARANDO) barras[indice2].setFill(COR_PADRAO);
        });
    }

    @Override
    public void onTrocar(int indice1, int novoValor1, int indice2, int novoValor2, int linhaPseudocodigo) throws InterruptedException {
        totalTrocas++;

        Platform.runLater(() -> {
            lblTrocas.setText(String.valueOf(totalTrocas));
            destacarLinhaCodigo(linhaPseudocodigo);

            barras[indice1].setFill(COR_TROCANDO);
            barras[indice2].setFill(COR_TROCANDO);
            barras[indice1].setHeight(novoValor1);
            barras[indice2].setHeight(novoValor2);
        });

        controleDeFluxo();

        Platform.runLater(() -> {
            if (barras[indice1].getFill() == COR_TROCANDO) barras[indice1].setFill(COR_PADRAO);
            if (barras[indice2].getFill() == COR_TROCANDO) barras[indice2].setFill(COR_PADRAO);
        });
    }

    @Override
    public void onMarcarOrdenado(int indice) {
        Platform.runLater(() -> {
            if (indice >= 0 && indice < barras.length) {
                barras[indice].setFill(COR_ORDENADO);
            }
        });
    }

    // --- Métodos Auxiliares de Sincronização e UI ---

    private void controleDeFluxo() throws InterruptedException {
        if (cancelado || Thread.currentThread().isInterrupted()) {
            throw new InterruptedException("Ordenação cancelada pelo usuário.");
        }

        synchronized (lockPausa) {
            while (pausado && !proximoPassoSolicitado && !cancelado) {
                lockPausa.wait();
            }
            if (proximoPassoSolicitado) {
                proximoPassoSolicitado = false; // Consome o passo e volta a aguardar
            }
        }

        // Se não estiver em modo passo a passo, aplica o delay do slider
        if (!pausado) {
            long delay = (long) (205 - sliderVelocidade.getValue());
            Thread.sleep(Math.max(1, delay));
        }
    }

    private void pararExecucaoAtual() {
        cancelado = true;
        synchronized (lockPausa) {
            pausado = false;
            lockPausa.notifyAll();
        }
        if (threadOrdenacao == null || !threadOrdenacao.isAlive()) {
        } else {
            threadOrdenacao.interrupt();
        }
    }

    private void destacarLinhaCodigo(int linha) {
        if (linha >= 0 && linha < listPseudocodigo.getItems().size()) {
            listPseudocodigo.getSelectionModel().select(linha);
            listPseudocodigo.scrollTo(linha);
        }
    }
    
   private void resetarMetricas() {
        totalComparacoes = 0;
        totalTrocas = 0;
        lblComparacoes.setText("0");
        lblTrocas.setText("0");
    }

    private boolean isOrdenando() {
        return threadOrdenacao != null && threadOrdenacao.isAlive();
    }

    private void atualizarEstadoBotoes(boolean ordenando) {
        btnOrdenar.setDisable(ordenando);
        btnPausar.setDisable(!ordenando);
        btnProximoPasso.setDisable(true);
        comboAlgoritmos.setDisable(ordenando);
        comboCenario.setDisable(ordenando);
        sliderTamanho.setDisable(ordenando);

        if (!ordenando) {
            pausado = false;
            btnPausar.setText("Pausar");
        }
    }
} 
    
