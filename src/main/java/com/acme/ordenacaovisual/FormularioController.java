package com.acme.ordenacaovisual;

import javafx.fxml.FXML;
import javafx.scene.control.*;

public class FormularioController implements TelaController {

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
    
    @FXML private TextField txtEmail;
    @FXML private Label lblErroEmail;
    
    @FXML private Button btnSalvar;
    @FXML private Button btnLimpar;

    @FXML private ProgressIndicator progressoSalvar;
    
    @FXML
    public void initialize() {
        comboAlgoritmo.getItems().setAll(CatalogoAlgoritmos.nomes());
        comboDificuldade.getItems().setAll("Fácil", "Médio", "Difícil"); 
    }
    
    // Escreve o erro no label (ou limpa) e devolve true se o campo está ok
    private boolean aplicarErro(Label lblErro, String erro) {
        lblErro.setText(erro == null ? "" : erro);
        return erro == null;
    }

    @FXML
    private void salvarCenario() {
        boolean ok = true;
        
        if (!aplicarErro(lblErroTitulo,      ValidadorCenario.validarTitulo(txtTitulo.getText()))) ok = false;
        if (!aplicarErro(lblErroAlgoritmo,   ValidadorCenario.validarAlgoritmo(comboAlgoritmo.getValue()))) ok = false;
        if (!aplicarErro(lblErroValores,     ValidadorCenario.validarValores(txtValores.getText()))) ok = false;
        if (!aplicarErro(lblErroDificuldade, ValidadorCenario.validarDificuldade(comboDificuldade.getValue()))) ok = false;
        if (!aplicarErro(lblErroDescricao,   ValidadorCenario.validarDescricao(txtDescricao.getText()))) ok = false;
        if (!aplicarErro(lblErroEmail,       ValidadorCenario.validarEmail(txtEmail.getText()))) ok = false;

        if (!ok) {
            return;
        }
        Dialogos.mostrarSucesso("Cenário válido!");
       limparFormulario();
    }
    @FXML
     private void limparFormulario() {
        txtTitulo.clear();
        comboAlgoritmo.setValue(null);
        txtValores.clear();
        comboDificuldade.setValue(null);
        txtDescricao.clear();
        txtEmail.clear();
        lblErroTitulo.setText("");
        lblErroAlgoritmo.setText("");
        lblErroValores.setText("");
        lblErroDificuldade.setText("");
        lblErroDescricao.setText("");
        lblErroEmail.setText("");
    }
}