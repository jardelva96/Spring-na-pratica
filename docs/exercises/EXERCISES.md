# Exercícios — Capítulos 6 ao 12

> 💡 Tente resolver cada exercício antes de consultar as soluções em `solutions/`.
> O aprendizado real acontece quando você enfrenta o problema sozinho primeiro.

---

## Capítulo 6 — Flyway Migrations

### Exercício 6.1 — Tabela de categorias
Crie a migration `V6__create_categories_table.sql` com:
- `id` BIGSERIAL PRIMARY KEY
- `name` VARCHAR(80) NOT NULL UNIQUE
- `created_at` TIMESTAMP NOT NULL DEFAULT NOW()

**Critério de sucesso:** A aplicação sobe sem erro e a tabela `categories` existe no banco.

### Exercício 6.2 — Coluna NOT NULL em tabela populada
Crie `V7__add_active_to_categories.sql` que adiciona `active BOOLEAN NOT NULL` usando o padrão de 3 passos (sem quebrar dados existentes).

### Exercício 6.3 — Migration de seed
Crie `V8__seed_default_categories.sql` que insere 3 categorias padrão: 'Tecnologia', 'Negócios', 'Ciência'.

---

## Capítulo 7 — Entidade JPA

### Exercício 7.1 — Campo updatedAt
Adicione o campo `updatedAt` com `@PreUpdate` na entidade `User`. Não se esqueça de criar a migration correspondente!

### Exercício 7.2 — Entidade Category
Crie a entidade `Category.java` mapeando a tabela criada no exercício 6.1.

### Exercício 7.3 — Relacionamento User-Category
Adicione um campo `category` na entidade `User` com `@ManyToOne`. Crie a migration para adicionar a coluna `category_id` na tabela `users`.

---

## Capítulo 8 — Repository, Service, Controller

### Exercício 8.1 — PUT /api/users/{id}
Implemente o endpoint de atualização completo: DTO `UpdateUserRequest`, método `update()` no Service e endpoint no Controller. Inclua verificação de email duplicado de outro usuário.

### Exercício 8.2 — DELETE com soft delete
Implemente `DELETE /api/users/{id}` que muda `active` para `false`. Retorne HTTP 204.

### Exercício 8.3 — Query Method personalizado
Adicione no `UserRepository`:
- `findByNameContainingIgnoreCase(String name)` — busca por nome parcial
- Endpoint `GET /api/users/search?name=joao` no Controller que usa este método

---

## Capítulo 9 — Bean Validation

### Exercício 9.1 — @ValidPassword personalizado
Crie a anotação `@ValidPassword` com `PasswordValidator` que verifica: mínimo 8 chars, 1 maiúscula, 1 minúscula, 1 número. Use no `UserCreateRequest`.

### Exercício 9.2 — DTO de atualização com campos opcionais
Crie `UpdateUserRequest` onde todos os campos são opcionais (pode atualizar só o nome, só o email, ou ambos). Dica: use `@Valid` com grupos de validação ou verifique `null` no Service.

---

## Capítulo 10 — GlobalExceptionHandler

### Exercício 10.1 — Exceções personalizadas
Substitua as `RuntimeException` e `IllegalArgumentException` por `UserNotFoundException` e `EmailAlreadyExistsException`. Adicione handlers específicos no `GlobalExceptionHandler`.

### Exercício 10.2 — Handler para ConstraintViolationException
Adicione um handler para `ConstraintViolationException` (erro de constraint do banco que escapa do Bean Validation) retornando HTTP 409.

---

## Capítulo 11 — Swagger

### Exercício 11.1 — @Schema nos DTOs
Adicione `@Schema(description = "...", example = "...")` em todos os campos dos DTOs. Verifique o resultado no Swagger UI.

### Exercício 11.2 — Desabilitar Swagger em produção
Configure `springdoc.swagger-ui.enabled=false` no `application-prod.properties` e verifique que o Swagger não aparece com o perfil prod ativo.

---

## Capítulo 12 — Testes

### Exercício 12.1 — @WebMvcTest do Controller
Escreva testes para todos os endpoints do `UserController`:
- POST com dados válidos → 201
- POST com email inválido → 400
- POST com email duplicado → 409
- GET por ID existente → 200
- GET por ID inexistente → 404
- DELETE existente → 204

### Exercício 12.2 — Cobertura de 80%
Use o plugin JaCoCo para medir a cobertura. Meta: 80% de cobertura de linhas.

Adicione ao pom.xml:
```xml
<plugin>
  <groupId>org.jacoco</groupId>
  <artifactId>jacoco-maven-plugin</artifactId>
  <executions>
    <execution>
      <goals><goal>prepare-agent</goal></goals>
    </execution>
    <execution>
      <id>report</id>
      <phase>test</phase>
      <goals><goal>report</goal></goals>
    </execution>
  </executions>
</plugin>
```

Execute: `./mvnw test` e abra `target/site/jacoco/index.html`.
