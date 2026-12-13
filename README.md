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
App ──> sobe a ApiSimulada (HTTP local) e abre main.fxml + MainController
          ├── visualizador.fxml + VisualizadorController   (motor de animação)
          ├── cenarios_api.fxml + CenariosController       (lista da API)
          └── formulario.fxml   + FormularioController     (novo/editar cenário)

Interface (View/Controller): *.fxml, style.css, *Controller, Dialogos, Mensagens
Model:       Cenario, AlgoritmoOrdenacao, InfoAlgoritmo, CatalogoAlgoritmos, algoritmos
Validação:   ValidadorCenario            (sem JavaFX: usado pela tela e pela API)
Comunicação: api/CenarioApiService       (HttpClient assíncrono, sem JavaFX)
             api/CenarioJson, api/Json   (conversão JSON)
             api/ApiException            (erro com mensagem para o usuário)
API:         api/ApiSimulada             (servidor HTTP REST em memória)
Contrato:    VisualizadorCallback        (algoritmo -> visualizador)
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

## API REST de cenários

Ao abrir, o app inicia uma **API REST simulada** (`ApiSimulada`, feita com o
`HttpServer` do próprio JDK) em `http://localhost:8085` — se a porta estiver
ocupada, usa outra livre (aparece no topo da tela Cenários). Os dados ficam em
memória e voltam ao estado inicial ao reiniciar o app. Cada resposta tem 700 ms
de atraso para imitar a rede. O app conversa com ela **só por HTTP**, pelo
`CenarioApiService` (`java.net.http.HttpClient`, chamadas assíncronas).

| Método | Rota | Uso no app | Respostas |
|---|---|---|---|
| `GET` | `/cenarios` | abrir a tela Cenários / botão Atualizar | 200 |
| `POST` | `/cenarios` | Salvar no formulário (novo) | 201, 400 |
| `PUT` | `/cenarios/{id}` | Editar → Salvar alterações | 200, 400, 404 |
| `DELETE` | `/cenarios/{id}` | Excluir (com confirmação) | 204, 404 |

Com o app aberto dá para testar no terminal:

```bash
curl http://localhost:8085/cenarios
curl -X POST http://localhost:8085/cenarios -H "Content-Type: application/json" \
     -d '{"titulo":"Teste curl","algoritmo":"Bubble Sort","valores":[5,3,8,1,9],"dificuldade":"Fácil","descricao":"Criado pelo terminal","emailAutor":"a@b.com"}'
```

Para usar outra API com as mesmas rotas (ex.: json-server), rode com
`-Dalgolab.api.url=http://localhost:3000`.

## Requisitos da Unidade 3 → onde estão

| Requisito | Onde |
|---|---|
| 3 telas com navegação, campos identificados e visual padronizado | Visualizador, Cenários e Novo Cenário no menu lateral (`MainController`, tela ativa destacada); todas com título, rótulos e `style.css` |
| 3 interações além da navegação | Cenários: busca por texto, filtros por algoritmo e dificuldade, seleção + "Carregar no Visualizador" (ou duplo clique), exclusão com confirmação, edição |
| Formulário com 5+ campos e validação | 6 campos obrigatórios; regras extras: título ≥ 5 caracteres, 5 a 50 valores inteiros de 1 a 300, descrição ≤ 200 caracteres (contador), e-mail válido. Erro abaixo do campo + borda vermelha |
| 3 operações HTTP (GET + 2) | GET, POST, PUT e DELETE (tabela acima) |
| Carregamento, sucesso e erro | `ProgressIndicator` + mensagens ⏳/✔/✖ (`Mensagens`) nas telas Cenários e Formulário; diálogos de sucesso/erro |
| Falha de comunicação com nova tentativa | Botão **Simular falha de rede**: a próxima requisição vai para um endereço sem servidor e falha de verdade; a tabela continua utilizável e **Tentar novamente** repete a operação. No formulário, os dados ficam preenchidos para reenviar |
| Separação interface / validação / API | `*Controller` + FXML · `ValidadorCenario` · pacote `api` |

### Roteiro sugerido para a apresentação

1. **Visualizador:** escolher algoritmo e cenário, Ordenar, Pausar, Próximo passo.
2. **Cenários:** a lista chega por GET (indicador de carregamento); buscar "quick",
   filtrar por dificuldade, Limpar filtros.
3. Selecionar um cenário → **Carregar no Visualizador** → Ordenar.
4. **Novo Cenário:** clicar em Salvar vazio (erros em todos os campos), corrigir
   e salvar (POST) → volta para Cenários com o item novo.
5. **Editar** esse cenário → mudar a dificuldade → Salvar alterações (PUT).
6. **Excluir** → confirmar (DELETE).
7. **Simular falha de rede** → mensagem de erro, a tabela continua funcionando →
   **Tentar novamente** → sucesso.
