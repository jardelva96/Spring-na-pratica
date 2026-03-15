# Soluções dos Exercícios — Gabarito Comentado

> ⚠️ Tente resolver cada exercício antes de consultar esta seção!
> O aprendizado real acontece no momento do esforço — não na leitura da solução.

---

## Capítulo 6 — Flyway

### Solução 6.1 — Tabela de categorias

```sql
-- V6__create_categories_table.sql
CREATE TABLE categories (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(80)  NOT NULL UNIQUE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);
-- O UNIQUE cria automaticamente um índice — CREATE INDEX seria redundante aqui
COMMENT ON TABLE categories IS 'Categorias de classificação';
```

### Solução 6.2 — Coluna NOT NULL em tabela populada

```sql
-- V7__add_active_to_categories.sql
-- PASSO 1: nullable com default para não quebrar registros existentes
ALTER TABLE categories ADD COLUMN active BOOLEAN DEFAULT TRUE;
-- PASSO 2: garante valor em todos os registros
UPDATE categories SET active = TRUE WHERE active IS NULL;
-- PASSO 3: aplica NOT NULL com segurança
ALTER TABLE categories ALTER COLUMN active SET NOT NULL;
```

**Por que 3 passos?** Se você fizer `ADD COLUMN active BOOLEAN NOT NULL` diretamente
em uma tabela com dados, o PostgreSQL rejeita: os registros existentes não têm valor
para a nova coluna. O padrão de 3 passos resolve isso.

### Solução 6.3 — Seed de categorias

```sql
-- V8__seed_default_categories.sql
INSERT INTO categories (name) VALUES
    ('Tecnologia'),
    ('Negócios'),
    ('Ciência');
-- created_at e active usam os DEFAULTs definidos na criação da tabela
```

---

## Capítulo 7 — Entidade JPA

### Solução 7.1 — Campo updatedAt

```java
// Na entidade User.java — adicione:
@Column(name = "updated_at")
private LocalDateTime updatedAt;

@PreUpdate
protected void onUpdate() {
    updatedAt = LocalDateTime.now();
}
```

E a migration correspondente:
```sql
-- V4__add_updated_at_to_users.sql (já incluída no projeto)
ALTER TABLE users ADD COLUMN updated_at TIMESTAMP;
```

**Ponto importante:** `updated_at` deve ser nullable — é NULL até a primeira atualização.
Não use `NOT NULL` neste campo.

### Solução 7.2 — Entidade Category

```java
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80, unique = true)
    private String name;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // Getters e Setters...
}
```

### Solução 7.3 — Relacionamento User-Category

Migration:
```sql
-- V9__add_category_to_users.sql
ALTER TABLE users ADD COLUMN category_id BIGINT;
ALTER TABLE users ADD CONSTRAINT fk_user_category
    FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL;
CREATE INDEX idx_users_category_id ON users(category_id);
```

Entidade:
```java
// Na classe User.java — adicione:
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "category_id")  // nullable por padrão
private Category category;
```

---

## Capítulo 8 — Camadas

### Solução 8.1 — PUT /api/users/{id}

**UpdateUserRequest.java** — já incluído no projeto principal.

**UserService.java** — método `update()` já incluído no projeto principal.
Ponto-chave da lógica de email:
```java
boolean emailChanging = !user.getEmail().equals(newEmail);
if (emailChanging && userRepository.existsByEmail(newEmail)) {
    throw new EmailAlreadyExistsException(newEmail);
}
```
Por que esta verificação? O usuário pode atualizar o nome mantendo o mesmo email.
Verificar apenas `existsByEmail` sem comparar com o email atual causaria falso positivo.

### Solução 8.2 — DELETE com soft delete

```java
// UserService.java
@Transactional
public void deactivate(Long id) {
    User user = userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException(id));
    if (Boolean.FALSE.equals(user.getActive())) return; // idempotente
    user.setActive(false);
    userRepository.save(user);
}

// UserController.java
@DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void deactivate(@PathVariable Long id) {
    userService.deactivate(id);
}
```

### Solução 8.3 — Busca por nome

```java
// UserRepository.java
List<User> findByNameContainingIgnoreCaseAndActiveTrue(String name);

// UserController.java
@GetMapping("/search")
public ResponseEntity<List<UserResponse>> search(
        @RequestParam String name) {
    return ResponseEntity.ok(userService.searchByName(name));
}

// UserService.java
@Transactional(readOnly = true)
public List<UserResponse> searchByName(String name) {
    return userRepository
            .findByNameContainingIgnoreCaseAndActiveTrue(name)
            .stream().map(this::toResponse).toList();
}
```

---

## Capítulo 9 — Validação

### Solução 9.1 — @ValidPassword

**ValidPassword.java** e **PasswordValidator.java** — já incluídos no projeto principal.

Pontos importantes:
- `isValid()` retorna `true` para null (deixa `@NotBlank` tratar este caso)
- A mensagem customizada via `context.buildConstraintViolationWithTemplate()` indica qual critério falhou
- A anotação usa `@Target(ElementType.FIELD)` — só pode ser aplicada em campos

### Solução 9.2 — DTO com campos opcionais

```java
// UpdateUserRequest com validação opcional
public class UpdateUserRequest {

    @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
    private String name;   // sem @NotBlank — pode ser null (campo não enviado)

    @Email(message = "Email inválido")
    @Size(max = 150)
    private String email;  // sem @NotBlank — pode ser null

    // No Service, verifique null antes de atualizar:
    // if (request.getName() != null) user.setName(request.getName());
    // if (request.getEmail() != null) { /* verificar unicidade e atualizar */ }
}
```

---

## Capítulo 10 — ExceptionHandler

### Solução 10.1 — Exceções personalizadas

**UserNotFoundException.java** e **EmailAlreadyExistsException.java** — já incluídos.

Diferença fundamental:
```java
// Antes (pouco expressivo, difícil de distinguir no handler):
throw new RuntimeException("Usuário não encontrado: " + id);

// Depois (expressivo, handler preciso):
throw new UserNotFoundException(id);
// O GlobalExceptionHandler captura exatamente este tipo → HTTP 404
```

### Solução 10.2 — Handler para ConstraintViolationException

```java
// No GlobalExceptionHandler.java — adicione:
@ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
public ResponseEntity<ErrorResponse> handleDataIntegrity(
        DataIntegrityViolationException ex,
        HttpServletRequest request) {

    String message = "Violação de integridade dos dados";
    // Tenta extrair qual constraint foi violada
    if (ex.getMessage() != null && ex.getMessage().contains("email")) {
        message = "Email já cadastrado no sistema";
    }

    ErrorResponse error = new ErrorResponse(
            HttpStatus.CONFLICT.value(), "Conflict",
            message, request.getRequestURI());

    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
}
```

---

## Capítulo 11 — Swagger

### Solução 11.1 — @Schema nos DTOs

```java
// UserCreateRequest.java — com @Schema
@Schema(description = "Dados para criação de usuário")
public class UserCreateRequest {

    @Schema(description = "Nome completo", example = "João da Silva")
    @NotBlank
    private String name;

    @Schema(description = "Email único", example = "joao@email.com")
    @NotBlank @Email
    private String email;

    @Schema(description = "Senha: 8+ chars, maiúscula, minúscula, número",
            example = "MinhaSenh@123")
    @NotBlank @ValidPassword
    private String password;
}
```

---

## Capítulo 12 — Testes

### Solução 12.1 — @WebMvcTest

**UserControllerTest.java** — já incluído no projeto principal com todos os cenários.

Pontos-chave:
- `@WebMvcTest` + `@Import(GlobalExceptionHandler.class)` para testar o tratamento de erros
- `@MockBean UserService` — mock do serviço no contexto Spring
- `jsonPath("$.password").doesNotExist()` — teste fundamental de segurança
- `verify(userService, never()).create(any())` — confirma que o Service não foi chamado quando validação falha

### Solução 12.2 — JaCoCo para cobertura

Adicione ao `pom.xml` dentro de `<build><plugins>`:

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.12</version>
    <executions>
        <execution>
            <goals><goal>prepare-agent</goal></goals>
        </execution>
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals><goal>report</goal></goals>
        </execution>
        <execution>
            <id>check</id>
            <goals><goal>check</goal></goals>
            <configuration>
                <rules>
                    <rule>
                        <limits>
                            <limit>
                                <counter>LINE</counter>
                                <value>COVEREDRATIO</value>
                                <minimum>0.80</minimum>
                            </limit>
                        </limits>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

Execute: `./mvnw test` → relatório em `target/site/jacoco/index.html`
