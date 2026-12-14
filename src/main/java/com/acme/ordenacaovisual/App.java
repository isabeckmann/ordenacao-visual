package com.acme.ordenacaovisual;

import com.acme.ordenacaovisual.api.ApiSimulada;
import com.acme.ordenacaovisual.api.CenarioApiService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Ponto de entrada JavaFX do AlgoLab.
 *
 * 1. Sobe a API REST simulada (servidor HTTP local) e configura o
 *    {@link CenarioApiService} com o endereço dela.
 * 2. Carrega a janela principal (main.fxml: menu lateral + área central) e
 *    delega toda a navegação ao {@link MainController}.
 *
 * Para usar outra API (ex.: json-server), rode com
 * {@code -Dalgolab.api.url=http://localhost:3000}: a API simulada não é iniciada.
 *
 * Para executar pelo .jar "gordo" use a classe {@link Launcher}.
 */
public class App extends Application {

    private MainController mainController;
    private ApiSimulada apiSimulada;

    @Override
    public void init() {
        String urlExterna = System.getProperty("algolab.api.url");
        if (urlExterna != null && !urlExterna.isBlank()) {
            CenarioApiService.configurar(urlExterna.trim());
            return;
        }
        apiSimulada = new ApiSimulada();
        try {
            CenarioApiService.configurar(apiSimulada.iniciar());
        } catch (IOException e) {
            // Sem API o app continua abrindo: as telas mostram o erro de
            // comunicação e o Visualizador funciona normalmente (offline).
            System.err.println("Não foi possível iniciar a API simulada: " + e.getMessage());
            CenarioApiService.configurar("http://localhost:" + ApiSimulada.PORTA_PADRAO);
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("main.fxml"));
        Parent root = loader.load();
        mainController = loader.getController();

        Scene scene = new Scene(root, 1280, 760);
        stage.setScene(scene);
        stage.setMinWidth(1180);
        stage.setMinHeight(700);
        stage.setTitle("AlgoLab");
        mainController.atualizarTituloJanela();
        stage.show();
    }

    @Override
    public void stop() {
        if (mainController != null) {
            mainController.encerrar();
        }
        if (apiSimulada != null) {
            apiSimulada.parar();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
