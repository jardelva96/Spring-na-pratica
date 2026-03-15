# Guia de Resolução de Problemas

Referência rápida para os erros mais comuns ao trabalhar com este projeto.

---

## 🔴 Erros de Conexão com o Banco

### `Connection refused: localhost:5432`

**Causa:** O PostgreSQL não está rodando.

```bash
# Verificar se o container está rodando
docker ps

# Se não aparecer "users-db", subir o banco
docker compose up -d postgres

# Ver os logs do banco (útil para erros na inicialização)
docker compose logs postgres

# Forçar recriação do container
docker compose down && docker compose up -d postgres
```

---

### `password authentication failed for user "postgres"`

**Causa:** A senha no `application.properties` não bate com o `docker-compose.yml`.

**Solução:** Confirme que ambos usam `postgres` como senha, ou atualize para o mesmo valor.

---

### `Unable to acquire JDBC Connection` / HikariCP timeout

**Causa:** Pool de conexões esgotado — muitas conexões simultâneas abertas.

```properties
# application.properties — ajuste o pool
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.connection-timeout=60000
```

---

## 🔴 Erros do Flyway

### `FlywayValidateException: checksum mismatch`

**Causa:** Um arquivo de migration que já foi executado foi modificado.

```bash
# DESENVOLVIMENTO — reparar (aceitar a mudança)
# Adicione TEMPORARIAMENTE ao application-dev.properties:
# spring.flyway.repair-on-migrate=true
# Execute a app uma vez, depois REMOVA esta linha.

# Alternativa: resetar o banco completamente
docker compose down -v          # APAGA TODOS OS DADOS
docker compose up -d postgres   # recria do zero
# Na próxima execução o Flyway reaplica todas as migrations
```

⚠️ **NUNCA** use `repair-on-migrate=true` em produção. Crie sempre uma nova migration.

---

### `Found more than one migration with version X`

**Causa:** Dois arquivos de migration com o mesmo número de versão.

**Solução:** Renomeie um deles com uma versão diferente (ex: `V2.1__...`).

---

### `Detected resolved migration not applied to database`

**Causa:** Existe um arquivo de migration mais antigo que o último executado.
Acontece quando você faz `git checkout` de uma branch com menos migrations.

```bash
# Opção 1: Resetar o banco para recriar tudo do zero
docker compose down -v && docker compose up -d

# Opção 2: Ignorar migrations fora de ordem (apenas desenvolvimento)
# spring.flyway.out-of-order=true  ← adicione ao application-dev.properties
```

---

## 🔴 Erros de Compilação Java

### `Cannot find symbol` — import não resolvido

```bash
# Forçar re-download de dependências
./mvnw clean install -U

# No IntelliJ:
# Maven (painel lateral) → botão "Reload All Maven Projects" (ícone de refresh)
# OU: File → Invalidate Caches → Invalidate and Restart
```

---

### `BeanCreationException: Could not autowire`

**Causa:** Dependência não encontrada no contexto Spring. Verifique se a classe tem `@Service`, `@Repository` ou `@Component`.

---

### `No qualifying bean of type 'PasswordEncoder'`

**Causa:** `SecurityConfig.java` não está no classpath ou `@Bean passwordEncoder()` não existe.

**Solução:** Confirme que `SecurityConfig.java` existe em `config/` e tem `@Configuration`.

---

## 🔴 Erros HTTP em Runtime

### `403 Forbidden` em todos os endpoints

**Causa:** Spring Security está bloqueando tudo. O `SecurityConfig` não está configurado corretamente.

```java
// SecurityConfig.java — deve ter:
.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
```

---

### `415 Unsupported Media Type`

**Causa:** Faltou o header `Content-Type: application/json` na requisição.

```bash
# Correto:
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \   # ← obrigatório!
  -d '{"name":"João","email":"joao@email.com","password":"Senha@123"}'
```

---

### `400 Bad Request` com `HttpMessageNotReadableException`

**Causa:** JSON mal formatado no corpo da requisição (aspas simples, vírgula extra, etc.).

```bash
# JSON inválido (aspas simples):
{"name": 'João'}

# JSON válido (aspas duplas):
{"name": "João"}
```

---

## 🔴 Erros de JPA / Hibernate

### `LazyInitializationException: could not initialize proxy`

**Causa:** Tentou acessar uma coleção `LAZY` fora de uma transação ativa.

```java
// ❌ Errado — transação fechou antes de acessar a coleção
User user = userRepository.findById(id).get();
user.getAddresses().size(); // LazyInitializationException aqui

// ✅ Correto — acesse dentro de um método @Transactional
@Transactional
public void processUser(Long id) {
    User user = userRepository.findById(id).get();
    user.getAddresses().size(); // ok — transação ainda aberta
}
```

---

### `TransientPropertyValueException: object references an unsaved transient instance`

**Causa:** Você atribuiu uma entidade que ainda não foi salva no banco (sem ID).

```java
// ❌ Errado — category não foi salva
Category cat = new Category();
cat.setName("Tech");
user.setCategory(cat);
userRepository.save(user); // erro!

// ✅ Correto — salve a category primeiro
Category cat = categoryRepository.save(new Category("Tech"));
user.setCategory(cat);
userRepository.save(user); // ok
```

---

## 🟡 Avisos Comuns (não são erros, mas pedem atenção)

### `spring.jpa.open-in-view is enabled by default`

**O que é:** O Spring mantém a sessão JPA aberta durante toda a requisição HTTP.
Permite lazy loading fora de `@Transactional`, mas pode causar problemas de performance.

```properties
# Para desabilitar (recomendado em aplicações maiores):
spring.jpa.open-in-view=false
```

---

### `HikariPool: Connection is not available, request timed out`

**Causa em testes:** Muitas conexões abertas por testes não finalizados.

**Solução:** Use `@DataJpaTest` em vez de `@SpringBootTest` para testes de repositório.
O `@DataJpaTest` faz rollback automático após cada teste.

---

## 🛠️ Scripts de Diagnóstico

```bash
# Ver todos os containers rodando
docker ps

# Ver logs em tempo real (app e banco juntos)
docker compose logs -f

# Conectar ao banco via psql (dentro do container)
docker exec -it users-db psql -U postgres -d usersdb

# Dentro do psql:
\dt              # listar tabelas
\d users         # descrever tabela users
SELECT * FROM flyway_schema_history;  # histórico de migrations
SELECT id, email, active FROM users;  # verificar registros

# Ver variáveis de ambiente do container da app
docker exec users-api env | grep -E "DB_|SPRING_"

# Rodar apenas os testes (sem iniciar a aplicação)
./mvnw test

# Compilar sem rodar os testes
./mvnw compile

# Build completo (compilar + testar + gerar JAR)
./mvnw clean package
```
