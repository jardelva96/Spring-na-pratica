package com.apostila.usersapi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * TESTE DE INTEGRAÇÃO — CONTEXTO COMPLETO
 * ─────────────────────────────────────────────────────────────────────────────
 * @SpringBootTest:
 *   Sobe o contexto COMPLETO do Spring para o teste.
 *   Inclui: todos os beans, banco de dados, configurações, etc.
 *   É o teste mais realista — mas também o mais lento.
 *   Use para verificar que a aplicação sobe corretamente.
 *
 * @ActiveProfiles("test"):
 *   Ativa o perfil "test" que usa o application-test.properties.
 *   Neste perfil configuramos um banco em memória (H2) ou
 *   usamos Testcontainers para um PostgreSQL real.
 *
 * Este teste garante que:
 *   - Todas as dependências estão configuradas corretamente
 *   - As migrations do Flyway executam sem erro
 *   - Os beans são criados sem conflitos
 *   - A aplicação está "saudável" para receber requisições
 *
 * Se este teste falhar, algo fundamental está errado na configuração.
 */
@SpringBootTest
@ActiveProfiles("test")
class UsersApiApplicationTests {

    /**
     * contextLoads() — o teste mais simples e mais valioso.
     * Se o contexto Spring subir sem lançar exceção, o teste passa.
     * Sem nenhuma assertion explícita — a simples execução já é a verificação.
     */
    @Test
    void contextLoads() {
        // Não precisa de corpo — se chegar aqui sem exceção, está tudo certo.
        // O @SpringBootTest garante que o contexto subiu com sucesso.
    }
}
