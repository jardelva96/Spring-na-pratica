package com.apostila.usersapi.controller;

import com.apostila.usersapi.dto.UserCreateRequest;
import com.apostila.usersapi.dto.UserResponse;
import com.apostila.usersapi.exception.EmailAlreadyExistsException;
import com.apostila.usersapi.exception.GlobalExceptionHandler;
import com.apostila.usersapi.exception.UserNotFoundException;
import com.apostila.usersapi.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * TESTES DE SLICE DO CONTROLLER — @WebMvcTest
 * ─────────────────────────────────────────────────────────────────────────────
 * @WebMvcTest(UserController.class):
 *   "Slice test" — sobe apenas a camada web do Spring:
 *     ✅ UserController
 *     ✅ MockMvc (simula requisições HTTP)
 *     ✅ Jackson (serialização/desserialização JSON)
 *     ✅ Bean Validation
 *     ✅ GlobalExceptionHandler (importado manualmente)
 *     ❌ Service, Repository, banco de dados — usamos @MockBean
 *
 *   Muito mais rápido que @SpringBootTest!
 *   Ideal para testar: roteamento, validação, serialização, códigos HTTP.
 *
 * @Import(GlobalExceptionHandler.class):
 *   O @WebMvcTest não inclui @RestControllerAdvice automaticamente.
 *   Importamos manualmente para que os erros sejam tratados como em produção.
 *
 * @MockBean:
 *   Cria um mock do UserService e o registra no contexto Spring do teste.
 *   Diferente do @Mock do Mockito — este é um bean Spring (pode ser injetado).
 */
@WebMvcTest(UserController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("UserController")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;            // simula requisições HTTP sem servidor real

    @Autowired
    private ObjectMapper objectMapper;  // serializa objetos Java → JSON

    @MockBean
    private UserService userService;    // mock do Service

    // ─── HELPER ──────────────────────────────────────────────────────────────
    private UserResponse buildResponse(Long id, String name, String email) {
        return new UserResponse(id, name, email, null, "USER",
                LocalDateTime.now(), null, true);
    }

    private UserCreateRequest buildRequest(String name, String email, String pwd) {
        UserCreateRequest r = new UserCreateRequest();
        r.setName(name);
        r.setEmail(email);
        r.setPassword(pwd);
        return r;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  POST /api/users
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /api/users")
    class PostUsers {

        @Test
        @DisplayName("deve retornar 201 com dados do usuário criado")
        void shouldReturn201WhenValid() throws Exception {
            // GIVEN
            UserCreateRequest req = buildRequest("João Silva", "joao@email.com", "Senha@123");
            UserResponse resp = buildResponse(1L, "João Silva", "joao@email.com");

            when(userService.create(any())).thenReturn(resp);

            // WHEN & THEN
            mockMvc.perform(post("/api/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andDo(print())  // imprime a requisição/resposta no console (útil para debug)
                    .andExpect(status().isCreated())                   // HTTP 201
                    .andExpect(content().contentType("application/json"))
                    .andExpect(jsonPath("$.id").value(1L))
                    .andExpect(jsonPath("$.name").value("João Silva"))
                    .andExpect(jsonPath("$.email").value("joao@email.com"))
                    // FUNDAMENTAL: verifica que a senha NÃO aparece na resposta
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("deve retornar 400 quando email é inválido")
        void shouldReturn400WhenEmailInvalid() throws Exception {
            // GIVEN — email sem @
            UserCreateRequest req = buildRequest("João", "email-invalido", "Senha@123");

            // WHEN & THEN — Bean Validation intercepta antes do Service
            mockMvc.perform(post("/api/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())   // HTTP 400
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.fieldErrors").isArray());

            // Service nunca deve ser chamado quando validação falha
            verify(userService, never()).create(any());
        }

        @Test
        @DisplayName("deve retornar 400 quando nome é muito curto")
        void shouldReturn400WhenNameTooShort() throws Exception {
            UserCreateRequest req = buildRequest("A", "joao@email.com", "Senha@123");

            mockMvc.perform(post("/api/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0]")
                            .value("Nome deve ter entre 2 e 100 caracteres"));
        }

        @Test
        @DisplayName("deve retornar 400 quando body está vazio")
        void shouldReturn400WhenBodyIsEmpty() throws Exception {
            mockMvc.perform(post("/api/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))  // JSON vazio — todos os campos nulos
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("deve retornar 409 quando email já existe")
        void shouldReturn409WhenEmailExists() throws Exception {
            UserCreateRequest req = buildRequest("João", "existente@email.com", "Senha@123");

            when(userService.create(any()))
                    .thenThrow(new EmailAlreadyExistsException("existente@email.com"));

            mockMvc.perform(post("/api/users")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isConflict())     // HTTP 409
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message").value("Email já cadastrado: existente@email.com"));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  GET /api/users
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/users")
    class GetUsers {

        @Test
        @DisplayName("deve retornar 200 com lista de usuários")
        void shouldReturn200WithList() throws Exception {
            List<UserResponse> users = List.of(
                    buildResponse(1L, "Ana", "ana@email.com"),
                    buildResponse(2L, "Bruno", "bruno@email.com")
            );

            when(userService.findAll()).thenReturn(users);

            mockMvc.perform(get("/api/users"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].name").value("Ana"))
                    .andExpect(jsonPath("$[1].name").value("Bruno"));
        }

        @Test
        @DisplayName("deve retornar 200 com lista vazia quando não há usuários")
        void shouldReturn200WithEmptyList() throws Exception {
            when(userService.findAll()).thenReturn(List.of());

            mockMvc.perform(get("/api/users"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  GET /api/users/{id}
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/users/{id}")
    class GetUserById {

        @Test
        @DisplayName("deve retornar 200 quando usuário existe")
        void shouldReturn200WhenFound() throws Exception {
            when(userService.findById(1L))
                    .thenReturn(buildResponse(1L, "Ana", "ana@email.com"));

            mockMvc.perform(get("/api/users/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1));
        }

        @Test
        @DisplayName("deve retornar 404 quando usuário não existe")
        void shouldReturn404WhenNotFound() throws Exception {
            when(userService.findById(999L))
                    .thenThrow(new UserNotFoundException(999L));

            mockMvc.perform(get("/api/users/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("deve retornar 400 quando ID não é número")
        void shouldReturn400WhenIdIsNotNumber() throws Exception {
            mockMvc.perform(get("/api/users/abc"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  DELETE /api/users/{id}
    // ══════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("DELETE /api/users/{id}")
    class DeleteUser {

        @Test
        @DisplayName("deve retornar 204 quando usuário desativado com sucesso")
        void shouldReturn204WhenDeactivated() throws Exception {
            doNothing().when(userService).deactivate(1L);

            mockMvc.perform(delete("/api/users/1"))
                    .andExpect(status().isNoContent());   // HTTP 204 — sem body
        }

        @Test
        @DisplayName("deve retornar 404 quando usuário não existe")
        void shouldReturn404WhenNotFound() throws Exception {
            doThrow(new UserNotFoundException(99L))
                    .when(userService).deactivate(99L);

            mockMvc.perform(delete("/api/users/99"))
                    .andExpect(status().isNotFound());
        }
    }
}
