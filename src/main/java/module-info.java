module com.acme.ordenacaovisual {
    requires javafx.controls;
    requires javafx.fxml;
    // HttpClient usado pelo CenarioApiService (consumo da API REST)
    requires java.net.http;

    opens com.acme.ordenacaovisual to javafx.fxml;
    exports com.acme.ordenacaovisual;
}
