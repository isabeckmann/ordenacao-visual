package com.acme.ordenacaovisual;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Ponto de entrada JavaFX do AlgoLab.
 *
 * Carrega a janela principal (main.fxml: menu lateral + área central) e
 * delega toda a navegação ao {@link MainController}.
 *
 * Para executar pelo .jar "gordo" use a classe {@link Launcher}.
 */
public class App extends Application {

    private MainController mainController;

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("main.fxml"));
        Parent root = loader.load();
        mainController = loader.getController();

        Scene scene = new Scene(root, 1100, 680);
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(560);
        stage.setTitle("AlgoLab");
        mainController.atualizarTituloJanela();
        stage.show();
    }

    @Override
    public void stop() {
        if (mainController != null) {
            mainController.encerrar();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
