# Guia Rápido por Capítulo

Referência de qual arquivo mexer em cada capítulo da apostila.

---

## Capítulo 5 — Docker + Banco

| Arquivo | Ação |
|---------|------|
| `docker-compose.yml` | Leia e entenda cada linha |
| `src/main/resources/application.properties` | Configure a conexão com o banco |

```bash
docker compose up -d postgres   # sobe o banco
docker compose logs postgres    # verifica logs
```

---

## Capítulo 6 — Flyway Migrations

| Arquivo | Ação |
|---------|------|
| `src/main/resources/db/migration/V1__create_users_table.sql` | Primeira migration |
| `src/main/resources/application.properties` | Configuração do Flyway |

```bash
./mvnw spring-boot:run   # Flyway executa automaticamente ao subir a app
```

---

## Capítulo 7 — Entidade JPA

| Arquivo | Ação |
|---------|------|
| `src/main/java/.../entity/User.java` | Crie a entidade com todas as anotações |

---

## Capítulo 8 — Repository, Service, Controller

| Arquivo | Ação |
|---------|------|
| `src/main/java/.../dto/UserCreateRequest.java` | Crie o DTO de entrada |
| `src/main/java/.../dto/UserResponse.java` | Crie o DTO de saída |
| `src/main/java/.../dto/UpdateUserRequest.java` | Crie o DTO de atualização |
| `src/main/java/.../repository/UserRepository.java` | Crie o repositório |
| `src/main/java/.../service/UserService.java` | Crie o service com a lógica |
| `src/main/java/.../controller/UserController.java` | Crie os endpoints |

---

## Capítulo 9 — Validação

| Arquivo | Ação |
|---------|------|
| `src/main/java/.../dto/UserCreateRequest.java` | Adicione as anotações de validação |
| `src/main/java/.../validation/ValidPassword.java` | Crie a anotação personalizada |
| `src/main/java/.../validation/PasswordValidator.java` | Implemente a lógica |
| `src/main/java/.../controller/UserController.java` | Adicione `@Valid` no endpoint POST |

---

## Capítulo 10 — ExceptionHandler

| Arquivo | Ação |
|---------|------|
| `src/main/java/.../dto/ErrorResponse.java` | Crie o DTO de erro |
| `src/main/java/.../exception/UserNotFoundException.java` | Crie a exceção |
| `src/main/java/.../exception/EmailAlreadyExistsException.java` | Crie a exceção |
| `src/main/java/.../exception/GlobalExceptionHandler.java` | Implemente os handlers |

---

## Capítulo 11 — Swagger

| Arquivo | Ação |
|---------|------|
| `pom.xml` | Adicione a dependência do springdoc |
| `src/main/java/.../config/OpenApiConfig.java` | Configure as informações da API |
| `src/main/java/.../controller/UserController.java` | Adicione `@Operation`, `@Tag` |
| `src/main/java/.../dto/*.java` | Adicione `@Schema` nos campos |

Acesse: http://localhost:8080/swagger-ui.html

---

## Capítulo 12 — Testes

| Arquivo | Ação |
|---------|------|
| `src/test/.../service/UserServiceTest.java` | Testes unitários do Service |
| `src/test/.../controller/UserControllerTest.java` | Testes de slice do Controller |
| `src/test/.../repository/UserRepositoryTest.java` | Testes de slice do Repository |
| `src/test/.../validation/PasswordValidatorTest.java` | Testes unitários da validação |

```bash
./mvnw test              # roda todos os testes
./mvnw test -pl . -Dtest=UserServiceTest   # roda apenas um teste
```

---

## Capítulo 15 — Segurança e Boas Práticas

| Arquivo | Ação |
|---------|------|
| `src/main/java/.../config/SecurityConfig.java` | Habilita BCrypt e configura Security |
| `src/main/java/.../service/UserService.java` | Usa `passwordEncoder.encode()` |
| `src/main/resources/application.properties` | Variáveis de ambiente com `${VAR:default}` |
| `src/main/resources/application-dev.properties` | Configurações apenas de dev |
| `src/main/resources/application-prod.properties` | Configurações apenas de prod |

---

## Capítulo 16 — Deploy com Docker

| Arquivo | Ação |
|---------|------|
| `Dockerfile` | Build multi-stage da imagem |
| `.dockerignore` | Arquivos excluídos do build |
| `docker-compose.yml` | Orquestra app + banco |

```bash
docker compose up --build -d    # build e sobe tudo
docker compose logs -f app      # acompanha logs da app
docker compose down             # para tudo
```
