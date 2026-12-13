package com.acme.ordenacaovisual.api;

import com.acme.ordenacaovisual.Cenario;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/**
 * Camada de comunicação com a API REST de cenários (java.net.http.HttpClient).
 *
 * Operações HTTP:
 * <pre>
 *   GET    /cenarios        -> listar()
 *   POST   /cenarios        -> criar(cenario)
 *   PUT    /cenarios/{id}   -> atualizar(cenario)
 *   DELETE /cenarios/{id}   -> excluir(id)
 * </pre>
 *
 * Todas as chamadas são ASSÍNCRONAS (sendAsync) e devolvem CompletableFuture,
 * então a interface nunca congela esperando a rede. Quem chama deve voltar
 * para a thread da UI com Platform.runLater() antes de mexer na tela.
 *
 * Em caso de erro o future termina com {@link ApiException} (use
 * {@link ApiException#de(Throwable)} para obter a mensagem amigável).
 *
 * Esta classe não conhece JavaFX: só HTTP e JSON.
 */
public class CenarioApiService {

    private static final Duration TIMEOUT_CONEXAO = Duration.ofSeconds(3);
    private static final Duration TIMEOUT_REQUISICAO = Duration.ofSeconds(8);

    /**
     * Endereço sem nenhum servidor escutando. Usado por "Simular Falha de Rede":
     * a requisição sai de verdade e falha de verdade (conexão recusada).
     */
    private static final String URL_INALCANCAVEL = "http://127.0.0.1:9";

    private static volatile CenarioApiService instancia;

    private final HttpClient http;
    private final String baseUrl;
    private final AtomicBoolean falharProximaRequisicao = new AtomicBoolean(false);

    public CenarioApiService(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT_CONEXAO)
                .build();
    }

    // ------------------------------------------------------------------
    // Instância compartilhada pelas telas (configurada pelo App)
    // ------------------------------------------------------------------

    public static void configurar(String baseUrl) {
        instancia = new CenarioApiService(baseUrl);
    }

    public static CenarioApiService getInstancia() {
        CenarioApiService s = instancia;
        if (s == null) {
            throw new IllegalStateException("CenarioApiService não configurado (chame configurar no App).");
        }
        return s;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    /** A PRÓXIMA requisição (qualquer método) vai falhar por falta de conexão. */
    public void simularFalhaNaProximaRequisicao() {
        falharProximaRequisicao.set(true);
    }

    // ------------------------------------------------------------------
    // Operações
    // ------------------------------------------------------------------

    /** GET /cenarios */
    public CompletableFuture<List<Cenario>> listar() {
        HttpRequest req = base("/cenarios")
                .GET()
                .build();
        return enviar(req, 200, CenarioJson::listaDoJson);
    }

    /** POST /cenarios — devolve o cenário criado, já com o id gerado pela API. */
    public CompletableFuture<Cenario> criar(Cenario cenario) {
        HttpRequest req = base("/cenarios")
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(CenarioJson.paraJson(cenario), StandardCharsets.UTF_8))
                .build();
        return enviar(req, 201, CenarioJson::doJson);
    }

    /** PUT /cenarios/{id} — substitui o cenário inteiro. */
    public CompletableFuture<Cenario> atualizar(Cenario cenario) {
        if (cenario.getId() == null) {
            return CompletableFuture.failedFuture(
                    new ApiException(0, "Cenário sem id: não é possível atualizar."));
        }
        HttpRequest req = base("/cenarios/" + cenario.getId())
                .header("Content-Type", "application/json; charset=utf-8")
                .PUT(HttpRequest.BodyPublishers.ofString(CenarioJson.paraJson(cenario), StandardCharsets.UTF_8))
                .build();
        return enviar(req, 200, CenarioJson::doJson);
    }

    /** DELETE /cenarios/{id} */
    public CompletableFuture<Void> excluir(long id) {
        HttpRequest req = base("/cenarios/" + id)
                .DELETE()
                .build();
        return enviar(req, 204, corpo -> null);
    }

    // ------------------------------------------------------------------
    // Infraestrutura
    // ------------------------------------------------------------------

    private HttpRequest.Builder base(String caminho) {
        String raiz = falharProximaRequisicao.getAndSet(false) ? URL_INALCANCAVEL : baseUrl;
        return HttpRequest.newBuilder(URI.create(raiz + caminho))
                .timeout(TIMEOUT_REQUISICAO)
                .header("Accept", "application/json");
    }

    private <T> CompletableFuture<T> enviar(HttpRequest req, int statusEsperado, Function<String, T> conversor) {
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .handle((resp, erro) -> {
                    if (erro != null) {
                        throw ApiException.de(erro);
                    }
                    if (resp.statusCode() != statusEsperado) {
                        throw erroHttp(resp);
                    }
                    try {
                        return conversor.apply(resp.body());
                    } catch (IllegalArgumentException e) {
                        throw new ApiException(resp.statusCode(),
                                "A API respondeu em um formato inesperado.", e);
                    }
                });
    }

    /** Monta a mensagem de erro a partir do status e do campo "erro" do corpo. */
    private static ApiException erroHttp(HttpResponse<String> resp) {
        int status = resp.statusCode();
        String detalhe = null;
        try {
            Object corpo = Json.ler(resp.body());
            if (corpo instanceof Map) {
                Object e = ((Map<?, ?>) corpo).get("erro");
                if (e != null) detalhe = e.toString();
            }
        } catch (IllegalArgumentException ignorado) {
            // corpo não é JSON: fica só a mensagem padrão
        }

        String mensagem;
        if (status == 400) {
            mensagem = "Dados recusados pela API" + (detalhe != null ? ": " + detalhe : ".");
        } else if (status == 404) {
            mensagem = "Cenário não encontrado na API (pode ter sido excluído).";
        } else if (status >= 500) {
            mensagem = "Erro interno na API (HTTP " + status + "). Tente novamente.";
        } else {
            mensagem = "A API respondeu com HTTP " + status + (detalhe != null ? ": " + detalhe : ".");
        }
        return new ApiException(status, mensagem);
    }
}
