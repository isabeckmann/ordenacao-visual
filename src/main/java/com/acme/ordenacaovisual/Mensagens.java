package com.acme.ordenacaovisual;

import javafx.scene.control.Label;

/**
 * Padroniza as mensagens de status das telas (carregando, sucesso, erro,
 * informação): mesmo texto/ícone e mesma classe CSS em todo o app.
 */
public final class Mensagens {

    public enum Tipo {
        INFO("msg-info", ""),
        CARREGANDO("msg-carregando", "⏳ "),
        SUCESSO("msg-sucesso", "✔ "),
        ERRO("msg-erro", "✖ ");

        private final String classeCss;
        private final String prefixo;

        Tipo(String classeCss, String prefixo) {
            this.classeCss = classeCss;
            this.prefixo = prefixo;
        }
    }

    private Mensagens() { }

    public static void mostrar(Label label, Tipo tipo, String texto) {
        for (Tipo t : Tipo.values()) {
            label.getStyleClass().remove(t.classeCss);
        }
        label.getStyleClass().add(tipo.classeCss);
        label.setText(texto == null || texto.isEmpty() ? "" : tipo.prefixo + texto);
    }

    public static void limpar(Label label) {
        mostrar(label, Tipo.INFO, "");
    }
}
