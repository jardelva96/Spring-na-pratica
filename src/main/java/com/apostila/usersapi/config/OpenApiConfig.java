package com.apostila.usersapi.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * CONFIGURAÇÃO DO SWAGGER / OPENAPI
 * ─────────────────────────────────────────────────────────────────────────────
 * O Springdoc gera a documentação automaticamente a partir dos Controllers.
 * Esta classe adiciona metadados informativos sobre a API.
 *
 * Após iniciar a aplicação, acesse:
 *   Swagger UI:       http://localhost:8080/swagger-ui.html
 *   OpenAPI JSON:     http://localhost:8080/v3/api-docs
 *   OpenAPI YAML:     http://localhost:8080/v3/api-docs.yaml
 *
 * O JSON pode ser importado no Postman, Insomnia ou qualquer client OpenAPI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Users API")
                        .version("1.0.0")
                        .description("""
                                API REST de Cadastro de Usuários
                                
                                Construída com Java 21, Spring Boot 3, PostgreSQL e Flyway.
                                Projeto prático da apostila **Spring Boot na Prática**.
                                
                                ## Funcionalidades
                                - Criar, listar, buscar, atualizar e desativar usuários
                                - Validação de dados de entrada
                                - Tratamento centralizado de erros
                                - Hash seguro de senhas com BCrypt
                                
                                ## Repositório
                                [github.com/seu-usuario/spring-na-pratica](https://github.com/seu-usuario/spring-na-pratica)
                                """)
                        .contact(new Contact()
                                .name("Autor da Apostila")
                                .email("contato@exemplo.com")
                                .url("https://github.com/seu-usuario/spring-na-pratica")
                        )
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")
                        )
                )
                // Documenta os servidores disponíveis
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Servidor de desenvolvimento local"),
                        new Server()
                                .url("https://api.meusite.com")
                                .description("Servidor de produção (exemplo)")
                ));
    }
}
