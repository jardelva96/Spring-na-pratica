package com.apostila.usersapi.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// ═══════════════════════════════════════════════════════════════════════════════
//  COMO FUNCIONA UMA VALIDAÇÃO PERSONALIZADA? (passo a passo)
// ───────────────────────────────────────────────────────────────────────────────
//  1. Você declara: @ValidPassword private String password; em um DTO
//
//  2. O Controller recebe a requisição com @Valid @RequestBody UserCreateRequest request
//
//  3. O Spring chama o Bean Validation (Hibernate Validator)
//
//  4. O Bean Validation encontra @ValidPassword no campo "password"
//
//  5. Lê @Constraint(validatedBy = PasswordValidator.class) de @ValidPassword
//
//  6. Cria uma instância de PasswordValidator e chama isValid(valorDoCampo, context)
//
//  7a. isValid() retorna true  → validação passou, continua
//  7b. isValid() retorna false → validação falhou:
//       - A mensagem de erro é adicionada ao BindingResult
//       - O Spring lança MethodArgumentNotValidException
//       - O GlobalExceptionHandler captura → HTTP 400
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * IMPLEMENTAÇÃO DA LÓGICA DE VALIDAÇÃO DA SENHA
 * ─────────────────────────────────────────────────────────────────────────────
 * ConstraintValidator<A, T>:
 *   A = anotação que esta classe implementa (@ValidPassword)
 *   T = tipo do campo sendo validado (String)
 *
 * Por que separar a anotação (ValidPassword.java) da lógica (este arquivo)?
 *   - Separa "o que é validado" (anotação) de "como é validado" (implementação)
 *   - A anotação pode ter múltiplas implementações para tipos diferentes
 *     (ex: PasswordValidator para String, outra para char[])
 *   - Torna a lógica de validação testável de forma isolada
 *
 * TESTANDO ESTA CLASSE:
 *   Ver: src/test/java/.../validation/PasswordValidatorTest.java
 *   Teste cada critério individualmente — é mais fácil de debugar!
 */
public class PasswordValidator
        implements ConstraintValidator<ValidPassword, String> {

    /**
     * Chamado UMA VEZ quando a aplicação inicializa.
     * Usamos para ler atributos da anotação se houver.
     *
     * EXEMPLO de como seria com atributos configuráveis:
     *   @ValidPassword(minLength = 10, requireSpecialChar = true)
     *
     *   @Override
     *   public void initialize(ValidPassword constraintAnnotation) {
     *       this.minLength = constraintAnnotation.minLength();
     *       this.requireSpecialChar = constraintAnnotation.requireSpecialChar();
     *   }
     *
     * Como @ValidPassword não tem atributos personalizados, deixamos vazio.
     */
    @Override
    public void initialize(ValidPassword constraintAnnotation) {
        // Sem inicialização necessária — os critérios são fixos nesta versão.
        // Para tornar os critérios configuráveis (ex: @ValidPassword(minLength=12)),
        // leia os valores da anotação aqui e use-os no isValid() abaixo.
    }

    /**
     * LÓGICA PRINCIPAL DE VALIDAÇÃO
     * ─────────────────────────────────────────────────────────────────────────
     * @param password o valor do campo anotado com @ValidPassword
     * @param context  permite personalizar a mensagem de erro
     * @return true → válido (processamento continua)
     *         false → inválido (Bean Validation registra o erro)
     *
     * CRITÉRIOS VERIFICADOS:
     * ┌─────────────────────────────────────────────────────────────────────┐
     * │  hasMinLength → pelo menos 8 caracteres                            │
     * │  hasUpperCase → pelo menos 1 letra MAIÚSCULA (A-Z)                 │
     * │  hasLowerCase → pelo menos 1 letra minúscula (a-z)                 │
     * │  hasDigit     → pelo menos 1 dígito (0-9)                          │
     * └─────────────────────────────────────────────────────────────────────┘
     *
     * SENHAS VÁLIDAS:
     *   "Abcdef1g"      → tem 8 chars, 1 maiúscula, 1 minúscula, 1 número ✅
     *   "MinhaSenh@123" → tem tudo ✅
     *
     * SENHAS INVÁLIDAS:
     *   "abc1"     → muito curta, sem maiúscula
     *   "abcdefgh" → sem maiúscula, sem número
     *   "ABCDEFG1" → sem minúscula
     *   "Abcdefgh" → sem número
     */
    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {

        // Caso especial: null ou vazio
        // Se a senha for null/vazia, o @NotBlank (no DTO) já vai reclamar.
        // Aqui retornamos true para evitar:
        //   1. NullPointerException ao chamar password.chars()
        //   2. Mensagem de erro duplicada (tanto de @NotBlank quanto de @ValidPassword)
        if (password == null || password.isBlank()) {
            return true; // deixa o @NotBlank cuidar deste caso
        }

        // ── VERIFICAÇÃO DE CADA CRITÉRIO ──────────────────────────────────────
        //
        // password.length() → número de caracteres
        boolean hasMinLength = password.length() >= 8;

        // password.chars() → retorna IntStream com o código ASCII/Unicode de cada char
        // anyMatch(predicate) → true se PELO MENOS UM caractere satisfaz o predicado
        //
        // Character.isUpperCase(c) → verifica se o caractere Unicode é maiúsculo
        //   'A' → true, 'a' → false, '1' → false, 'Á' → true (acentuado)
        boolean hasUpperCase = password.chars().anyMatch(Character::isUpperCase);

        // Character.isLowerCase(c) → verifica se é minúsculo
        //   'a' → true, 'A' → false, '1' → false
        boolean hasLowerCase = password.chars().anyMatch(Character::isLowerCase);

        // Character.isDigit(c) → verifica se é um dígito (0-9)
        //   '5' → true, 'a' → false, '½' → false (o símbolo não conta como dígito)
        boolean hasDigit     = password.chars().anyMatch(Character::isDigit);

        // A senha só é válida se TODOS os critérios forem verdadeiros
        boolean isValid = hasMinLength && hasUpperCase && hasLowerCase && hasDigit;

        // ── MENSAGEM DE ERRO PERSONALIZADA ────────────────────────────────────
        // Se inválido, construímos uma mensagem detalhada informando EXATAMENTE
        // o que falta. Assim o usuário sabe o que corrigir sem precisar adivinhar.
        //
        // Em vez de: "Senha inválida" (genérico)
        // Mostramos: "Senha inválida: mínimo 8 caracteres; falta letra maiúscula;"
        if (!isValid) {
            // Desabilita a mensagem genérica da anotação @ValidPassword
            // para usar nossa mensagem personalizada
            context.disableDefaultConstraintViolation();

            // StringBuilder é mais eficiente que concatenar strings com +
            // em um loop (cada + cria um novo objeto String em Java)
            StringBuilder msg = new StringBuilder("Senha inválida:");

            if (!hasMinLength) msg.append(" mínimo 8 caracteres;");
            if (!hasUpperCase) msg.append(" falta letra maiúscula;");
            if (!hasLowerCase) msg.append(" falta letra minúscula;");
            if (!hasDigit)     msg.append(" falta número;");

            // Adiciona a mensagem ao contexto de validação
            context.buildConstraintViolationWithTemplate(msg.toString().trim())
                   .addConstraintViolation();
            // .trim() remove espaços extras das bordas da string final
        }

        return isValid;

        // ── EXERCÍCIO PARA PRATICAR ───────────────────────────────────────────
        // Adicione um critério para exigir pelo menos 1 caractere especial:
        // (!@#$%^&*...)
        //
        // boolean hasSpecialChar = password.chars()
        //     .anyMatch(c -> "!@#$%^&*()-_=+[]{};:,.<>?".indexOf(c) >= 0);
        //
        // Lembre de adicionar à variável isValid e à mensagem de erro!
    }
}
