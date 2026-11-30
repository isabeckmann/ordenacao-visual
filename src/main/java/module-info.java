module com.acme.ordenacaovisual {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.acme.ordenacaovisual to javafx.fxml;
    exports com.acme.ordenacaovisual;
}
