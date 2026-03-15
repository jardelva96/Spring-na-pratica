package com.apostila.usersapi.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * ANOTAÇÃO DE VALIDAÇÃO PERSONALIZADA — @ValidPassword
 * ─────────────────────────────────────────────────────────────────────────────
 * Como criar uma anotação de validação personalizada:
 *
 *   1. Crie a interface da anotação (este arquivo)
 *   2. Crie a classe que implementa a lógica (PasswordValidator.java)
 *   3. Conecte os dois com @Constraint(validatedBy = PasswordValidator.class)
 *   4. Use a anotação em qualquer DTO: @ValidPassword private String password;
 *
 * Vantagens sobre @Pattern com regex:
 *   - Mensagem de erro mais clara
 *   - Lógica centralizada e testável
 *   - Reutilizável em qualquer classe
 *   - Fácil de modificar (ex: adicionar requisito de caractere especial)
 */
@Documented
// @Documented → a anotação aparece no Javadoc das classes que a usam

@Constraint(validatedBy = PasswordValidator.class)
// @Constraint → informa ao Bean Validation qual classe implementa a lógica

@Target(ElementType.FIELD)
// @Target → onde a anotação pode ser usada (FIELD = em atributos de classe)
// Outras opções: METHOD, PARAMETER, TYPE (em classes), etc.

@Retention(RetentionPolicy.RUNTIME)
// @Retention → quando a anotação está disponível
// RUNTIME = disponível em tempo de execução (necessário para reflexão do Bean Validation)
// Sem isso, a JVM "esquece" a anotação ao compilar

public @interface ValidPassword {

    /**
     * Mensagem padrão exibida quando a validação falha.
     * Pode ser sobrescrita ao usar: @ValidPassword(message = "Minha mensagem")
     */
    String message() default
        "Senha deve ter no mínimo 8 caracteres, com letras maiúsculas, minúsculas e números";

    /**
     * groups() e payload() são obrigatórios pela especificação Bean Validation.
     * Geralmente não precisamos usá-los, mas devem estar presentes.
     * groups() → permite agrupar validações e ativá-las seletivamente
     * payload() → metadados extras que podem ser usados por ferramentas
     */
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
