package com.acme.ordenacaovisual;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;

/**
 * Controller da janela principal (main.fxml).
 *
 * Responsabilidades:
 * 1. Navegação: troca o centro do BorderPane entre as 3 telas do menu lateral.
 * 2. Cache: cada tela é carregada UMA vez e reaproveitada, então o estado é
 *    preservado ao navegar (o Visualizador continua animando, o formulário
 *    mantém o que foi digitado, etc.).
 * 3. Integração: recebe um cenário vindo da API e entrega ao Visualizador.
 */
public class MainController {

    /** As 3 telas do menu lateral e seus arquivos FXML. */
    public enum Tela {
        VISUALIZADOR("visualizador.fxml", "Visualizador"),
        CENARIOS("cenarios_api.fxml", "Cenários"),
        NOVO_CENARIO("formulario.fxml", "Novo Cenário");

        private final String fxml;
        private final String titulo;

        Tela(String fxml, String titulo) {
            this.fxml = fxml;
            this.titulo = titulo;
        }

        public String getTitulo() { return titulo; }
    }

    /** Tela já carregada: a raiz visual + o controller criado pelo FXMLLoader. */
    private static final class TelaCarregada {
        final Node raiz;
        final Object controller;
        final boolean ok;

        TelaCarregada(Node raiz, Object controller, boolean ok) {
            this.raiz = raiz;
            this.controller = controller;
            this.ok = ok;
        }
    }

    private static final String TITULO_APP = "AlgoLab";

    @FXML private BorderPane rootPane;
    @FXML private Button btnMenuVisualizador;
    @FXML private Button btnMenuCenarios;
    @FXML private Button btnMenuNovoCenario;

    private final Map<Tela, TelaCarregada> cache = new EnumMap<>(Tela.class);
    private Tela telaAtual;

    @FXML
    public void initialize() {
        navegarPara(Tela.VISUALIZADOR);
    }

    // ------------------------------------------------------------------
    // Ações do menu lateral (onAction no main.fxml)
    // ------------------------------------------------------------------

    @FXML
    private void abrirVisualizador() {
        navegarPara(Tela.VISUALIZADOR);
    }

    @FXML
    private void abrirCenarios() {
        navegarPara(Tela.CENARIOS);
    }

    @FXML
    private void abrirNovoCenario() {
        navegarPara(Tela.NOVO_CENARIO);
    }

    // ------------------------------------------------------------------
    // API pública usada pelos outros controllers
    // ------------------------------------------------------------------

    /** Troca a tela do centro. Pode ser chamado por qualquer controller. */
    public void navegarPara(Tela tela) {
        if (tela == telaAtual && cache.containsKey(tela)) {
            return;
        }

        if (telaAtual != null) {
            TelaCarregada anterior = cache.get(telaAtual);
            if (anterior != null && anterior.controller instanceof TelaController) {
                ((TelaController) anterior.controller).aoOcultar();
            }
        }

        TelaCarregada destino = obterTela(tela);
        rootPane.setCenter(destino.raiz);
        telaAtual = tela;
        atualizarTituloJanela(tela);
        marcarMenuAtivo(tela);

        if (destino.controller instanceof TelaController) {
            ((TelaController) destino.controller).aoExibir();
        }
    }

    /**
     * Leva um cenário salvo na API para o simulador de barras e já troca
     * para a tela do Visualizador.
     *
     * @param titulo    título do cenário (aparece no status)
     * @param algoritmo nome do algoritmo recomendado (pode ser null)
     * @param valores   valores do array (1 a 300, de 5 a 50 itens)
     * @return true se o Visualizador aceitou os dados
     */
    public boolean abrirNoVisualizador(String titulo, String algoritmo, int[] valores) {
        TelaCarregada tela = obterTela(Tela.VISUALIZADOR);
        if (!(tela.controller instanceof VisualizadorController)) {
            return false;
        }
        boolean ok = ((VisualizadorController) tela.controller)
                .carregarCenario(titulo, algoritmo, valores);
        if (ok) {
            navegarPara(Tela.VISUALIZADOR);
        }
        return ok;
    }

    /** Devolve o controller de uma tela (carrega a tela se preciso). */
    public Object getController(Tela tela) {
        return obterTela(tela).controller;
    }

    public Tela getTelaAtual() {
        return telaAtual;
    }

    /** Chamado pelo App ao fechar a janela. */
    public void encerrar() {
        for (TelaCarregada t : cache.values()) {
            if (t.controller instanceof TelaController) {
                try {
                    ((TelaController) t.controller).aoEncerrar();
                } catch (RuntimeException e) {
                    System.err.println("Erro ao encerrar tela: " + e.getMessage());
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Carregamento das telas
    // ------------------------------------------------------------------

    private TelaCarregada obterTela(Tela tela) {
        TelaCarregada carregada = cache.get(tela);
        if (carregada == null) {
            carregada = carregarTela(tela);
            if (carregada.ok) {
                cache.put(tela, carregada);
            }
            // Se falhou, não guarda no cache: na próxima vez tenta de novo.
        }
        return carregada;
    }

    private TelaCarregada carregarTela(Tela tela) {
        URL url = MainController.class.getResource(tela.fxml);
        if (url == null) {
            return telaIndisponivel(tela, "Arquivo " + tela.fxml + " não encontrado.");
        }

        try {
            FXMLLoader loader = new FXMLLoader(url);
            Parent raiz = loader.load();
            Object controller = loader.getController();

            if (controller instanceof TelaController) {
                ((TelaController) controller).setMainController(this);
            }
            return new TelaCarregada(raiz, controller, true);

        } catch (IOException | RuntimeException e) {
            // Uma tela com problema (ex.: controller ainda não implementado)
            // não pode derrubar o app inteiro: o resto continua funcionando.
            Throwable causa = e;
            while (causa.getCause() != null) {
                causa = causa.getCause();
            }
            System.err.println("Falha ao carregar " + tela.fxml + ": " + causa);
            return telaIndisponivel(tela, causa.getClass().getSimpleName() + ": " + causa.getMessage());
        }
    }

    /** Painel de aviso exibido no lugar de uma tela que não pôde ser carregada. */
    private TelaCarregada telaIndisponivel(Tela tela, String detalhe) {
        Label titulo = new Label(tela.getTitulo() + " indisponível");
        titulo.getStyleClass().add("titulo-tela");

        Label mensagem = new Label("Não foi possível abrir esta tela. As demais continuam funcionando.");
        mensagem.setWrapText(true);

        Label erro = new Label(detalhe);
        erro.getStyleClass().add("erro");
        erro.setWrapText(true);

        VBox painel = new VBox(8, titulo, mensagem, erro);
        painel.setAlignment(Pos.CENTER);
        painel.setPadding(new Insets(24));
        painel.setMaxWidth(520);

        return new TelaCarregada(painel, null, false);
    }

    /** Destaca no menu lateral o botão da tela que está aberta. */
    private void marcarMenuAtivo(Tela tela) {
        Map<Tela, Button> botoes = new EnumMap<>(Tela.class);
        botoes.put(Tela.VISUALIZADOR, btnMenuVisualizador);
        botoes.put(Tela.CENARIOS, btnMenuCenarios);
        botoes.put(Tela.NOVO_CENARIO, btnMenuNovoCenario);

        for (Map.Entry<Tela, Button> e : botoes.entrySet()) {
            Button b = e.getValue();
            if (b == null) continue;
            b.getStyleClass().remove("menu-ativo");
            if (e.getKey() == tela) {
                b.getStyleClass().add("menu-ativo");
            }
        }
    }

    /** Atualiza o título da janela conforme a tela atual (o App chama após criar a Scene). */
    public void atualizarTituloJanela() {
        if (telaAtual != null) {
            atualizarTituloJanela(telaAtual);
        }
    }

    private void atualizarTituloJanela(Tela tela) {
        if (rootPane.getScene() != null && rootPane.getScene().getWindow() instanceof Stage) {
            ((Stage) rootPane.getScene().getWindow()).setTitle(TITULO_APP + " - " + tela.getTitulo());
        }
    }
}
