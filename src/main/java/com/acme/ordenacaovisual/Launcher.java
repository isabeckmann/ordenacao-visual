package com.acme.ordenacaovisual;

/**
 * Main-Class do .jar executável (gerado pelo Maven Shade Plugin).
 *
 * Por que existe: quando a classe principal de um .jar estende
 * javafx.application.Application e o JavaFX está no classpath (e não no
 * module-path), o Java recusa iniciar com "JavaFX runtime components are
 * missing". Uma classe comum que apenas chama App.main() evita essa checagem.
 */
public final class Launcher {

    private Launcher() { }

    public static void main(String[] args) {
        App.main(args);
    }
}
