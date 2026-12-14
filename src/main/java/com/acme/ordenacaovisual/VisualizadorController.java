package com.acme.ordenacaovisual;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Controller da Tela 1 (visualizador.fxml): o motor de animação.
 *
 * Concorrência:
 * - O algoritmo roda numa thread de fundo (daemon), nunca na JavaFX
 *   Application Thread, para a janela não congelar.
 * - Toda alteração visual volta para a thread da UI via Platform.runLater().
 * - Pausa e "Próximo passo" usam wait/notifyAll sobre {@code lockPausa}.
 * - Cancelamento: cada execução é identificada pela própria Thread. Quando o
 *   usuário gera um novo array (ou carrega um cenário), a thread antiga é
 *   interrompida e deixa de ser a "dona"; qualquer callback atrasado dela é
 *   ignorado, então nunca pinta as barras do array novo.
 */
public class VisualizadorController implements VisualizadorCallback, TelaController {

    @FXML private ComboBox<String> comboAlgoritmos;
    @FXML private ComboBox<String> comboCenario;
    @FXML private Slider sliderVelocidade;
    @FXML private Slider sliderTamanho;
    @FXML private Label lblValorTamanho;
    @FXML private Label lblValorVelocidade;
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

    // --- Cenários gerados localmente (funcionam offline) ---
    private static final String CENARIO_ALEATORIO = "Aleatório";
    private static final String CENARIO_QUASE_ORDENADO = "Quase Ordenado";
    private static final String CENARIO_INVERSO = "Inversamente Ordenado";
    private static final String CENARIO_POUCOS_UNICOS = "Poucos Valores Únicos";

    private static final int TAMANHO_PADRAO = 30;
    private static final double LARGURA_AREA_BARRAS = 600.0;

    // --- Variáveis de Estado e Dados ---
    private int[] array;
    private Rectangle[] barras;
    private final List<AlgoritmoOrdenacao> algoritmosDisponiveis = new ArrayList<>();

    /** Evita que mexer no slider por código gere um array aleatório novo. */
    private boolean ajustandoSliderPorCodigo = false;

    // --- Variáveis de Controle de Concorrência e Métricas ---
    /** Thread "dona" da execução atual; null quando nada está rodando. */
    private volatile Thread threadOrdenacao;
    private final Object lockPausa = new Object();
    private volatile boolean pausado = false;
    private volatile boolean proximoPassoSolicitado = false;
    /** Delay entre passos (ms). Lido pela thread de fundo, por isso volatile. */
    private volatile long delayMs = 105;

    private int totalComparacoes = 0;
    private int totalTrocas = 0;

    // --- Cores Padrão ---
    // Cores com contraste mínimo de 3:1 contra o fundo branco (WCAG 1.4.11)
    private static final Color COR_PADRAO = Color.web("#db2777");     // rosa
    private static final Color COR_COMPARANDO = Color.web("#7c3aed"); // roxo
    private static final Color COR_TROCANDO = Color.web("#d97706");   // laranja
    private static final Color COR_ORDENADO = Color.web("#16a34a");   // verde

    @FXML
    public void initialize() {
        comboCenario.getItems().addAll(CENARIO_ALEATORIO, CENARIO_QUASE_ORDENADO,
                CENARIO_INVERSO, CENARIO_POUCOS_UNICOS);
        comboCenario.getSelectionModel().selectFirst();

        carregarAlgoritmos();

        comboAlgoritmos.setOnAction(e -> atualizarPainelDidatico());
        comboCenario.setOnAction(e -> {
            if (!isOrdenando()) {
                gerarNovoArray();
            }
        });

        sliderTamanho.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!ajustandoSliderPorCodigo && !isOrdenando()
                    && oldVal.intValue() != newVal.intValue()) {
                gerarNovoArray();
            }
        });

        atualizarDelay();
        sliderVelocidade.valueProperty().addListener((obs, oldVal, newVal) -> atualizarDelay());

        // Mostra o valor atual ao lado de cada slider
        if (lblValorTamanho != null) {
            lblValorTamanho.textProperty().bind(sliderTamanho.valueProperty().asString("%.0f"));
        }
        if (lblValorVelocidade != null) {
            lblValorVelocidade.textProperty().bind(Bindings.format("%.0f%%",
                    sliderVelocidade.valueProperty().divide(sliderVelocidade.getMax()).multiply(100)));
        }

        atualizarPainelDidatico();
        gerarNovoArray();
        atualizarEstadoBotoes(false);
    }

    private void carregarAlgoritmos() {
        algoritmosDisponiveis.clear();
        algoritmosDisponiveis.addAll(CatalogoAlgoritmos.todos());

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
            lblComplexidade.setText("");
            lblDescricao.setText("Nenhum algoritmo registrado ainda.");
            listPseudocodigo.getItems().clear();
            return;
        }

        InfoAlgoritmo info = algoritmosDisponiveis.get(idx).getInfo();
        lblComplexidade.setText(String.format("Melhor: %s | Médio: %s | Pior: %s",
                info.getComplexidadeMelhor(), info.getComplexidadeMedia(), info.getComplexidadePior()));
        lblDescricao.setText(info.getDescricao());

        listPseudocodigo.getItems().setAll(info.getPseudocodigo());
    }

    private void atualizarDelay() {
        // Slider de 5 a 200: quanto mais à direita, mais rápido (200 ms -> 5 ms).
        delayMs = Math.max(1, (long) (205 - sliderVelocidade.getValue()));
    }

    // ------------------------------------------------------------------
    // Geração e carregamento de dados
    // ------------------------------------------------------------------

    @FXML
    private void gerarNovoArray() {
        pararExecucaoAtual();

        int tamanho = (int) sliderTamanho.getValue();
        if (tamanho < 5) tamanho = TAMANHO_PADRAO; // Fallback caso o slider ainda não tenha valor

        int[] novo = new int[tamanho];
        preencherArrayPorCenario(novo, comboCenario.getValue());
        desenharBarras(novo);

        lblStatus.setText("Array gerado. Pronto para ordenar.");
    }

    /**
     * Recebe um cenário vindo da API (via MainController) e desenha as barras.
     * Retorna false se os dados forem inválidos para o simulador.
     */
    public boolean carregarCenario(String titulo, String nomeAlgoritmo, int[] valores) {
        if (valores == null || valores.length == 0) {
            lblStatus.setText("Cenário sem valores: nada para carregar.");
            return false;
        }
        for (int v : valores) {
            if (v <= 0) {
                lblStatus.setText("Cenário inválido: os valores devem ser positivos.");
                return false;
            }
        }

        pararExecucaoAtual();

        // Seleciona o algoritmo recomendado, se ele existir no catálogo.
        if (nomeAlgoritmo != null) {
            for (int i = 0; i < algoritmosDisponiveis.size(); i++) {
                if (algoritmosDisponiveis.get(i).getInfo().getNome().equalsIgnoreCase(nomeAlgoritmo.trim())) {
                    comboAlgoritmos.getSelectionModel().select(i);
                    atualizarPainelDidatico();
                    break;
                }
            }
        }

        // Ajusta o slider para refletir o tamanho, sem disparar nova geração.
        ajustandoSliderPorCodigo = true;
        try {
            sliderTamanho.setValue(Math.max(sliderTamanho.getMin(),
                    Math.min(sliderTamanho.getMax(), valores.length)));
        } finally {
            ajustandoSliderPorCodigo = false;
        }

        desenharBarras(valores.clone());
        atualizarEstadoBotoes(false);

        String nome = (titulo == null || titulo.isBlank()) ? "sem título" : titulo.trim();
        lblStatus.setText("Cenário \"" + nome + "\" carregado da API ("
                + valores.length + " valores). Pronto para ordenar.");
        return true;
    }

    private void desenharBarras(int[] valores) {
        array = valores;
        barras = new Rectangle[valores.length];
        containerBarras.getChildren().clear();

        // Calcula largura proporcional para caber bem na tela
        double larguraBarra = Math.max(4.0, (LARGURA_AREA_BARRAS / valores.length) - 2.0);

        for (int i = 0; i < valores.length; i++) {
            Rectangle rect = new Rectangle(larguraBarra, valores[i]);
            rect.setFill(COR_PADRAO);
            rect.setArcWidth(8);
            rect.setArcHeight(8);
            barras[i] = rect;
            containerBarras.getChildren().add(rect);
        }

        resetarMetricas();
        listPseudocodigo.getSelectionModel().clearSelection();
    }

    private void preencherArrayPorCenario(int[] destino, String cenario) {
        Random rand = new Random();
        int tamanho = destino.length;
        int alturaMax = 280;
        int alturaMin = 20;

        for (int i = 0; i < tamanho; i++) {
            int valorProporcional = alturaMin + (int) (((double) i / tamanho) * (alturaMax - alturaMin));

            if (CENARIO_INVERSO.equals(cenario)) {
                destino[i] = alturaMax - (int) (((double) i / tamanho) * (alturaMax - alturaMin));
            } else if (CENARIO_QUASE_ORDENADO.equals(cenario)) {
                int ruido = rand.nextInt(30) - 15;
                destino[i] = Math.max(alturaMin, Math.min(alturaMax, valorProporcional + ruido));
            } else if (CENARIO_POUCOS_UNICOS.equals(cenario)) {
                int[] degraus = {40, 100, 160, 220, 280};
                destino[i] = degraus[rand.nextInt(degraus.length)];
            } else { // Aleatório
                destino[i] = rand.nextInt(alturaMax - alturaMin) + alturaMin;
            }
        }
    }

    // ------------------------------------------------------------------
    // Execução: iniciar, pausar, passo a passo
    // ------------------------------------------------------------------

    @FXML
    private void iniciarOrdenacao() {
        if (isOrdenando()) {
            return;
        }
        int idx = comboAlgoritmos.getSelectionModel().getSelectedIndex();
        if (idx < 0 || idx >= algoritmosDisponiveis.size()) {
            lblStatus.setText("Selecione um algoritmo válido antes de iniciar.");
            return;
        }

        AlgoritmoOrdenacao algoritmoSelecionado = algoritmosDisponiveis.get(idx);
        String nome = algoritmoSelecionado.getInfo().getNome();

        // Recomeça com as barras na cor padrão (caso já tenha sido ordenado antes).
        for (Rectangle barra : barras) {
            barra.setFill(COR_PADRAO);
        }
        resetarMetricas();
        synchronized (lockPausa) {
            pausado = false;
            proximoPassoSolicitado = false;
        }
        lblStatus.setText("Ordenando com " + nome + "...");

        final int[] dados = array;
        Thread t = new Thread(() -> executarOrdenacao(algoritmoSelecionado, dados), "ordenacao-" + nome);
        t.setDaemon(true); // Garante que a thread feche se a janela for fechada
        threadOrdenacao = t;
        atualizarEstadoBotoes(true);
        t.start();
    }

    /** Corpo da thread de fundo. */
    private void executarOrdenacao(AlgoritmoOrdenacao algoritmo, int[] dados) {
        final Thread eu = Thread.currentThread();
        try {
            algoritmo.ordenar(dados, this);

            Platform.runLater(() -> {
                if (threadOrdenacao != eu) return; // execução foi substituída
                for (Rectangle barra : barras) {
                    barra.setFill(COR_ORDENADO);
                }
                listPseudocodigo.getSelectionModel().clearSelection();
                lblStatus.setText("Ordenação concluída com sucesso! "
                        + totalComparacoes + " comparações e " + totalTrocas + " trocas.");
            });
        } catch (InterruptedException e) {
            // Cancelado pelo usuário: comportamento esperado.
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            // Erro dentro do algoritmo: avisa sem derrubar a aplicação.
            Platform.runLater(() -> {
                if (threadOrdenacao != eu) return;
                lblStatus.setText("Erro durante a ordenação: " + e.getMessage());
            });
            e.printStackTrace();
        } finally {
            Platform.runLater(() -> {
                if (threadOrdenacao == eu) {
                    threadOrdenacao = null;
                    atualizarEstadoBotoes(false);
                }
            });
        }
    }

    @FXML
    private void alternarPausa() {
        if (!isOrdenando()) {
            return;
        }
        synchronized (lockPausa) {
            pausado = !pausado;
            if (!pausado) {
                proximoPassoSolicitado = false;
                lockPausa.notifyAll(); // Acorda a thread se estava pausada
            }
        }
        btnPausar.setText(pausado ? "Retomar" : "Pausar");
        btnProximoPasso.setDisable(!pausado);
        lblStatus.setText(pausado
                ? "Execução pausada. Use \"Próximo passo\" para avançar."
                : "Executando...");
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

    // ------------------------------------------------------------------
    // Implementação do Contrato VisualizadorCallback (thread de fundo)
    // ------------------------------------------------------------------

    @Override
    public void onComparar(int indice1, int indice2, int linhaPseudocodigo) throws InterruptedException {
        verificarCancelamento();
        final Thread eu = Thread.currentThread();
        final int comparacoes = ++totalComparacoes;

        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            lblComparacoes.setText(String.valueOf(comparacoes));
            destacarLinhaCodigo(linhaPseudocodigo);
            pintar(indice1, COR_COMPARANDO);
            pintar(indice2, COR_COMPARANDO);
        });

        controleDeFluxo();

        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            restaurarSe(indice1, COR_COMPARANDO);
            restaurarSe(indice2, COR_COMPARANDO);
        });
    }

    @Override
    public void onTrocar(int indice1, int novoValor1, int indice2, int novoValor2, int linhaPseudocodigo)
            throws InterruptedException {
        verificarCancelamento();
        final Thread eu = Thread.currentThread();
        final int trocas = ++totalTrocas;

        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            lblTrocas.setText(String.valueOf(trocas));
            destacarLinhaCodigo(linhaPseudocodigo);
            pintar(indice1, COR_TROCANDO);
            pintar(indice2, COR_TROCANDO);
            definirAltura(indice1, novoValor1);
            definirAltura(indice2, novoValor2);
        });

        controleDeFluxo();

        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            restaurarSe(indice1, COR_TROCANDO);
            restaurarSe(indice2, COR_TROCANDO);
        });
    }

    @Override
    public void onAtribuir(int indice, int novoValor, int linhaPseudocodigo) throws InterruptedException {
        verificarCancelamento();
        final Thread eu = Thread.currentThread();
        final int trocas = ++totalTrocas; // cada escrita conta como movimentação

        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            lblTrocas.setText(String.valueOf(trocas));
            destacarLinhaCodigo(linhaPseudocodigo);
            pintar(indice, COR_TROCANDO);
            definirAltura(indice, novoValor);
        });

        controleDeFluxo();

        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            restaurarSe(indice, COR_TROCANDO);
        });
    }

    @Override
    public void onDestacarLinha(int linhaPseudocodigo) throws InterruptedException {
        verificarCancelamento();
        final Thread eu = Thread.currentThread();
        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            destacarLinhaCodigo(linhaPseudocodigo);
        });
        controleDeFluxo();
    }

    @Override
    public void onMarcarOrdenado(int indice) {
        final Thread eu = Thread.currentThread();
        Platform.runLater(() -> {
            if (threadOrdenacao != eu) return;
            pintar(indice, COR_ORDENADO);
        });
    }

    // ------------------------------------------------------------------
    // Ciclo de vida da tela (TelaController)
    // ------------------------------------------------------------------

    @Override
    public void aoEncerrar() {
        pararExecucaoAtual();
    }

    // ------------------------------------------------------------------
    // Métodos Auxiliares de Sincronização e UI
    // ------------------------------------------------------------------

    /**
     * Ponto de espera entre passos: bloqueia enquanto pausado (até "Próximo
     * passo" ou "Retomar") ou dorme o delay escolhido na velocidade.
     */
    private void controleDeFluxo() throws InterruptedException {
        verificarCancelamento();

        synchronized (lockPausa) {
            while (pausado && !proximoPassoSolicitado) {
                lockPausa.wait();
                verificarCancelamento();
            }
            if (proximoPassoSolicitado) {
                proximoPassoSolicitado = false; // Consome o passo e volta a aguardar
                return;                         // modo passo a passo: sem delay
            }
        }

        Thread.sleep(delayMs);
        verificarCancelamento();
    }

    /** Lança InterruptedException se esta thread não é mais a execução atual. */
    private void verificarCancelamento() throws InterruptedException {
        Thread atual = Thread.currentThread();
        if (atual != threadOrdenacao || atual.isInterrupted()) {
            throw new InterruptedException("Ordenação cancelada pelo usuário.");
        }
    }

    private void pararExecucaoAtual() {
        Thread t = threadOrdenacao;
        threadOrdenacao = null; // a thread antiga deixa de ser "dona" imediatamente
        synchronized (lockPausa) {
            pausado = false;
            proximoPassoSolicitado = false;
            lockPausa.notifyAll();
        }
        if (t != null && t.isAlive()) {
            t.interrupt();
        }
        if (btnPausar != null) {
            atualizarEstadoBotoes(false);
        }
    }

    private boolean isOrdenando() {
        Thread t = threadOrdenacao;
        return t != null && t.isAlive();
    }

    private void atualizarEstadoBotoes(boolean executando) {
        boolean temAlgoritmo = !algoritmosDisponiveis.isEmpty();

        btnOrdenar.setDisable(executando || !temAlgoritmo);
        btnPausar.setDisable(!executando);
        btnProximoPasso.setDisable(!executando || !pausado);
        if (!executando) {
            btnPausar.setText("Pausar");
        }

        // Durante a animação, trocar algoritmo/cenário/tamanho não faz sentido.
        // "Gerar" continua ativo: funciona como "parar e gerar outro".
        comboAlgoritmos.setDisable(executando);
        comboCenario.setDisable(executando);
        sliderTamanho.setDisable(executando);
    }

    private void resetarMetricas() {
        totalComparacoes = 0;
        totalTrocas = 0;
        lblComparacoes.setText("0");
        lblTrocas.setText("0");
    }

    private void destacarLinhaCodigo(int linha) {
        if (linha >= 0 && linha < listPseudocodigo.getItems().size()) {
            listPseudocodigo.getSelectionModel().select(linha);
            listPseudocodigo.scrollTo(linha);
        }
    }

    private void pintar(int indice, Color cor) {
        if (indiceValido(indice)) {
            barras[indice].setFill(cor);
        }
    }

    /** Volta para a cor padrão só se a barra ainda estiver com a cor temporária. */
    private void restaurarSe(int indice, Color corTemporaria) {
        if (indiceValido(indice) && corTemporaria.equals(barras[indice].getFill())) {
            barras[indice].setFill(COR_PADRAO);
        }
    }

    private void definirAltura(int indice, int valor) {
        if (indiceValido(indice)) {
            barras[indice].setHeight(Math.max(1, valor));
        }
    }

    private boolean indiceValido(int indice) {
        return barras != null && indice >= 0 && indice < barras.length;
    }
}
