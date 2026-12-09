# AlgoLab Desktop

Visualizador de algoritmos de ordenação em JavaFX, com repositório de cenários
consumido via API REST (Unidade 3 – Desenvolvimento Desktop).

## Requisitos

- JDK 17 ou superior (o JavaFX 21 vem pelo Maven, não precisa instalar)
- Maven 3.8+ (o NetBeans já traz um embutido)

## Como executar e empacotar

| Objetivo | Comando | Resultado |
|---|---|---|
| Rodar no desenvolvimento | `mvn clean javafx:run` | abre a janela |
| **.jar executável** | `mvn clean package` | `target/AlgoLab.jar` → `java -jar target/AlgoLab.jar` |
| Imagem com Java embutido (jlink) | `mvn clean javafx:jlink` | `target/AlgoLab/bin/AlgoLab` e `target/AlgoLab.zip` |
| Pacote nativo (jpackage) | `mvn clean package -Pinstalador` | `target/dist/AlgoLab/` (pasta pronta para copiar) |
| Instalador Windows | `mvn clean package -Pinstalador -Djpackage.tipo=exe` | `target/dist/AlgoLab-1.0.0.exe` (requer WiX Toolset) |

O `AlgoLab.jar` leva o JavaFX do sistema operacional em que foi gerado:
gere no Windows para rodar no Windows, no Linux para o Linux.

## Arquitetura (MVC + Serviços)

```
App ──> main.fxml + MainController         (janela, menu lateral, navegação)
          ├── visualizador.fxml + VisualizadorController   (motor de animação)
          ├── cenarios_api.fxml + CenariosController       (lista da API)
          └── formulario.fxml   + FormularioController     (novo cenário)

Model:     AlgoritmoOrdenacao, InfoAlgoritmo, CatalogoAlgoritmos, algoritmos
Contrato:  VisualizadorCallback  (algoritmo -> visualizador)
Serviços:  ValidadorCenario, CenarioApiService (HttpClient)
```

- **Navegação:** `MainController` troca o centro do `BorderPane`. Cada tela é
  carregada uma vez e fica em cache, então o estado se mantém ao trocar de tela.
  Se uma tela falhar ao carregar, aparece um aviso no lugar dela e o resto do
  app continua funcionando.
- **Integração entre telas:** controllers que implementam `TelaController`
  recebem o `MainController` e são avisados quando a tela aparece (`aoExibir`).
  Para mandar um cenário da API para o simulador:
  `main.abrirNoVisualizador(titulo, algoritmo, valores)`.
- **Concorrência:** o algoritmo roda numa thread de fundo; a UI só é alterada
  via `Platform.runLater()`. Pausa e passo a passo usam `wait/notifyAll`.
  Cada execução é identificada pela própria `Thread`, então ao gerar um novo
  array a execução antiga é cancelada e seus callbacks atrasados são ignorados.
- **Empacotamento:** `maven-shade-plugin` gera um único `.jar` com o JavaFX
  dentro. A `Main-Class` é `Launcher` (e não `App`) porque o Java recusa
  iniciar pelo classpath uma classe que estende `Application`.

## Como plugar um algoritmo (Pessoa 3)

1. Criar a classe implementando `AlgoritmoOrdenacao`.
2. Em `ordenar(...)`, chamar o callback a cada passo:
   `onComparar`, `onTrocar`, `onAtribuir`, `onDestacarLinha`, `onMarcarOrdenado`
   (o número da linha é o índice na lista de `getInfo().getPseudocodigo()`).
3. Registrar em `CatalogoAlgoritmos.criar()`.
