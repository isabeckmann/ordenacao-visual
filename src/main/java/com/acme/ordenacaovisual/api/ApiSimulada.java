package com.acme.ordenacaovisual.api;

import com.acme.ordenacaovisual.Cenario;
import com.acme.ordenacaovisual.ValidadorCenario;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * API REST SIMULADA: um servidor HTTP de verdade (com.sun.net.httpserver),
 * rodando dentro do próprio app em http://localhost:8085, com os dados em memória.
 *
 * O app conversa com ela só por HTTP (via {@link CenarioApiService}), exatamente
 * como faria com uma API remota. Dá para testar fora do app também:
 * <pre>
 *   curl http://localhost:8085/cenarios
 * </pre>
 *
 * Rotas:
 * <pre>
 *   GET    /cenarios        200 lista
 *   GET    /cenarios/{id}   200 cenário | 404
 *   POST   /cenarios        201 criado  | 400 dados inválidos
 *   PUT    /cenarios/{id}   200 atualizado | 400 | 404
 *   DELETE /cenarios/{id}   204 | 404
 * </pre>
 *
 * Cada resposta tem um atraso de {@link #LATENCIA_MS} ms para imitar a rede e
 * deixar visível o indicador de carregamento na interface.
 * Os dados voltam ao estado inicial sempre que o app é reiniciado.
 */
public class ApiSimulada {

    public static final int PORTA_PADRAO = 8085;
    private static final long LATENCIA_MS = 700;

    private final Map<Long, Cenario> banco = new LinkedHashMap<>();
    private long proximoId = 1;

    private HttpServer servidor;
    private ExecutorService executor;

    public ApiSimulada() {
        popularDadosIniciais();
    }

    // ------------------------------------------------------------------
    // Ciclo de vida
    // ------------------------------------------------------------------

    /**
     * Inicia o servidor na porta padrão; se ela estiver ocupada, usa uma porta livre.
     *
     * @return URL base, por exemplo http://localhost:8085
     */
    public String iniciar() throws IOException {
        try {
            servidor = criarServidor(PORTA_PADRAO);
        } catch (BindException portaOcupada) {
            servidor = criarServidor(0); // 0 = o sistema escolhe uma porta livre
        }
        executor = Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "api-simulada");
            t.setDaemon(true);
            return t;
        });
        servidor.setExecutor(executor);
        servidor.createContext("/cenarios", this::tratar);
        servidor.start();

        String url = "http://localhost:" + servidor.getAddress().getPort();
        System.out.println("[API simulada] rodando em " + url + "/cenarios");
        return url;
    }

    public void parar() {
        if (servidor != null) {
            servidor.stop(0);
            servidor = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    private static HttpServer criarServidor(int porta) throws IOException {
        // Só aceita conexões da própria máquina.
        return HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), porta), 0);
    }

    // ------------------------------------------------------------------
    // Roteamento
    // ------------------------------------------------------------------

    private void tratar(HttpExchange ex) throws IOException {
        String metodo = ex.getRequestMethod();
        String caminho = ex.getRequestURI().getPath();
        int status;
        try {
            simularLatencia();

            // "/cenarios" ou "/cenarios/" -> sem id; "/cenarios/7" -> id 7
            String resto = caminho.substring("/cenarios".length());
            if (resto.startsWith("/")) resto = resto.substring(1);
            Long id = null;
            if (!resto.isEmpty()) {
                try {
                    id = Long.parseLong(resto);
                } catch (NumberFormatException e) {
                    status = responderErro(ex, 404, "Recurso não encontrado: " + caminho);
                    log(metodo, caminho, status);
                    return;
                }
            }

            if (id == null) {
                switch (metodo) {
                    case "GET":  status = listar(ex); break;
                    case "POST": status = criar(ex); break;
                    default:     status = metodoNaoPermitido(ex, "GET, POST");
                }
            } else {
                switch (metodo) {
                    case "GET":    status = buscar(ex, id); break;
                    case "PUT":    status = atualizar(ex, id); break;
                    case "DELETE": status = excluir(ex, id); break;
                    default:       status = metodoNaoPermitido(ex, "GET, PUT, DELETE");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            status = responderErro(ex, 503, "Servidor encerrando.");
        } catch (RuntimeException e) {
            status = responderErro(ex, 500, "Erro interno: " + e.getMessage());
        }
        log(metodo, caminho, status);
    }

    // ------------------------------------------------------------------
    // Handlers
    // ------------------------------------------------------------------

    private int listar(HttpExchange ex) throws IOException {
        List<Cenario> copia = new ArrayList<>();
        synchronized (banco) {
            for (Cenario c : banco.values()) copia.add(c.copiar());
        }
        return responder(ex, 200, CenarioJson.listaParaJson(copia));
    }

    private int buscar(HttpExchange ex, long id) throws IOException {
        Cenario c;
        synchronized (banco) {
            c = banco.get(id);
            c = c == null ? null : c.copiar();
        }
        if (c == null) return responderErro(ex, 404, "Cenário " + id + " não encontrado.");
        return responder(ex, 200, CenarioJson.paraJson(c));
    }

    private int criar(HttpExchange ex) throws IOException {
        Cenario novo;
        try {
            novo = CenarioJson.doJson(lerCorpo(ex));
        } catch (IllegalArgumentException e) {
            return responderErro(ex, 400, e.getMessage());
        }
        String erro = validar(novo);
        if (erro != null) return responderErro(ex, 400, erro);

        synchronized (banco) {
            novo.setId(proximoId++);
            banco.put(novo.getId(), novo.copiar());
        }
        ex.getResponseHeaders().set("Location", "/cenarios/" + novo.getId());
        return responder(ex, 201, CenarioJson.paraJson(novo));
    }

    private int atualizar(HttpExchange ex, long id) throws IOException {
        Cenario dados;
        try {
            dados = CenarioJson.doJson(lerCorpo(ex));
        } catch (IllegalArgumentException e) {
            return responderErro(ex, 400, e.getMessage());
        }
        String erro = validar(dados);
        if (erro != null) return responderErro(ex, 400, erro);

        dados.setId(id); // o id da URL é o que vale
        synchronized (banco) {
            if (!banco.containsKey(id)) {
                return responderErro(ex, 404, "Cenário " + id + " não encontrado.");
            }
            banco.put(id, dados.copiar());
        }
        return responder(ex, 200, CenarioJson.paraJson(dados));
    }

    private int excluir(HttpExchange ex, long id) throws IOException {
        Cenario removido;
        synchronized (banco) {
            removido = banco.remove(id);
        }
        if (removido == null) return responderErro(ex, 404, "Cenário " + id + " não encontrado.");
        ex.sendResponseHeaders(204, -1); // sem corpo
        ex.close();
        return 204;
    }

    private int metodoNaoPermitido(HttpExchange ex, String permitidos) throws IOException {
        ex.getResponseHeaders().set("Allow", permitidos);
        return responderErro(ex, 405, "Método não permitido.");
    }

    /** O servidor também valida: nunca confie só na validação da interface. */
    private static String validar(Cenario c) {
        String[] erros = {
                ValidadorCenario.validarTitulo(c.getTitulo()),
                ValidadorCenario.validarAlgoritmo(c.getAlgoritmo()),
                ValidadorCenario.validarValores(c.getValoresComoTexto()),
                ValidadorCenario.validarDificuldade(c.getDificuldade()),
                ValidadorCenario.validarDescricao(c.getDescricao()),
                ValidadorCenario.validarEmail(c.getEmailAutor())
        };
        for (String e : erros) {
            if (e != null) return e;
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Utilitários HTTP
    // ------------------------------------------------------------------

    private static String lerCorpo(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static int responder(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
        return status;
    }

    private static int responderErro(HttpExchange ex, int status, String mensagem) throws IOException {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("erro", mensagem);
        return responder(ex, status, Json.escrever(corpo));
    }

    private static void simularLatencia() throws InterruptedException {
        Thread.sleep(LATENCIA_MS);
    }

    private static void log(String metodo, String caminho, int status) {
        System.out.println("[API simulada] " + metodo + " " + caminho + " -> " + status);
    }

    // ------------------------------------------------------------------
    // Dados iniciais
    // ------------------------------------------------------------------

    private void popularDadosIniciais() {
        adicionar("Array invertido pequeno", "Bubble Sort",
                Arrays.asList(90, 80, 70, 60, 50, 40, 30, 20, 10), "Fácil",
                "Pior caso do Bubble Sort: todo par vizinho precisa ser trocado.",
                "grupo@unijui.edu.br");
        adicionar("Quase ordenado", "Insertion Sort",
                Arrays.asList(10, 20, 30, 50, 40, 60, 70, 90, 80, 100, 110, 120), "Fácil",
                "Mostra por que o Insertion Sort é rápido quando há poucos elementos fora do lugar.",
                "grupo@unijui.edu.br");
        adicionar("Mínimo sempre no fim", "Selection Sort",
                Arrays.asList(120, 140, 160, 180, 200, 220, 240, 260, 20), "Médio",
                "O Selection Sort faz o mesmo número de comparações em qualquer entrada.",
                "professor@unijui.edu.br");
        adicionar("Valores repetidos", "Quick Sort",
                Arrays.asList(60, 180, 60, 240, 120, 60, 180, 240, 120, 60, 180, 120, 240, 60), "Médio",
                "Partições com muitos valores iguais ao pivô.",
                "grupo@unijui.edu.br");
        adicionar("Ordenado (pior caso do pivô)", "Quick Sort",
                Arrays.asList(15, 30, 45, 60, 75, 90, 105, 120, 135, 150, 165, 180, 195, 210, 225), "Difícil",
                "Com o último elemento como pivô, um array já ordenado gera partições desbalanceadas: O(n²).",
                "professor@unijui.edu.br");
        adicionar("Divisão e conquista", "Merge Sort",
                Arrays.asList(270, 30, 210, 90, 150, 240, 60, 180, 120, 300, 15, 195, 105, 285, 45, 165), "Difícil",
                "Acompanhe as metades sendo intercaladas até formar o array ordenado.",
                "grupo@unijui.edu.br");
    }

    private void adicionar(String titulo, String algoritmo, List<Integer> valores,
                           String dificuldade, String descricao, String email) {
        long id = proximoId++;
        banco.put(id, new Cenario(id, titulo, algoritmo, valores, dificuldade, descricao, email));
    }
}
