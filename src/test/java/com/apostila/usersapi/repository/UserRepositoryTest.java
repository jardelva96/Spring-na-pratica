package com.apostila.usersapi.repository;

import com.apostila.usersapi.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * TESTE DE SLICE DO REPOSITORY — @DataJpaTest
 * ─────────────────────────────────────────────────────────────────────────────
 * @DataJpaTest:
 *   Slice test focado na camada de persistência.
 *   Sobe apenas:
 *     ✅ Spring Data JPA (repositórios)
 *     ✅ Banco de dados (H2 em memória por padrão)
 *     ✅ Flyway (executa as migrations)
 *     ✅ @Entity classes
 *     ❌ Controllers, Services — não são necessários aqui
 *
 *   Cada teste roda em uma transação que é revertida ao final (rollback).
 *   Isso garante isolamento entre os testes — um não afeta o outro.
 *
 * Por que testar o Repository?
 *   - Verificar que os Query Methods geram SQL correto
 *   - Confirmar que as constraints do banco funcionam (UNIQUE, NOT NULL...)
 *   - Testar @Query (JPQL e native) complexas
 *   - Garantir que o mapeamento JPA está correto
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("UserRepository")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    // Usuário salvo antes de cada teste (via @BeforeEach)
    private User savedUser;

    /**
     * @BeforeEach: executado antes de CADA método @Test.
     * Garante que cada teste começa com um estado limpo e previsível.
     */
    @BeforeEach
    void setup() {
        // Cria e salva um usuário base para os testes de busca
        User user = new User();
        user.setName("Ana Lima");
        user.setEmail("ana@email.com");
        user.setPassword("$2a$10$hashedpassword");
        user.setActive(true);
        user.setRole("USER");
        savedUser = userRepository.save(user);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TESTES DE SAVE
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("save()")
    class SaveTests {

        @Test
        @DisplayName("deve gerar ID automaticamente ao salvar")
        void shouldGenerateIdOnSave() {
            assertThat(savedUser.getId()).isNotNull();
            assertThat(savedUser.getId()).isGreaterThan(0);
        }

        @Test
        @DisplayName("deve preencher createdAt via @PrePersist")
        void shouldFillCreatedAt() {
            assertThat(savedUser.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("deve lançar exceção ao salvar email duplicado")
        void shouldThrowWhenEmailDuplicated() {
            User duplicate = new User();
            duplicate.setName("Outro Nome");
            duplicate.setEmail("ana@email.com"); // mesmo email
            duplicate.setPassword("$2a$10$outro");
            duplicate.setActive(true);

            // A constraint UNIQUE do banco vai rejeitar
            assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
                    .isInstanceOf(Exception.class);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TESTES DE BUSCA
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findByEmail()")
    class FindByEmailTests {

        @Test
        @DisplayName("deve encontrar usuário pelo email")
        void shouldFindByEmail() {
            Optional<User> result = userRepository.findByEmail("ana@email.com");

            assertThat(result).isPresent();
            assertThat(result.get().getName()).isEqualTo("Ana Lima");
        }

        @Test
        @DisplayName("deve retornar Optional vazio para email inexistente")
        void shouldReturnEmptyForUnknownEmail() {
            Optional<User> result = userRepository.findByEmail("naoexiste@email.com");

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("existsByEmail()")
    class ExistsByEmailTests {

        @Test
        @DisplayName("deve retornar true para email existente")
        void shouldReturnTrueForExistingEmail() {
            assertThat(userRepository.existsByEmail("ana@email.com")).isTrue();
        }

        @Test
        @DisplayName("deve retornar false para email inexistente")
        void shouldReturnFalseForUnknownEmail() {
            assertThat(userRepository.existsByEmail("novo@email.com")).isFalse();
        }
    }

    @Nested
    @DisplayName("findByActiveTrueOrderByNameAsc()")
    class FindActiveTests {

        @Test
        @DisplayName("deve retornar apenas usuários ativos ordenados por nome")
        void shouldReturnOnlyActiveUsersSortedByName() {
            // Cria um usuário inativo
            User inactive = new User();
            inactive.setName("Zico Inativo");
            inactive.setEmail("zico@email.com");
            inactive.setPassword("$2a$10$hash");
            inactive.setActive(false);  // inativo
            userRepository.save(inactive);

            // Cria mais um ativo
            User active2 = new User();
            active2.setName("Bruno Ativo");
            active2.setEmail("bruno@email.com");
            active2.setPassword("$2a$10$hash");
            active2.setActive(true);
            userRepository.save(active2);

            List<User> result = userRepository.findByActiveTrueOrderByNameAsc();

            // Deve retornar apenas os 2 ativos (Ana e Bruno), nessa ordem
            assertThat(result).hasSize(2);
            assertThat(result.get(0).getName()).isEqualTo("Ana Lima");
            assertThat(result.get(1).getName()).isEqualTo("Bruno Ativo");
            // Zico não deve aparecer (está inativo)
            assertThat(result).noneMatch(u -> u.getName().equals("Zico Inativo"));
        }
    }

    @Nested
    @DisplayName("findByNameContainingIgnoreCaseAndActiveTrue()")
    class SearchByNameTests {

        @Test
        @DisplayName("deve encontrar por nome parcial case-insensitive")
        void shouldFindByPartialName() {
            List<User> result = userRepository
                    .findByNameContainingIgnoreCaseAndActiveTrue("ana");

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getEmail()).isEqualTo("ana@email.com");
        }

        @Test
        @DisplayName("deve encontrar por nome em maiúsculas")
        void shouldFindCaseInsensitive() {
            List<User> result = userRepository
                    .findByNameContainingIgnoreCaseAndActiveTrue("ANA");

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("deve retornar lista vazia quando não encontrar")
        void shouldReturnEmptyWhenNotFound() {
            List<User> result = userRepository
                    .findByNameContainingIgnoreCaseAndActiveTrue("xyzxyz");

            assertThat(result).isEmpty();
        }
    }
}
