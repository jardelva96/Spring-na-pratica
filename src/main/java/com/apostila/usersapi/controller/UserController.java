package com.apostila.usersapi.controller;

import com.apostila.usersapi.dto.ChangePasswordRequest;
import com.apostila.usersapi.dto.UpdateUserRequest;
import com.apostila.usersapi.dto.UserCreateRequest;
import com.apostila.usersapi.dto.UserResponse;
import com.apostila.usersapi.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// ═══════════════════════════════════════════════════════════════════════════════
//  O QUE É UM CONTROLLER? (conceito fundamental)
// ───────────────────────────────────────────────────────────────────────────────
//  O Controller é a "porta de entrada" da sua API.
//  É a camada que fica entre o cliente (Postman, browser, app mobile)
//  e a lógica de negócio (Service).
//
//  ANALOGIA:
//  O Controller é como um atendente de restaurante:
//    - Recebe o pedido do cliente (requisição HTTP)
//    - Anota o pedido (extrai dados: path, body, query params)
//    - Leva para a cozinha (Service)
//    - Traz o prato pronto para o cliente (resposta HTTP com JSON)
//  O atendente NÃO cozinha (regras de negócio) e NÃO vai ao estoque (banco).
//
//  ARQUITETURA REST (Representational State Transfer):
//  REST é um estilo arquitetural para APIs web. Os princípios básicos:
//    1. Recursos identificados por URLs (/api/users, /api/users/5)
//    2. Verbos HTTP definem a operação:
//       GET    → ler dados (não altera estado)
//       POST   → criar novo recurso
//       PUT    → substituir recurso completo
//       PATCH  → atualizar parcialmente
//       DELETE → remover recurso
//    3. Respostas com código HTTP semântico (200, 201, 204, 400, 404, 409...)
//    4. Stateless: cada requisição contém tudo que o servidor precisa
//
//  ENDPOINTS DESTA APLICAÇÃO:
//  ┌────────────┬───────────────────────────────┬────────────────────────────┐
//  │  Verbo     │  URL                          │  O que faz                 │
//  ├────────────┼───────────────────────────────┼────────────────────────────┤
//  │  GET       │  /api/users                   │  Lista todos ativos        │
//  │  GET       │  /api/users/{id}              │  Busca por ID              │
//  │  GET       │  /api/users/search?name=...   │  Busca por nome            │
//  │  POST      │  /api/users                   │  Cria usuário              │
//  │  PUT       │  /api/users/{id}              │  Atualiza dados            │
//  │  PATCH     │  /api/users/{id}/password     │  Troca senha               │
//  │  DELETE    │  /api/users/{id}              │  Desativa (soft delete)    │
//  │  PATCH     │  /api/users/{id}/reactivate   │  Reativa usuário           │
//  └────────────┴───────────────────────────────┴────────────────────────────┘
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * CONTROLLER DE USUÁRIOS
 * ─────────────────────────────────────────────────────────────────────────────
 * @RestController = @Controller + @ResponseBody
 *
 * @Controller:
 *   Marca a classe como um componente que trata requisições HTTP.
 *   O DispatcherServlet (componente central do Spring MVC) roteia
 *   as requisições para o Controller correto baseado na URL.
 *
 * @ResponseBody:
 *   Faz o Spring serializar o objeto de retorno em JSON automaticamente.
 *   O Jackson (biblioteca JSON incluída no Spring Boot) cuida disso.
 *   Sem @ResponseBody, o Spring tentaria renderizar uma view HTML.
 *
 * @RequestMapping("/api/users"):
 *   Prefixo de URL para TODOS os métodos desta classe.
 *   Qualquer @GetMapping, @PostMapping, etc. herda este prefixo.
 *   Ex: @GetMapping("/{id}") → responde à URL /api/users/{id}
 *
 * @Tag (Swagger):
 *   Agrupa os endpoints na documentação do Swagger UI.
 *   Acesse: http://localhost:8080/swagger-ui.html
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Usuários", description = "CRUD completo de usuários com soft delete e busca")
public class UserController {

    // O Controller depende apenas do Service — nunca do Repository diretamente!
    // Isso mantém a separação de responsabilidades.
    private final UserService userService;

    // Injeção via construtor — sem @Autowired (desnecessário com um único construtor)
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  GET /api/users — LISTAR TODOS OS USUÁRIOS ATIVOS
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * @GetMapping — mapeia requisições HTTP GET para este método.
     * Sem parâmetro de rota → responde ao exato /api/users
     *
     * ResponseEntity.ok(body):
     *   Equivale a: ResponseEntity.status(HttpStatus.OK).body(body)
     *   HTTP 200 = "deu certo, aqui está o que você pediu"
     *
     * List<UserResponse> — retorna uma lista JSON:
     *   []            → lista vazia (se não houver usuários)
     *   [{...}, {...}] → array com objetos de usuário
     */
    @GetMapping
    @Operation(
        summary     = "Listar todos os usuários ativos",
        description = "Retorna todos os usuários com active=true, ordenados por nome. " +
                      "Usuários desativados (soft delete) não aparecem aqui."
    )
    @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso (pode ser vazia)")
    public ResponseEntity<List<UserResponse>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  GET /api/users/search?name=silva — BUSCAR POR NOME
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Endpoint de busca por nome com correspondência parcial.
     *
     * @GetMapping("/search") → responde a GET /api/users/search
     *
     * @RequestParam String name:
     *   Captura o parâmetro de query da URL: ?name=silva
     *   Se não enviado, usa "" (string vazia) → retorna todos os ativos
     *
     *   Diferença entre @PathVariable e @RequestParam:
     *     @PathVariable → /api/users/{id}  → parte da URL: /api/users/5
     *     @RequestParam → /api/users?name=x → parâmetro de query: ?name=joao
     *
     * required = false:
     *   O parâmetro não é obrigatório.
     *   /api/users/search          → name = "" (valor default)
     *   /api/users/search?name=joao → name = "joao"
     *
     * defaultValue = "":
     *   Se não enviado, usa string vazia → searchByName("") → retorna todos
     *
     * Exemplos de uso:
     *   GET /api/users/search?name=silva → busca "silva" no nome
     *   GET /api/users/search?name=JOÃO  → case-insensitive
     *   GET /api/users/search            → retorna todos (sem filtro)
     */
    @GetMapping("/search")
    @Operation(
        summary     = "Buscar usuários por nome",
        description = "Busca parcial e case-insensitive pelo nome do usuário. " +
                      "Sem ?name= retorna todos os ativos."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Resultados da busca (pode ser lista vazia)")
    })
    public ResponseEntity<List<UserResponse>> search(
            @Parameter(description = "Texto para buscar no nome (parcial, case-insensitive)",
                       example = "silva")
            @RequestParam(required = false, defaultValue = "") String name) {

        return ResponseEntity.ok(userService.searchByName(name));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  GET /api/users/{id} — BUSCAR POR ID
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * @PathVariable Long id:
     *   {id} na URL é um "template variable" — um valor variável.
     *   GET /api/users/42 → o Spring extrai "42" e injeta como id = 42L
     *
     *   Conversão automática: "42" (String da URL) → 42 (Long Java)
     *   Se converter falhar (ex: /api/users/abc):
     *     MethodArgumentTypeMismatchException → GlobalExceptionHandler → HTTP 400
     *
     * Se o usuário não for encontrado:
     *   UserService lança UserNotFoundException
     *   GlobalExceptionHandler captura → HTTP 404 com mensagem clara
     */
    @GetMapping("/{id}")
    @Operation(
        summary     = "Buscar usuário por ID",
        description = "Retorna o usuário com o ID informado. " +
                      "Retorna 404 se não existir ou estiver desativado."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuário encontrado"),
        @ApiResponse(responseCode = "400", description = "ID inválido (deve ser um número)"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<UserResponse> findById(
            @Parameter(description = "ID numérico do usuário", example = "1")
            @PathVariable Long id) {

        return ResponseEntity.ok(userService.findById(id));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  POST /api/users — CRIAR NOVO USUÁRIO
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * @PostMapping — mapeia requisições HTTP POST para este método.
     *
     * @Valid @RequestBody UserCreateRequest request:
     *   @RequestBody → deserializa o corpo JSON da requisição para o objeto Java
     *     O Jackson lê o JSON e cria um UserCreateRequest com os dados.
     *     Se o JSON for mal formatado: HttpMessageNotReadableException → 400
     *
     *   @Valid → dispara as validações do Bean Validation no objeto
     *     Valida todos os campos com @NotBlank, @Email, @ValidPassword, etc.
     *     Se algum falhar: MethodArgumentNotValidException → GlobalExceptionHandler → 400
     *     A validação ocorre ANTES de chamar este método.
     *
     * ResponseEntity<UserResponse>:
     *   Permite controlar status HTTP + corpo da resposta + headers.
     *
     * HTTP 201 Created:
     *   Semanticamente correto para criação de recurso.
     *   Diferente de 200 (OK) — indica que um NOVO recurso foi criado.
     *   Em APIs profissionais, o header "Location" também seria incluído
     *   com a URL do novo recurso: Location: /api/users/42
     *
     * CORPO DA REQUISIÇÃO (JSON esperado):
     * {
     *   "name": "João Silva",
     *   "email": "joao@email.com",
     *   "password": "MinhaSenh@123",
     *   "phone": "(11) 98765-4321"  // opcional
     * }
     */
    @PostMapping
    @Operation(
        summary     = "Criar novo usuário",
        description = "Cria um usuário com nome, email e senha. " +
                      "Email deve ser único. Senha: mín. 8 chars, 1 maiúscula, 1 minúscula, 1 número."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Usuário criado com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos (validação falhou)"),
        @ApiResponse(responseCode = "409", description = "Email já cadastrado")
    })
    public ResponseEntity<UserResponse> create(
            @Valid @RequestBody UserCreateRequest request) {

        UserResponse response = userService.create(request);

        return ResponseEntity
                .status(HttpStatus.CREATED) // HTTP 201 (não use .ok() — seria 200)
                .body(response);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  PUT /api/users/{id} — ATUALIZAR DADOS DO USUÁRIO
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * PUT vs PATCH — diferença importante:
     * ─────────────────────────────────────────────────────────────────────────
     * PUT    = substituição COMPLETA do recurso
     *          Todos os campos devem ser enviados — o que não vier é considerado null.
     *          Ex: PUT /api/users/5 com apenas "name" → email e phone ficariam null!
     *
     * PATCH  = atualização PARCIAL
     *          Apenas os campos enviados são atualizados — os outros ficam como estão.
     *          Ex: PATCH /api/users/5 com apenas "name" → só o nome muda.
     *
     * Nesta API, usamos PUT mas aceitamos apenas os campos que fazem sentido
     * atualizar (name, email, phone) — na prática se comporta como PATCH.
     * É uma simplificação didática!
     *
     * CORPO DA REQUISIÇÃO:
     * {
     *   "name": "João Santos",
     *   "email": "joao.novo@email.com",
     *   "phone": "(21) 98765-0000"
     * }
     */
    @PutMapping("/{id}")
    @Operation(
        summary     = "Atualizar dados do usuário",
        description = "Atualiza nome, email e telefone. Para trocar a senha, " +
                      "use o endpoint PATCH /api/users/{id}/password."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Dados atualizados com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado"),
        @ApiResponse(responseCode = "409", description = "Email em uso por outro usuário")
    })
    public ResponseEntity<UserResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {

        return ResponseEntity.ok(userService.update(id, request));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  PATCH /api/users/{id}/password — ALTERAR SENHA
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Endpoint dedicado para troca de senha.
     *
     * Por que um endpoint separado e não incluir no PUT?
     * ─────────────────────────────────────────────────────────────────────────
     * 1. SEGURANÇA: troca de senha exige confirmação da senha atual
     *    — é uma operação sensível que merece fluxo próprio.
     * 2. EXPERIÊNCIA: no front-end, normalmente há uma tela separada
     *    para "trocar senha" — faz sentido ter um endpoint dedicado.
     * 3. CLAREZA: PATCH /api/users/5/password deixa a intenção óbvia na URL.
     *
     * @ResponseStatus(HttpStatus.NO_CONTENT) + retorno void:
     *   Após trocar a senha com sucesso, não há dado útil para retornar.
     *   HTTP 204 = "operação bem-sucedida, sem conteúdo no corpo da resposta".
     *
     * CORPO DA REQUISIÇÃO:
     * {
     *   "currentPassword": "SenhaAtual@123",
     *   "newPassword":     "NovaSenha@456",
     *   "confirmPassword": "NovaSenha@456"
     * }
     */
    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT) // HTTP 204 — sem corpo na resposta
    @Operation(
        summary     = "Alterar senha do usuário",
        description = "Exige a senha atual para confirmar identidade, " +
                      "a nova senha e sua confirmação."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Senha alterada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos ou senhas não coincidem"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public void changePassword(
            @Parameter(description = "ID do usuário", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody ChangePasswordRequest request) {

        userService.changePassword(id, request);
        // O método retorna void — o HTTP 204 é definido pelo @ResponseStatus acima
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  DELETE /api/users/{id} — DESATIVAR (SOFT DELETE)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * @DeleteMapping — mapeia HTTP DELETE.
     *
     * @ResponseStatus(HttpStatus.NO_CONTENT):
     *   HTTP 204 = "operação bem-sucedida, sem corpo na resposta".
     *   Convenção REST para DELETE bem-sucedido.
     *   O método retorna void — não há dados para retornar.
     *
     * Por que não retornar o usuário desativado?
     *   Convenção REST: DELETE não inclui corpo na resposta.
     *   Se o cliente quiser confirmar, faz GET /api/users/{id} depois.
     *
     * SOFT DELETE = desativação, não remoção!
     *   O registro permanece no banco com active = false.
     *   GET /api/users não mostrará mais este usuário.
     *   Para restaurar: PATCH /api/users/{id}/reactivate
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT) // HTTP 204
    @Operation(
        summary     = "Desativar usuário (soft delete)",
        description = "Marca o usuário como inativo — não apaga do banco. " +
                      "O usuário some das listagens mas pode ser reativado."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Usuário desativado com sucesso"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public void deactivate(
            @Parameter(description = "ID do usuário a desativar", example = "1")
            @PathVariable Long id) {

        userService.deactivate(id);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  PATCH /api/users/{id}/reactivate — REATIVAR USUÁRIO
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Reativa um usuário desativado.
     *
     * PATCH é correto aqui — é uma atualização parcial
     * (apenas o campo "active" muda de false para true).
     *
     * A sub-rota /reactivate torna a intenção explícita:
     *   PATCH /api/users/5/reactivate  → reativar o usuário 5
     *   Melhor que apenas: PATCH /api/users/5 com body {"active": true}
     *   pois evita que o cliente precise saber a estrutura interna.
     *
     * Retorna o usuário reativado com HTTP 200 — assim o cliente pode
     * confirmar imediatamente que o usuário voltou ao status ativo.
     */
    @PatchMapping("/{id}/reactivate")
    @Operation(
        summary     = "Reativar usuário desativado",
        description = "Restaura um usuário que foi desativado. " +
                      "O usuário volta a aparecer nas listagens."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Usuário reativado com sucesso"),
        @ApiResponse(responseCode = "404", description = "Usuário não encontrado")
    })
    public ResponseEntity<UserResponse> reactivate(
            @Parameter(description = "ID do usuário a reativar", example = "1")
            @PathVariable Long id) {

        return ResponseEntity.ok(userService.reactivate(id));
    }
}
