package com.apostila.usersapi.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TESTES UNITÁRIOS DO PasswordValidator
 * ─────────────────────────────────────────────────────────────────────────────
 * Testes diretos da lógica de validação — sem Spring, sem banco.
 * Apenas Java puro — os mais rápidos possíveis.
 *
 * @ParameterizedTest:
 *   Permite rodar o mesmo teste com múltiplos valores de entrada.
 *   @ValueSource define a lista de valores a testar.
 *   Muito mais limpo do que duplicar o método de teste para cada caso.
 *
 * @NullSource:
 *   Adiciona null como um dos valores a testar.
 *   Combinado com @ParameterizedTest para testar o comportamento com null.
 */
@DisplayName("PasswordValidator")
class PasswordValidatorTest {

    // Criamos o validator diretamente — sem Spring
    private final PasswordValidator validator = new PasswordValidator();

    // ── SENHAS VÁLIDAS ────────────────────────────────────────────────────────

    @ParameterizedTest(name = "senha válida: \"{0}\"")
    @ValueSource(strings = {
        "Senha@123",      // maiúscula + minúscula + número
        "MinhaSenh1",     // exatamente 10 chars
        "SENHA123abc",    // maiúsculas + minúsculas + números
        "Ab1cdefgh",      // mínimo: 9 chars com os 3 critérios
        "1234567A",       // começa com números, termina com maiúscula
        "aaaaA1aaa",      // critérios cumpridos minimamente
    })
    @DisplayName("deve retornar true para senhas válidas")
    void shouldReturnTrueForValidPasswords(String password) {
        assertThat(validator.isValid(password, null)).isTrue();
    }

    // ── SENHAS INVÁLIDAS ──────────────────────────────────────────────────────

    @ParameterizedTest(name = "senha inválida: \"{0}\"")
    @ValueSource(strings = {
        "curta1A",        // menos de 8 caracteres
        "semaiuscula1",   // sem letra maiúscula
        "SEMMAIUSCULA1",  // sem letra minúscula (tudo maiúsculo)
        "SemNumeros",     // sem número
        "        ",       // só espaços
        "",               // vazio
        "1234567890",     // só números — sem letras
    })
    @DisplayName("deve retornar true para null/blank (deixa @NotBlank tratar)")
    void shouldReturnFalseForInvalidPasswords(String password) {
        assertThat(validator.isValid(password, null)).isFalse();
    }

    @ParameterizedTest
    @NullSource
    @DisplayName("deve retornar true para null (deixa @NotBlank tratar)")
    void shouldReturnTrueForNull(String password) {
        // Null retorna true intencionalmente — @NotBlank cuida deste caso
        // Se retornasse false, teríamos duas mensagens de erro para null:
        //   "Senha é obrigatória" (@NotBlank) + mensagem do @ValidPassword
        assertThat(validator.isValid(password, null)).isTrue();
    }
}
