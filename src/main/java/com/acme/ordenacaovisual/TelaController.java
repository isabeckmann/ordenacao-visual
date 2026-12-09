package com.acme.ordenacaovisual;

/**
 * Interface opcional para os controllers das telas que ficam no centro do
 * menu lateral (Visualizador, Cenários, Novo Cenário).
 *
 * Se o controller de uma tela implementar esta interface, o
 * {@link MainController} entrega a si mesmo logo após carregar o FXML e
 * avisa toda vez que a tela volta a ser exibida.
 *
 * Exemplo de uso no CenariosController:
 * <pre>
 * public class CenariosController implements TelaController {
 *     private MainController main;
 *
 *     public void setMainController(MainController main) { this.main = main; }
 *
 *     public void aoExibir() { atualizarLista(); }   // recarrega via GET
 *
 *     private void carregarNoVisualizador() {
 *         Cenario c = tabelaCenarios.getSelectionModel().getSelectedItem();
 *         main.abrirNoVisualizador(c.getTitulo(), c.getAlgoritmo(), c.getValoresComoArray());
 *     }
 * }
 * </pre>
 */
public interface TelaController {

    /** Recebe a referência do controller principal (navegação/integração). */
    default void setMainController(MainController main) { }

    /** Chamado sempre que a tela é colocada no centro da janela. */
    default void aoExibir() { }

    /** Chamado quando o usuário sai desta tela para outra. */
    default void aoOcultar() { }

    /** Chamado ao fechar a aplicação (parar threads, cancelar requisições). */
    default void aoEncerrar() { }
}
