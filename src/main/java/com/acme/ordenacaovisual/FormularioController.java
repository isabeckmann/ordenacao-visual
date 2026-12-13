package com.acme.ordenacaovisual;

import com.acme.ordenacaovisual.api.ApiException;
import com.acme.ordenacaovisual.api.CenarioApiService;
import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Controller da Tela 3 (formulário.fxml): cria (POST) ou edita (PUT) um cenário.
 *
 * Divisão de responsabilidades:
 * - regras de validação: {@link ValidadorCenario} (sem JavaFX);
 * - comunicação HTTP:    {@link CenarioApiService} (sem JavaFX);
 * - este controller só liga os dois à interface (mensagens, carregamento).
 */
public class FormularioController implements TelaController {

    private static final int LIMITE_DESCRICAO = 200;

    @FXML private Label lblTituloTela;

    @FXML private TextField txtTitulo;
    @FXML private Label lblErroTitulo;

    @FXML private ComboBox<String> comboAlgoritmo;
    @FXML private Label lblErroAlgoritmo;

    @FXML private TextField txtValores;
    @FXML private Label lblErroValores;

    @FXML private ComboBox<String> comboDificuldade;
    @FXML private Label lblErroDificuldade;

    @FXML private TextArea txtDescricao;
    @FXML private Label lblErroDescricao;
    @FXML private Label lblContadorDescricao;

    @FXML private TextField txtEmail;
    @FXML private Label lblErroEmail;

    @FXML private Button btnSalvar;
    @FXML private Button btnLimpar;
    @FXML private Button btnCancelarEdicao;

    @FXML private ProgressIndicator progressoSalvar;
    @FXML private Label lblStatusEnvio;

    private MainController main;

    /** Cenário sendo editado; null = criando um novo. */
    private Cenario emEdicao;
    private boolean enviando = false;

    @FXML
    public void initialize() {
        comboAlgoritmo.getItems().setAll(CatalogoAlgoritmos.nomes());
        comboDificuldade.getItems().setAll("Fácil", "Médio", "Difícil");

        // Validação ao sair do campo e correção "ao vivo" depois do primeiro erro.
        ligarValidacao(txtTitulo, txtTitulo.textProperty(), lblErroTitulo,
                () -> ValidadorCenario.validarTitulo(txtTitulo.getText()));
        ligarValidacao(comboAlgoritmo, comboAlgoritmo.valueProperty(), lblErroAlgoritmo,
                () -> ValidadorCenario.validarAlgoritmo(comboAlgoritmo.getValue()));
        ligarValidacao(txtValores, txtValores.textProperty(), lblErroValores,
                () -> ValidadorCenario.validarValores(txtValores.getText()));
        ligarValidacao(comboDificuldade, comboDificuldade.valueProperty(), lblErroDificuldade,
                () -> ValidadorCenario.validarDificuldade(comboDificuldade.getValue()));
        ligarValidacao(txtDescricao, txtDescricao.textProperty(), lblErroDescricao,
                () -> ValidadorCenario.validarDescricao(txtDescricao.getText()));
        ligarValidacao(txtEmail, txtEmail.textProperty(), lblErroEmail,
                () -> ValidadorCenario.validarEmail(txtEmail.getText()));

        // Contador de caracteres da descrição (fica vermelho ao passar do limite).
        txtDescricao.textProperty().addListener((obs, antigo, novo) -> atualizarContador());
        atualizarContador();
    }

    @Override
    public void setMainController(MainController main) {
        this.main = main;
    }

    // ------------------------------------------------------------------
    // Modo edição (chamado pela tela Cenários)
    // ------------------------------------------------------------------

    /** Preenche o formulário com um cenário existente; Salvar fará um PUT. */
    public void editar(Cenario cenario) {
        limparFormulario();
        emEdicao = cenario;

        txtTitulo.setText(cenario.getTitulo());
        comboAlgoritmo.setValue(cenario.getAlgoritmo());
        txtValores.setText(cenario.getValoresComoTexto());
        comboDificuldade.setValue(cenario.getDificuldade());
        txtDescricao.setText(cenario.getDescricao());
        txtEmail.setText(cenario.getEmailAutor());

        lblTituloTela.setText("Editar Cenário #" + cenario.getId());
        btnSalvar.setText("Salvar alterações");
        btnCancelarEdicao.setVisible(true);
        btnCancelarEdicao.setManaged(true);
        Mensagens.mostrar(lblStatusEnvio, Mensagens.Tipo.INFO,
                "Editando o cenário \"" + cenario.getTitulo() + "\". As alterações serão enviadas com PUT.");
    }

    @FXML
    private void cancelarEdicao() {
        sairDoModoEdicao();
        limparFormulario();
        if (main != null) {
            main.navegarPara(MainController.Tela.CENARIOS);
        }
    }

    private void sairDoModoEdicao() {
        emEdicao = null;
        lblTituloTela.setText("Novo Cenário de Teste");
        btnSalvar.setText("Salvar");
        btnCancelarEdicao.setVisible(false);
        btnCancelarEdicao.setManaged(false);
    }

    // ------------------------------------------------------------------
    // Salvar (POST ou PUT)
    // ------------------------------------------------------------------

    @FXML
    private void salvarCenario() {
        if (enviando) {
            return;
        }
        if (!validarTudo()) {
            Mensagens.mostrar(lblStatusEnvio, Mensagens.Tipo.ERRO,
                    "Corrija os campos destacados antes de salvar.");
            return;
        }

        Cenario cenario = new Cenario(
                emEdicao == null ? null : emEdicao.getId(),
                txtTitulo.getText().trim(),
                comboAlgoritmo.getValue(),
                Cenario.valoresDoTexto(txtValores.getText()),
                comboDificuldade.getValue(),
                txtDescricao.getText().trim(),
                txtEmail.getText().trim());

        boolean criando = emEdicao == null;
        CenarioApiService api = CenarioApiService.getInstancia();
        CompletableFuture<Cenario> operacao = criando ? api.criar(cenario) : api.atualizar(cenario);

        setEnviando(true);
        Mensagens.mostrar(lblStatusEnvio, Mensagens.Tipo.CARREGANDO,
                (criando ? "Enviando novo cenário (POST)..." : "Enviando alterações (PUT)..."));

        operacao.whenComplete((salvo, erro) -> Platform.runLater(() -> {
            setEnviando(false);
            if (erro != null) {
                tratarErroAoSalvar(ApiException.de(erro));
                return;
            }
            Mensagens.mostrar(lblStatusEnvio, Mensagens.Tipo.SUCESSO,
                    "Cenário \"" + salvo.getTitulo() + "\" salvo na API (id " + salvo.getId() + ").");
            Dialogos.mostrarSucesso(criando
                    ? "Cenário criado com sucesso! (id " + salvo.getId() + ")"
                    : "Cenário atualizado com sucesso!");
            sairDoModoEdicao();
            limparCampos();
            if (main != null) {
                main.navegarPara(MainController.Tela.CENARIOS);
            }
        }));
    }

    private void tratarErroAoSalvar(ApiException e) {
        String texto = "Não foi possível salvar: " + e.getMessage();
        if (e.isFalhaDeComunicacao() || e.getStatus() >= 500) {
            texto += " Seus dados foram mantidos: clique em Salvar para tentar novamente.";
        }
        Mensagens.mostrar(lblStatusEnvio, Mensagens.Tipo.ERRO, texto);
        Dialogos.mostrarErro(texto);
    }

    private void setEnviando(boolean valor) {
        enviando = valor;
        progressoSalvar.setVisible(valor);
        btnSalvar.setDisable(valor);
        btnLimpar.setDisable(valor);
        btnCancelarEdicao.setDisable(valor);
    }

    // ------------------------------------------------------------------
    // Validação
    // ------------------------------------------------------------------

    /** Valida os 6 campos, mostra todos os erros e foca o primeiro inválido. */
    private boolean validarTudo() {
        Control primeiroInvalido = null;

        if (!aplicarErro(txtTitulo, lblErroTitulo, ValidadorCenario.validarTitulo(txtTitulo.getText())))
            primeiroInvalido = txtTitulo;
        if (!aplicarErro(comboAlgoritmo, lblErroAlgoritmo, ValidadorCenario.validarAlgoritmo(comboAlgoritmo.getValue())) && primeiroInvalido == null)
            primeiroInvalido = comboAlgoritmo;
        if (!aplicarErro(txtValores, lblErroValores, ValidadorCenario.validarValores(txtValores.getText())) && primeiroInvalido == null)
            primeiroInvalido = txtValores;
        if (!aplicarErro(comboDificuldade, lblErroDificuldade, ValidadorCenario.validarDificuldade(comboDificuldade.getValue())) && primeiroInvalido == null)
            primeiroInvalido = comboDificuldade;
        if (!aplicarErro(txtDescricao, lblErroDescricao, ValidadorCenario.validarDescricao(txtDescricao.getText())) && primeiroInvalido == null)
            primeiroInvalido = txtDescricao;
        if (!aplicarErro(txtEmail, lblErroEmail, ValidadorCenario.validarEmail(txtEmail.getText())) && primeiroInvalido == null)
            primeiroInvalido = txtEmail;

        if (primeiroInvalido != null) {
            primeiroInvalido.requestFocus();
            return false;
        }
        return true;
    }

    /** Escreve o erro no label, destaca o campo em vermelho e devolve true se está ok. */
    private boolean aplicarErro(Control campo, Label lblErro, String erro) {
        lblErro.setText(erro == null ? "" : erro);
        campo.getStyleClass().remove("campo-invalido");
        if (erro != null) {
            campo.getStyleClass().add("campo-invalido");
        }
        return erro == null;
    }

    /**
     * Valida o campo quando ele perde o foco e, se já está com erro,
     * revalida a cada alteração (o erro some assim que o usuário corrige).
     */
    private void ligarValidacao(Control campo, ObservableValue<?> valor, Label lblErro,
                                Supplier<String> validacao) {
        campo.focusedProperty().addListener((obs, tinhaFoco, temFoco) -> {
            if (!temFoco && !enviando) {
                aplicarErro(campo, lblErro, validacao.get());
            }
        });
        valor.addListener((obs, antigo, novo) -> {
            if (!lblErro.getText().isEmpty()) {
                aplicarErro(campo, lblErro, validacao.get());
            }
        });
    }

    private void atualizarContador() {
        int tamanho = txtDescricao.getText() == null ? 0 : txtDescricao.getText().trim().length();
        lblContadorDescricao.setText(tamanho + "/" + LIMITE_DESCRICAO);
        lblContadorDescricao.getStyleClass().remove("contador-excedido");
        if (tamanho > LIMITE_DESCRICAO) {
            lblContadorDescricao.getStyleClass().add("contador-excedido");
        }
    }

    // ------------------------------------------------------------------
    // Limpar
    // ------------------------------------------------------------------

    @FXML
    private void limparFormulario() {
        limparCampos();
        Mensagens.limpar(lblStatusEnvio);
    }

    private void limparCampos() {
        txtTitulo.clear();
        comboAlgoritmo.setValue(null);
        txtValores.clear();
        comboDificuldade.setValue(null);
        txtDescricao.clear();
        txtEmail.clear();

        aplicarErro(txtTitulo, lblErroTitulo, null);
        aplicarErro(comboAlgoritmo, lblErroAlgoritmo, null);
        aplicarErro(txtValores, lblErroValores, null);
        aplicarErro(comboDificuldade, lblErroDificuldade, null);
        aplicarErro(txtDescricao, lblErroDescricao, null);
        aplicarErro(txtEmail, lblErroEmail, null);
    }
}
