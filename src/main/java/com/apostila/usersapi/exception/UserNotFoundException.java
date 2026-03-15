package com.apostila.usersapi.exception;

// ═══════════════════════════════════════════════════════════════════════════════
//  POR QUE CRIAR EXCEÇÕES PERSONALIZADAS?
// ───────────────────────────────────────────────────────────────────────────────
//  Em Java, poderíamos lançar exceções genéricas em qualquer lugar:
//    throw new RuntimeException("Usuário não encontrado");
//
//  Mas isso tem problemas:
//    1. O GlobalExceptionHandler não sabe QUAL é o erro — só que é uma RuntimeException.
//       Ele retornaria HTTP 500 (erro de servidor) em vez de HTTP 404 (não encontrado).
//
//    2. Nos testes, verificar a mensagem exata é frágil:
//       "Usuário não encontrado" → um espaço diferente quebra o teste.
//
//    3. O código fica pouco expressivo:
//       catch (RuntimeException e) { ... } — o que é esse RuntimeException?
//       catch (UserNotFoundException e) { ... } — claro e explícito!
//
//  HIERARQUIA DE EXCEÇÕES EM JAVA:
//    Throwable
//    ├── Error (erros graves da JVM: OutOfMemoryError, StackOverflowError)
//    └── Exception
//        ├── IOException (verificadas — checked) → obrigatório try-catch
//        └── RuntimeException (não verificadas — unchecked) ← usamos aqui
//            ├── IllegalArgumentException
//            ├── NullPointerException
//            └── UserNotFoundException (nossa exceção personalizada)
//
//  Por que estender RuntimeException e não Exception?
//    RuntimeException (unchecked) → não exige try-catch em quem chama
//    Exception (checked) → obrigaria try-catch em todo lugar que chamar o Service
//    Para exceções de negócio, unchecked é preferido — menos verbosidade.
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * EXCEÇÃO: USUÁRIO NÃO ENCONTRADO (HTTP 404)
 * ─────────────────────────────────────────────────────────────────────────────
 * Lançada pelo UserService quando buscamos por ID e o usuário não existe.
 *
 * Quem captura: GlobalExceptionHandler.handleUserNotFound()
 * Resposta ao cliente: HTTP 404 Not Found com mensagem clara
 *
 * Exemplo de uso no Service:
 *   User user = userRepository.findById(id)
 *       .orElseThrow(() -> new UserNotFoundException(id));
 *       // ↑ lança UserNotFoundException se Optional estiver vazio
 *
 * Exemplo de uso em teste:
 *   assertThatThrownBy(() -> userService.findById(99L))
 *       .isInstanceOf(UserNotFoundException.class)
 *       .hasMessageContaining("99");
 */
public class UserNotFoundException extends RuntimeException {

    /**
     * Armazenamos o ID que causou o erro.
     *
     * Por que armazenar o ID além da mensagem?
     *   - O GlobalExceptionHandler pode logar o ID específico
     *   - Os testes podem verificar qual ID causou o erro (sem depender da string)
     *   - Permite formatar a mensagem de erro de forma consistente
     *
     * final = o ID nunca muda após a criação da exceção (imutabilidade)
     */
    private final Long userId;

    /**
     * Construtor com o ID do usuário não encontrado.
     *
     * super("mensagem") → passa a mensagem para RuntimeException → Exception → Throwable
     * A mensagem fica acessível via ex.getMessage() (útil no handler e em testes)
     *
     * Concatenamos o ID na mensagem para o cliente saber QUAL ID foi inválido.
     * Ex: "Usuário não encontrado com ID: 42"
     *
     * Em APIs internas (back-to-back), o cliente pode usar o ID para retry
     * ou para mostrar ao usuário final que o recurso não existe.
     */
    public UserNotFoundException(Long id) {
        super("Usuário não encontrado com ID: " + id);
        this.userId = id;
    }

    /**
     * Getter do ID — usado pelo GlobalExceptionHandler para logging.
     *
     * ex:
     *   @ExceptionHandler(UserNotFoundException.class)
     *   public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundException ex, ...) {
     *       log.info("User not found: id={}", ex.getUserId()); // ← usa este getter
     *   }
     */
    public Long getUserId() {
        return userId;
    }
}
