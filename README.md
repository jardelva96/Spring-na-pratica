# Spring Boot na Pratica — Users API

> API REST de Cadastro de Usuarios com Java 21, Spring Boot 3, PostgreSQL e Docker.
> Projeto pratico da apostila **"Spring Boot na Pratica: Do Zero ao Deploy"**.

---

## O que voce vai precisar instalar

Voce **nao precisa instalar Java nem Maven** na sua maquina. O Docker cuida de tudo isso automaticamente.

| Ferramenta | Para que serve | Link para baixar |
|---|---|---|
| **Git** | Baixar o codigo do projeto | https://git-scm.com/downloads |
| **Docker Desktop** | Rodar o banco e a aplicacao | https://www.docker.com/products/docker-desktop |

> Isso mesmo — so Git e Docker Desktop. Mais nada.

---

## Passo a passo para subir o projeto

### 1. Clone o repositorio

Abra o terminal (PowerShell, CMD ou Git Bash) e rode:

```bash
git clone <url-do-repositorio>
cd spring-na-pratica
```

---

### 2. Abra o Docker Desktop

- Clique na lupa do Windows (barra de tarefas)
- Digite **Docker Desktop** e pressione Enter
- Aguarde o icone do Docker na bandeja do sistema (canto inferior direito) ficar **verde**

> **Nao pule esta etapa.** Sem o Docker Desktop aberto e funcionando, os proximos comandos nao vao funcionar.

Para confirmar que o Docker esta pronto, rode no terminal:

```bash
docker ps
```

Deve aparecer uma lista (vazia ou nao) **sem erros**. Se aparecer erro, o Docker ainda nao terminou de inicializar — aguarde mais um pouco.

---

### 3. Suba o projeto

Com o terminal dentro da pasta `spring-na-pratica`, rode:

```bash
docker compose up --build -d
```

**O que esse comando faz (em ordem):**
1. Baixa a imagem do Java 21 e do PostgreSQL 16 (so na primeira vez)
2. Compila o codigo Java dentro do Docker (sem precisar de Java instalado na sua maquina)
3. Sobe o container do banco de dados PostgreSQL
4. Aguarda o banco ficar pronto
5. Sobe o container da aplicacao Spring Boot
6. Tudo fica rodando em background (o `-d` significa "detached")

> A primeira execucao pode demorar **3 a 5 minutos** por causa do download das imagens. As proximas serao muito mais rapidas.

---

### 4. Acompanhe os logs ate a aplicacao inicializar

```bash
docker compose logs -f app
```

Aguarde aparecer esta linha no log:

```
Started UsersApiApplication in X.XXX seconds
```

Quando aparecer, a aplicacao esta pronta. Pressione `Ctrl+C` para parar de acompanhar os logs (a aplicacao continua rodando).

---

### 5. Verifique se tudo esta no ar

```bash
docker compose ps
```

Voce deve ver algo assim:

```
NAME        STATUS
users-api   Up 30 seconds
users-db    Up 35 seconds (healthy)
```

Os dois containers devem estar `Up`. O banco (`users-db`) deve mostrar `(healthy)`.

---

### 6. Acesse a aplicacao

| O que e | Endereco |
|---|---|
| **Swagger** — documentacao e testes visuais | http://localhost:8080/swagger-ui.html |
| **API base** | http://localhost:8080/api/users |

Abra o Swagger no navegador. Por ele voce consegue testar todos os endpoints sem precisar de Postman ou curl.

---

## Comandos do dia a dia

### Parar o projeto (sem apagar os dados do banco)
```bash
docker compose down
```

### Subir novamente apos parar
```bash
docker compose up -d
```
> Nao precisa de `--build` se o codigo nao mudou. O Docker usa a imagem ja construida.

### Subir apos alterar o codigo
```bash
docker compose up --build -d
```

### Ver os logs da aplicacao em tempo real
```bash
docker compose logs -f app
```

### Ver os logs do banco de dados
```bash
docker compose logs -f postgres
```

### Ver status dos containers
```bash
docker compose ps
```

### Parar e apagar tudo, incluindo os dados do banco
```bash
docker compose down -v
```
> Use isso quando quiser comecar do zero ou quando tiver problemas de configuracao.

---

## Testando a API

### Criar um usuario (via terminal)

```bash
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Joao Silva\",\"email\":\"joao@email.com\",\"password\":\"Joao@123\"}"
```

Resposta esperada (`201 Created`):

```json
{
  "id": 1,
  "name": "Joao Silva",
  "email": "joao@email.com",
  "active": true,
  "createdAt": "2026-03-15T16:38:00Z"
}
```

### Listar todos os usuarios

```bash
curl http://localhost:8080/api/users
```

### Buscar por ID

```bash
curl http://localhost:8080/api/users/1
```

### Buscar por nome

```bash
curl "http://localhost:8080/api/users/search?name=joao"
```

### Atualizar dados

```bash
curl -X PUT http://localhost:8080/api/users/1 \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"Joao Santos\",\"email\":\"joao.novo@email.com\"}"
```

### Desativar usuario

```bash
curl -X DELETE http://localhost:8080/api/users/1
```

### Reativar usuario

```bash
curl -X PATCH http://localhost:8080/api/users/1/reactivate
```

---

## Endpoints da API

| Metodo | Endpoint | Status | Descricao |
|---|---|---|---|
| `POST` | `/api/users` | 201 | Criar novo usuario |
| `GET` | `/api/users` | 200 | Listar todos os usuarios ativos |
| `GET` | `/api/users/{id}` | 200 / 404 | Buscar usuario por ID |
| `GET` | `/api/users/search?name=xxx` | 200 | Buscar por nome (parcial) |
| `PUT` | `/api/users/{id}` | 200 / 404 | Atualizar dados do usuario |
| `PATCH` | `/api/users/{id}/password` | 204 | Alterar senha |
| `DELETE` | `/api/users/{id}` | 204 / 404 | Desativar usuario (soft delete) |
| `PATCH` | `/api/users/{id}/reactivate` | 200 / 404 | Reativar usuario desativado |

### Regras de validacao ao criar usuario

- `name`: obrigatorio, entre 2 e 100 caracteres
- `email`: obrigatorio, formato valido, unico no sistema
- `password`: obrigatorio, minimo 8 caracteres, pelo menos 1 letra maiuscula, 1 minuscula e 1 numero

---

## Estrutura do projeto

```
spring-na-pratica/
├── src/
│   └── main/
│       ├── java/com/apostila/usersapi/
│       │   ├── UsersApiApplication.java     <- ponto de entrada da aplicacao (main)
│       │   ├── controller/                  <- recebe as requisicoes HTTP
│       │   │   └── UserController.java
│       │   ├── service/                     <- regras de negocio
│       │   │   └── UserService.java
│       │   ├── repository/                  <- comunicacao com o banco de dados
│       │   │   └── UserRepository.java
│       │   ├── entity/                      <- representa a tabela do banco
│       │   │   └── User.java
│       │   ├── dto/                         <- objetos de entrada e saida da API
│       │   │   ├── UserCreateRequest.java
│       │   │   ├── UserResponse.java
│       │   │   ├── UpdateUserRequest.java
│       │   │   └── ErrorResponse.java
│       │   ├── exception/                   <- erros customizados e tratamento global
│       │   │   ├── UserNotFoundException.java
│       │   │   ├── EmailAlreadyExistsException.java
│       │   │   └── GlobalExceptionHandler.java
│       │   ├── config/                      <- configuracoes gerais
│       │   │   ├── SecurityConfig.java      <- BCrypt e regras de seguranca
│       │   │   └── OpenApiConfig.java       <- configuracao do Swagger
│       │   └── validation/                  <- validacoes customizadas (@ValidPassword)
│       │       ├── ValidPassword.java
│       │       └── PasswordValidator.java
│       └── resources/
│           ├── application.properties       <- configuracoes base da aplicacao
│           └── db/migration/               <- scripts SQL controlados pelo Flyway
│               ├── V1__create_users_table.sql
│               ├── V2__add_phone_to_users.sql
│               ├── V3__add_role_to_users_safe.sql
│               ├── V4__add_updated_at_to_users.sql
│               ├── V5__create_addresses_table.sql
│               └── V6__create_categories_table.sql
├── Dockerfile           <- como construir a imagem Docker da aplicacao
├── docker-compose.yml   <- orquestra o banco PostgreSQL + a aplicacao
├── mvnw                 <- Maven Wrapper (Linux/Mac) - nao precisa instalar Maven
├── mvnw.cmd             <- Maven Wrapper (Windows)
└── pom.xml              <- dependencias e configuracoes do projeto
```

---

## Dados do banco de dados

O PostgreSQL sobe automaticamente com o Docker. Caso queira conectar com DBeaver, pgAdmin ou outra ferramenta:

| Campo | Valor |
|---|---|
| Host | `localhost` |
| Porta | `5432` |
| Banco | `usersdb` |
| Usuario | `postgres` |
| Senha | `postgres` |

---

## Problemas comuns e como resolver

### "Cannot connect to Docker" ou "docker: command not found"

O Docker Desktop nao esta aberto. Abra o Docker Desktop e aguarde o icone na bandeja do sistema ficar verde. Confirme com `docker ps`.

---

### Docker Desktop mostra "Virtualization support not detected" (Windows)

O Docker precisa de virtualizacao habilitada. Siga os passos:

**Passo 1 — Habilitar na BIOS:**
1. Reinicie o computador
2. Entre na BIOS (pressione F2, F10, Del ou Esc logo no inicio — depende do fabricante)
3. Procure por `Intel Virtualization Technology` (Intel) ou `AMD-V` / `SVM Mode` (AMD)
4. Mude para `Enabled` e salve (geralmente F10)

**Passo 2 — Habilitar no Windows (abra o PowerShell como Administrador):**

```powershell
dism.exe /online /enable-feature /featurename:Microsoft-Windows-Subsystem-Linux /all /norestart
dism.exe /online /enable-feature /featurename:VirtualMachinePlatform /all /norestart
wsl --set-default-version 2
```

Reinicie o computador. Apos reiniciar, abra o Docker Desktop normalmente.

---

### O container `users-api` fica reiniciando

O banco ainda nao terminou de inicializar. Aguarde e verifique:

```bash
docker compose logs postgres
# Procure por: "database system is ready to accept connections"

docker compose ps
# O banco deve mostrar "(healthy)" antes da app subir
```

Se continuar falhando, recrie tudo:

```bash
docker compose down -v
docker compose up --build -d
```

---

### Porta 8080 ja esta em uso

Algum programa esta usando a porta 8080. Descubra qual:

```bash
netstat -ano | findstr :8080
```

Encerre o processo pelo PID mostrado:

```bash
taskkill /PID <numero-do-pid> /F
```

Ou altere a porta no `docker-compose.yml`:

```yaml
ports:
  - "8081:8080"   # mude 8080 para qualquer porta livre
```

Depois acesse `http://localhost:8081`.

---

### Porta 5432 ja esta em uso

Voce provavelmente tem um PostgreSQL instalado localmente. Pare-o ou mude a porta:

```bash
netstat -ano | findstr :5432
```

No `docker-compose.yml`, mude a porta do postgres:

```yaml
ports:
  - "5433:5432"   # acesse pelo DBeaver na porta 5433
```

---

### Erro Flyway: "checksum mismatch"

Voce editou um arquivo de migration `.sql` que ja foi executado. **Nunca edite migrations existentes** — isso quebra o controle de versao do banco. Para resetar:

```bash
docker compose down -v
docker compose up --build -d
```

---

### Erro: "mvnw: Permission denied" (Linux/Mac)

```bash
chmod +x mvnw
```

---

## Tecnologias utilizadas

| Tecnologia | Versao | Funcao |
|---|---|---|
| Java | 21 LTS | Linguagem de programacao |
| Spring Boot | 3.3 | Framework principal |
| Spring Data JPA | 3.3 | ORM / comunicacao com banco |
| Spring Security | 3.3 | Hash de senha com BCrypt |
| Flyway | 10 | Versionamento do schema do banco |
| PostgreSQL | 16 | Banco de dados relacional |
| Docker | 24+ | Containerizacao |
| Maven Wrapper | 3.9 | Build sem instalar Maven localmente |
| JUnit 5 + Mockito | 5 | Testes automatizados |
| Swagger / OpenAPI | 2.6 | Documentacao interativa da API |

---

## Licenca

MIT — use, modifique e compartilhe a vontade.
