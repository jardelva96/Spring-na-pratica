package com.apostila.usersapi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// ═══════════════════════════════════════════════════════════════════════════════
//  O QUE É SPRING BOOT? (leitura obrigatória para iniciantes!)
// ───────────────────────────────────────────────────────────────────────────────
//  Imagine que você quer abrir uma lanchonete.
//  Você pode:
//    A) Construir o prédio do zero, instalar encanamento, elétrica, etc.
//    B) Alugar um espaço já pronto e só colocar seu cardápio.
//
//  Java puro seria a opção A — você configura tudo manualmente.
//  Spring Boot é a opção B — já vem com tudo pronto; você só escreve
//  a lógica do seu negócio.
//
//  COMO O SPRING BOOT FUNCIONA:
//    1. Detecta as dependências que você adicionou no pom.xml
//    2. Configura automaticamente tudo que você precisa
//       (banco, servidor web, serialização JSON, etc.)
//    3. Você só precisa sobrescrever o que for diferente do padrão
//
//  Esse conceito se chama "Convention over Configuration" — o framework
//  assume configurações inteligentes e você só configura o que é diferente.
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * PONTO DE ENTRADA DA APLICAÇÃO — A CLASSE PRINCIPAL
 * ─────────────────────────────────────────────────────────────────────────────
 * Todo programa Java começa com um método main(). Esta é a classe que contém
 * esse método. Ela é o "porteiro" que inicia tudo.
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │  @SpringBootApplication = três anotações em uma só:         │
 * │                                                             │
 * │  1. @SpringBootConfiguration                                │
 * │     → Esta classe pode definir configurações Spring         │
 * │                                                             │
 * │  2. @EnableAutoConfiguration                                │
 * │     → O "mágico" que detecta dependências e configura       │
 * │       automaticamente: banco, servidor, JSON...             │
 * │                                                             │
 * │  3. @ComponentScan                                          │
 * │     → Varre todas as subpastas em busca de classes com      │
 * │       @Service, @Repository, @Controller e as registra      │
 * └─────────────────────────────────────────────────────────────┘
 *
 * COMO RODAR ESTA APLICAÇÃO:
 *   Opção 1 — IDE:      clique no botão ▶ ao lado do método main()
 *   Opção 2 — Maven:    ./mvnw spring-boot:run
 *   Opção 3 — JAR:      java -jar target/users-api-0.0.1-SNAPSHOT.jar
 *   Opção 4 — Docker:   docker compose up --build
 *
 * APÓS INICIAR, ACESSE:
 *   API:        http://localhost:8080/api/users
 *   Swagger UI: http://localhost:8080/swagger-ui.html
 */
@SpringBootApplication
public class UsersApiApplication {

    // Logger para registrar mensagens de log no console/arquivo
    // SLF4J é a "interface" de log — Logback é a implementação usada pelo Spring Boot
    // NUNCA use System.out.println() em aplicações profissionais!
    private static final Logger log = LoggerFactory.getLogger(UsersApiApplication.class);

    public static void main(String[] args) {

        // SpringApplication.run() é o "liga o motor" da aplicação.
        // O que ele faz por baixo dos panos (resumido):
        //
        //  Passo 1: Cria o "container" de beans (ApplicationContext)
        //           → Um container é onde o Spring armazena e gerencia
        //             todos os objetos da sua aplicação (@Service, @Repository, etc.)
        //
        //  Passo 2: Varre o projeto e registra todos os beans
        //           → Encontra UserService, UserController, UserRepository...
        //             e os cria/conecta automaticamente
        //
        //  Passo 3: Executa o AutoConfiguration
        //           → Configura Hibernate, HikariCP, Jackson, Tomcat...
        //             baseado no que encontrou no classpath
        //
        //  Passo 4: Executa as Flyway Migrations
        //           → Verifica o banco e aplica os arquivos SQL pendentes
        //             (V1, V2, V3...) em ordem
        //
        //  Passo 5: Inicia o servidor web embutido (Tomcat na porta 8080)
        //           → "Embutido" = o servidor faz parte do JAR, não precisa
        //             instalar Tomcat separado como antigamente
        //
        //  Passo 6: Aplicação pronta! ✅
        //           → Log: "Started UsersApiApplication in X.XXX seconds"
        SpringApplication.run(UsersApiApplication.class, args);

        // ─── Sobre o args[] ───────────────────────────────────────────────────
        // args são os argumentos de linha de comando passados ao rodar:
        //   java -jar app.jar --server.port=9090 --spring.profiles.active=prod
        // O Spring processa esses argumentos e sobrescreve as propriedades.
        // Você raramente manipula args diretamente.

        log.info("╔═══════════════════════════════════════════╗");
        log.info("║   Users API iniciada com sucesso!         ║");
        log.info("║   Swagger: http://localhost:8080/swagger-ui.html  ║");
        log.info("║   API:     http://localhost:8080/api/users        ║");
        log.info("╚═══════════════════════════════════════════╝");
    }

    // ─── CONCEITO EXTRA: CommandLineRunner ────────────────────────────────────
    // Se você quiser executar código assim que a aplicação iniciar
    // (ex: inserir dados de teste, verificar configurações, etc.),
    // você pode criar um Bean do tipo CommandLineRunner.
    //
    // EXEMPLO (descomente para testar):
    //
    // @Bean
    // public CommandLineRunner init(UserRepository userRepository,
    //                               PasswordEncoder encoder) {
    //     return args -> {
    //         // Este código roda APÓS a aplicação inicializar completamente
    //         // Útil para: dados iniciais, health checks, etc.
    //         log.info("Aplicação iniciada. Total de usuários no banco: {}",
    //                 userRepository.count());
    //
    //         // CUIDADO: em produção, dados de seed devem ser feitos
    //         // via Flyway (migration de dados), não aqui!
    //         // Aqui é apenas para desenvolvimento/testes.
    //     };
    // }
    //
    // Você também precisaria adicionar o import:
    // import org.springframework.boot.CommandLineRunner;
    // import org.springframework.context.annotation.Bean;
}
