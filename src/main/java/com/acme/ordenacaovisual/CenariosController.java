package com.acme.ordenacaovisual;

import com.acme.ordenacaovisual.api.ApiException;
import com.acme.ordenacaovisual.api.CenarioApiService;
import javafx.application.Platform;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;

import java.util.Locale;

/**
 * Controller da Tela 2 (cenarios_api.fxml): lista os cenários salvos na API.
 *
 * Interações:
 * - GET    ao abrir a tela e no botão "Atualizar";
 * - busca por texto + filtro por algoritmo + filtro por dificuldade (locais);
 * - seleção de um cenário -> "Carregar no Visualizador" (ou duplo clique);
 * - "Editar" leva ao formulário em modo edição (PUT);
 * - "Excluir" pede confirmação e envia DELETE;
 * - "Simular falha de rede" faz a próxima requisição falhar de verdade, e
 *   "Tentar novamente" repete a última operação que falhou.
 *
 * Durante qualquer requisição a tabela continua utilizável.
 */
public class CenariosController implements TelaController {

    private static final String TODOS_ALGORITMOS = "Todos";
    private static final String TODAS_DIFICULDADES = "Todas";

    @FXML private Label lblEnderecoApi;
    @FXML private TextField txtBusca;
    @FXML private ComboBox<String> comboFiltroAlgoritmo;
    @FXML private ComboBox<String> comboFiltroDificuldade;
    @FXML private Button btnLimparFiltros;
    @FXML private Button btnAtualizar;

    @FXML private TableView<Cenario> tabelaCenarios;
    @FXML private TableColumn<Cenario, Number> colId;
    @FXML private TableColumn<Cenario, String> colTitulo;
    @FXML private TableColumn<Cenario, String> colAlgoritmo;
    @FXML private TableColumn<Cenario, String> colDificuldade;
    @FXML private TableColumn<Cenario, Number> colQuantidade;
    @FXML private TableColumn<Cenario, String> colAutor;
    @FXML private ProgressIndicator progresso;

    @FXML private Label lblMensagem;
    @FXML private Label lblContagem;
    @FXML private Button btnTentarNovamente;
    @FXML private Button btnCarregarNoVisualizador;
    @FXML private Button btnEditar;
    @FXML private Button btnExcluir;
    @FXML private Button btnSimularFalhaRede;

    private MainController main;

    private final ObservableList<Cenario> dados = FXCollections.observableArrayList();
    private FilteredList<Cenario> filtrados;

    /** true enquanto uma requisição está em andamento. */
    private final BooleanProperty carregando = new SimpleBooleanProperty(false);

    /** Operação que falhou por último; "Tentar novamente" executa de novo. */
    private Runnable ultimaOperacaoComFalha;

    @FXML
    public void initialize() {
        configurarTabela();
        configurarFiltros();
        configurarBotoes();
        lblEnderecoApi.setText("Fonte: " + CenarioApiService.getInstancia().getBaseUrl() + "/cenarios");
    }

    @Override
    public void setMainController(MainController main) {
        this.main = main;
    }

    /** Sempre que a tela aparece, busca a versão mais recente na API. */
    @Override
    public void aoExibir() {
        atualizarLista();
    }

    // ------------------------------------------------------------------
    // Configuração
    // ------------------------------------------------------------------

    private void configurarTabela() {
        colId.setCellValueFactory(c -> new ReadOnlyObjectWrapper<Number>(c.getValue().getId()));
        colTitulo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTitulo()));
        colAlgoritmo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getAlgoritmo()));
        colDificuldade.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDificuldade()));
        // Dificuldade aparece como uma etiqueta colorida (verde / amarela / rosa)
        colDificuldade.setCellFactory(coluna -> new TableCell<Cenario, String>() {
            @Override
            protected void updateItem(String dificuldade, boolean vazio) {
                super.updateItem(dificuldade, vazio);
                setText(null);
                if (vazio || dificuldade == null) {
                    setGraphic(null);
                    return;
                }
                Label etiqueta = new Label(dificuldade);
                etiqueta.getStyleClass().addAll("badge", classeDaDificuldade(dificuldade));
                setGraphic(etiqueta);
            }
        });
        colQuantidade.setCellValueFactory(c -> new ReadOnlyObjectWrapper<Number>(c.getValue().getValores().size()));
        colAutor.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEmailAutor()));

        filtrados = new FilteredList<>(dados, c -> true);
        SortedList<Cenario> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabelaCenarios.comparatorProperty());
        tabelaCenarios.setItems(ordenados);
        tabelaCenarios.setPlaceholder(new Label("Nenhum cenário para mostrar."));

        // Duplo clique em uma linha = carregar no Visualizador.
        tabelaCenarios.setRowFactory(tv -> {
            TableRow<Cenario> linha = new TableRow<>();
            linha.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !linha.isEmpty()) {
                    carregarNoVisualizador();
                }
            });
            return linha;
        });

        // Dica da descrição ao selecionar.
        tabelaCenarios.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> {
            if (novo != null && !carregando.get() && ultimaOperacaoComFalha == null) {
                Mensagens.mostrar(lblMensagem, Mensagens.Tipo.INFO, novo.getDescricao());
            }
        });
    }

    private void configurarFiltros() {
        comboFiltroAlgoritmo.getItems().add(TODOS_ALGORITMOS);
        comboFiltroAlgoritmo.getItems().addAll(CatalogoAlgoritmos.nomes());
        comboFiltroAlgoritmo.setValue(TODOS_ALGORITMOS);

        comboFiltroDificuldade.getItems().addAll(TODAS_DIFICULDADES, "Fácil", "Médio", "Difícil");
        comboFiltroDificuldade.setValue(TODAS_DIFICULDADES);

        txtBusca.textProperty().addListener((obs, a, n) -> aplicarFiltros());
        comboFiltroAlgoritmo.valueProperty().addListener((obs, a, n) -> aplicarFiltros());
        comboFiltroDificuldade.valueProperty().addListener((obs, a, n) -> aplicarFiltros());
        aplicarFiltros();
    }

    private void configurarBotoes() {
        BooleanBinding semSelecao = tabelaCenarios.getSelectionModel().selectedItemProperty().isNull();

        btnCarregarNoVisualizador.disableProperty().bind(semSelecao);
        btnEditar.disableProperty().bind(semSelecao.or(carregando));
        btnExcluir.disableProperty().bind(semSelecao.or(carregando));
        btnAtualizar.disableProperty().bind(carregando);
        btnSimularFalhaRede.disableProperty().bind(carregando);
        progresso.visibleProperty().bind(carregando);
    }

    // ------------------------------------------------------------------
    // Busca e filtros (feitos localmente sobre o resultado do GET)
    // ------------------------------------------------------------------

    private void aplicarFiltros() {
        String busca = normalizar(txtBusca.getText());
        String algoritmo = comboFiltroAlgoritmo.getValue();
        String dificuldade = comboFiltroDificuldade.getValue();

        filtrados.setPredicate(c -> {
            boolean textoOk = busca.isEmpty()
                    || normalizar(c.getTitulo()).contains(busca)
                    || normalizar(c.getDescricao()).contains(busca)
                    || normalizar(c.getEmailAutor()).contains(busca);
            boolean algoritmoOk = algoritmo == null || TODOS_ALGORITMOS.equals(algoritmo)
                    || algoritmo.equalsIgnoreCase(c.getAlgoritmo());
            boolean dificuldadeOk = dificuldade == null || TODAS_DIFICULDADES.equals(dificuldade)
                    || dificuldade.equalsIgnoreCase(c.getDificuldade());
            return textoOk && algoritmoOk && dificuldadeOk;
        });
        atualizarContagem();
    }

    @FXML
    private void limparFiltros() {
        txtBusca.clear();
        comboFiltroAlgoritmo.setValue(TODOS_ALGORITMOS);
        comboFiltroDificuldade.setValue(TODAS_DIFICULDADES);
    }

    private void atualizarContagem() {
        lblContagem.setText("Mostrando " + filtrados.size() + " de " + dados.size() + " cenários");
    }

    private static String normalizar(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------
    // GET
    // ------------------------------------------------------------------

    @FXML
    private void atualizarLista() {
        if (carregando.get()) {
            return;
        }
        Cenario selecionado = tabelaCenarios.getSelectionModel().getSelectedItem();
        Long idSelecionado = selecionado == null ? null : selecionado.getId();

        iniciarCarregamento("Carregando cenários da API (GET)...");
        CenarioApiService.getInstancia().listar()
                .whenComplete((lista, erro) -> Platform.runLater(() -> {
                    carregando.set(false);
                    if (erro != null) {
                        registrarFalha(ApiException.de(erro), this::atualizarLista,
                                "Os dados exibidos podem estar desatualizados.");
                        return;
                    }
                    dados.setAll(lista);
                    atualizarContagem();
                    reselecionar(idSelecionado);
                    Mensagens.mostrar(lblMensagem, Mensagens.Tipo.SUCESSO,
                            lista.size() + " cenário(s) carregado(s) da API.");
                }));
    }

    // ------------------------------------------------------------------
    // DELETE
    // ------------------------------------------------------------------

    @FXML
    private void excluirCenario() {
        Cenario c = tabelaCenarios.getSelectionModel().getSelectedItem();
        if (c == null || carregando.get()) {
            return;
        }
        if (!Dialogos.confirmarExclusao(c.getTitulo())) {
            Mensagens.mostrar(lblMensagem, Mensagens.Tipo.INFO, "Exclusão cancelada.");
            return;
        }
        executarExclusao(c);
    }

    private void executarExclusao(Cenario c) {
        iniciarCarregamento("Excluindo \"" + c.getTitulo() + "\" (DELETE)...");
        CenarioApiService.getInstancia().excluir(c.getId())
                .whenComplete((ok, erro) -> Platform.runLater(() -> {
                    carregando.set(false);
                    if (erro != null) {
                        ApiException e = ApiException.de(erro);
                        if (e.getStatus() == 404) {
                            // Já não existe na API: tira da lista local também.
                            dados.remove(c);
                            atualizarContagem();
                        }
                        registrarFalha(e, () -> executarExclusao(c), null);
                        return;
                    }
                    dados.remove(c);
                    atualizarContagem();
                    Mensagens.mostrar(lblMensagem, Mensagens.Tipo.SUCESSO,
                            "Cenário \"" + c.getTitulo() + "\" excluído.");
                }));
    }

    // ------------------------------------------------------------------
    // Editar (PUT acontece no formulário) e integração com o Visualizador
    // ------------------------------------------------------------------

    @FXML
    private void editarCenario() {
        Cenario c = tabelaCenarios.getSelectionModel().getSelectedItem();
        if (c == null || main == null) {
            return;
        }
        Object controller = main.getController(MainController.Tela.NOVO_CENARIO);
        if (!(controller instanceof FormularioController)) {
            Mensagens.mostrar(lblMensagem, Mensagens.Tipo.ERRO, "Não foi possível abrir o formulário de edição.");
            return;
        }
        ((FormularioController) controller).editar(c.copiar());
        main.navegarPara(MainController.Tela.NOVO_CENARIO);
    }

    @FXML
    private void carregarNoVisualizador() {
        Cenario c = tabelaCenarios.getSelectionModel().getSelectedItem();
        if (c == null || main == null) {
            return;
        }
        boolean ok = main.abrirNoVisualizador(c.getTitulo(), c.getAlgoritmo(), c.getValoresComoArray());
        if (!ok) {
            Mensagens.mostrar(lblMensagem, Mensagens.Tipo.ERRO,
                    "O cenário \"" + c.getTitulo() + "\" não pôde ser carregado no Visualizador.");
        }
    }

    // ------------------------------------------------------------------
    // Falha de comunicação e nova tentativa
    // ------------------------------------------------------------------

    @FXML
    private void simularFalha() {
        CenarioApiService.getInstancia().simularFalhaNaProximaRequisicao();
        Mensagens.mostrar(lblMensagem, Mensagens.Tipo.INFO, "Rede desligada para a próxima requisição...");
        atualizarLista();
    }

    @FXML
    private void tentarNovamente() {
        Runnable operacao = ultimaOperacaoComFalha;
        if (operacao == null || carregando.get()) {
            return;
        }
        ultimaOperacaoComFalha = null;
        btnTentarNovamente.setDisable(true);
        operacao.run();
    }

    private void iniciarCarregamento(String mensagem) {
        carregando.set(true);
        ultimaOperacaoComFalha = null;
        btnTentarNovamente.setDisable(true);
        Mensagens.mostrar(lblMensagem, Mensagens.Tipo.CARREGANDO, mensagem);
    }

    /**
     * Mostra o erro e, se fizer sentido repetir (falha de rede ou erro do
     * servidor), habilita "Tentar novamente". O resto da tela continua ativo.
     */
    private void registrarFalha(ApiException e, Runnable repetir, String complemento) {
        String texto = e.getMessage();
        if (complemento != null) {
            texto += " " + complemento;
        }
        boolean podeRepetir = e.isFalhaDeComunicacao() || e.getStatus() >= 500;
        if (podeRepetir) {
            ultimaOperacaoComFalha = repetir;
            btnTentarNovamente.setDisable(false);
            texto += " Clique em \"Tentar novamente\".";
        }
        Mensagens.mostrar(lblMensagem, Mensagens.Tipo.ERRO, texto);
    }

    private void reselecionar(Long id) {
        if (id == null) {
            return;
        }
        for (Cenario c : tabelaCenarios.getItems()) {
            if (id.equals(c.getId())) {
                tabelaCenarios.getSelectionModel().select(c);
                tabelaCenarios.scrollTo(c);
                return;
            }
        }
    }

    /** Classe CSS da etiqueta de dificuldade (ver style.css). */
    private static String classeDaDificuldade(String dificuldade) {
        String d = dificuldade.trim().toLowerCase();
        if (d.startsWith("f")) return "badge-facil";
        if (d.startsWith("m")) return "badge-medio";
        return "badge-dificil";
    }
}
