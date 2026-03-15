package com.apostila.usersapi.service;

import com.apostila.usersapi.dto.UpdateUserRequest;
import com.apostila.usersapi.dto.UserCreateRequest;
import com.apostila.usersapi.dto.UserResponse;
import com.apostila.usersapi.entity.User;
import com.apostila.usersapi.exception.EmailAlreadyExistsException;
import com.apostila.usersapi.exception.UserNotFoundException;
import com.apostila.usersapi.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * TESTES UNITÁRIOS DO UserService
 * ─────────────────────────────────────────────────────────────────────────────
 * @ExtendWith(MockitoExtension.class):
 *   Integra o Mockito com o JUnit 5.
 *   Permite usar @Mock e @InjectMocks.
 *   Não sobe o contexto Spring — apenas Java puro + Mockito.
 *   Resultado: testes muito rápidos (milissegundos).
 *
 * ESTRUTURA GIVEN/WHEN/THEN (também chamado de AAA — Arrange/Act/Assert):
 *   GIVEN  → preparação do cenário (criação de dados, configuração de mocks)
 *   WHEN   → execução da ação que está sendo testada
 *   THEN   → verificação dos resultados esperados
 *
 * @Nested: agrupa testes relacionados em classes internas.
 *   Melhora a organização e a legibilidade dos relatórios de teste.
 *
 * @DisplayName: define um nome legível para o teste nos relatórios.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService")
class UserServiceTest {

    // @Mock cria um objeto falso (mock) que simula o comportamento do real
    // Sem @Mock, teríamos que conectar ao banco de dados para cada teste
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    // @InjectMocks cria uma instância real do UserService
    // e injeta os @Mocks acima como suas dependências
    @InjectMocks
    private UserService userService;

    // ─── DADOS REUTILIZÁVEIS ─────────────────────────────────────────────────

    private User buildUser(Long id, String name, String email) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setPassword("$2a$10$hashedpassword");
        user.setRole("USER");
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TESTES DE CRIAÇÃO
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("create()")
    class CreateTests {

        @Test
        @DisplayName("deve criar usuário com sucesso quando dados válidos")
        void shouldCreateUserSuccessfully() {
            // GIVEN — prepara o cenário
            UserCreateRequest request = new UserCreateRequest();
            request.setName("João Silva");
            request.setEmail("joao@email.com");
            request.setPassword("Senha@123");

            User savedUser = buildUser(1L, "João Silva", "joao@email.com");

            // Configura o comportamento dos mocks:
            // "quando existsByEmail for chamado com este email, retorne false"
            when(userRepository.existsByEmail("joao@email.com")).thenReturn(false);

            // "quando encode for chamado com qualquer String, retorne este hash"
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hashed");

            // "quando save for chamado com qualquer User, retorne savedUser"
            when(userRepository.save(any(User.class))).thenReturn(savedUser);

            // WHEN — executa o método sendo testado
            UserResponse response = userService.create(request);

            // THEN — verifica os resultados
            // AssertJ provê assertions fluentes e descritivas
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getName()).isEqualTo("João Silva");
            assertThat(response.getEmail()).isEqualTo("joao@email.com");

            // NUNCA deve ter senha na resposta!
            // Este teste garante que UserResponse não expõe a senha
            // (UserResponse não tem campo password, mas é bom documentar a intenção)

            // Verifica que os mocks foram chamados corretamente
            verify(userRepository).existsByEmail("joao@email.com");
            verify(passwordEncoder).encode("Senha@123");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("deve lançar EmailAlreadyExistsException quando email já existe")
        void shouldThrowWhenEmailAlreadyExists() {
            // GIVEN
            UserCreateRequest request = new UserCreateRequest();
            request.setName("Maria Souza");
            request.setEmail("existente@email.com");
            request.setPassword("Senha@123");

            // Simula que o email JÁ EXISTE no banco
            when(userRepository.existsByEmail("existente@email.com")).thenReturn(true);

            // WHEN & THEN — verifica que a exceção correta é lançada
            assertThatThrownBy(() -> userService.create(request))
                    .isInstanceOf(EmailAlreadyExistsException.class)
                    .hasMessageContaining("existente@email.com");

            // Verifica que o save NUNCA foi chamado (email duplicado = não deve salvar)
            verify(userRepository, never()).save(any());
            verify(passwordEncoder, never()).encode(anyString());
        }

        @Test
        @DisplayName("deve normalizar email para minúsculas")
        void shouldNormalizeEmailToLowercase() {
            // GIVEN
            UserCreateRequest request = new UserCreateRequest();
            request.setName("Carlos");
            request.setEmail("CARLOS@EMAIL.COM");  // email em maiúsculas
            request.setPassword("Senha@123");

            User savedUser = buildUser(1L, "Carlos", "carlos@email.com");

            when(userRepository.existsByEmail("carlos@email.com")).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hashed");
            when(userRepository.save(any(User.class))).thenReturn(savedUser);

            // WHEN
            userService.create(request);

            // THEN — verifica que o email foi normalizado antes de verificar unicidade
            verify(userRepository).existsByEmail("carlos@email.com");
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TESTES DE BUSCA
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findById()")
    class FindByIdTests {

        @Test
        @DisplayName("deve retornar usuário quando ID existe")
        void shouldReturnUserWhenFound() {
            // GIVEN
            User user = buildUser(42L, "Ana Lima", "ana@email.com");
            when(userRepository.findById(42L)).thenReturn(Optional.of(user));

            // WHEN
            UserResponse response = userService.findById(42L);

            // THEN
            assertThat(response.getId()).isEqualTo(42L);
            assertThat(response.getName()).isEqualTo("Ana Lima");
            assertThat(response.getEmail()).isEqualTo("ana@email.com");
            assertThat(response.getActive()).isTrue();
        }

        @Test
        @DisplayName("deve lançar UserNotFoundException quando ID não existe")
        void shouldThrowWhenUserNotFound() {
            // GIVEN
            when(userRepository.findById(999L)).thenReturn(Optional.empty());

            // WHEN & THEN
            assertThatThrownBy(() -> userService.findById(999L))
                    .isInstanceOf(UserNotFoundException.class)
                    .hasMessageContaining("999");
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TESTES DE ATUALIZAÇÃO
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("update()")
    class UpdateTests {

        @Test
        @DisplayName("deve atualizar usuário mantendo o mesmo email")
        void shouldUpdateUserKeepingSameEmail() {
            // GIVEN
            User existing = buildUser(1L, "João", "joao@email.com");

            UpdateUserRequest request = new UpdateUserRequest();
            request.setName("João Silva Atualizado");
            request.setEmail("joao@email.com");  // mesmo email

            when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
            // existsByEmail retorna true (o próprio email do usuário existe)
            when(userRepository.existsByEmail("joao@email.com")).thenReturn(true);
            when(userRepository.save(any(User.class))).thenReturn(existing);

            // WHEN — não deve lançar exceção mesmo com existsByEmail = true
            // porque é o próprio email do usuário
            assertThatCode(() -> userService.update(1L, request))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("deve lançar exceção quando novo email pertence a outro usuário")
        void shouldThrowWhenNewEmailBelongsToOther() {
            // GIVEN
            User existing = buildUser(1L, "João", "joao@email.com");

            UpdateUserRequest request = new UpdateUserRequest();
            request.setName("João");
            request.setEmail("outro@email.com");  // email diferente — de outro usuário

            when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(userRepository.existsByEmail("outro@email.com")).thenReturn(true);

            // WHEN & THEN
            assertThatThrownBy(() -> userService.update(1L, request))
                    .isInstanceOf(EmailAlreadyExistsException.class);
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  TESTES DE DESATIVAÇÃO
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("deactivate()")
    class DeactivateTests {

        @Test
        @DisplayName("deve desativar usuário ativo")
        void shouldDeactivateActiveUser() {
            // GIVEN
            User user = buildUser(1L, "Pedro", "pedro@email.com");
            user.setActive(true);

            when(userRepository.findById(1L)).thenReturn(Optional.of(user));
            when(userRepository.save(any(User.class))).thenReturn(user);

            // WHEN
            userService.deactivate(1L);

            // THEN — verifica que setActive(false) foi chamado no user
            // Usamos ArgumentCaptor para capturar o objeto salvo
            verify(userRepository).save(argThat(u -> Boolean.FALSE.equals(u.getActive())));
        }

        @Test
        @DisplayName("deve ser idempotente: desativar usuário já inativo não lança erro")
        void shouldBeIdempotentForInactiveUser() {
            // GIVEN
            User user = buildUser(1L, "Pedro", "pedro@email.com");
            user.setActive(false);  // já está inativo

            when(userRepository.findById(1L)).thenReturn(Optional.of(user));

            // WHEN & THEN — não deve lançar exceção
            assertThatCode(() -> userService.deactivate(1L))
                    .doesNotThrowAnyException();

            // E não deve chamar save (usuário já estava inativo)
            verify(userRepository, never()).save(any());
        }
    }
}
