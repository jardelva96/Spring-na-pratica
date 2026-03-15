package com.apostila.usersapi.exception;

import com.apostila.usersapi.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

// ═══════════════════════════════════════════════════════════════════════════════
//  O PROBLEMA SEM TRATAMENTO CENTRALIZADO
// ───────────────────────────────────────────────────────────────────────────────
//  Sem @RestControllerAdvice, como seria o tratamento de erros?
//
//  ❌ Opção A — try/catch em cada Controller (ruim!):
//    @GetMapping("/{id}")
//    public ResponseEntity<?> findById(@PathVariable Long id) {
//        try {
//            return ResponseEntity.ok(userService.findById(id));
//        } catch (UserNotFoundException e) {
//            return ResponseEntity.notFound().build();
//        } catch (Exception e) {
//            return ResponseEntity.internalServerError().build();
//        }
//    }
//    → Código repetido em CADA endpoint. Se você tem 10 endpoints e 5 exceções,
//      são 50 blocos catch. Impossível de manter!
//
//  ❌ Opção B — sem tratamento (ainda pior!):
//    O Spring retorna um HTML padrão de erro (Whitelabel Error Page).
//    Clientes JSON (apps, Postman) não conseguem parsear HTML.
//    A resposta seria confusa e inconsistente.
//
//  ✅ Solução — @RestControllerAdvice (este arquivo):
//    Define os handlers UMA VEZ.
//    Se aplica a TODOS os Controllers automaticamente.
//    Respostas de erro sempre no mesmo formato JSON (ErrorResponse).
//
//  FLUXO DE UMA EXCEÇÃO:
//
//  Cliente → Controller → Service → [lança UserNotFoundException]
//                                           ↓
//                             GlobalExceptionHandler.handleUserNotFound()
//                                           ↓
//                             ResponseEntity<ErrorResponse> com HTTP 404
//                                           ↓
//                             Cliente recebe JSON de erro formatado
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * HANDLER GLOBAL DE EXCEÇÕES — tratamento centralizado de erros
 * ─────────────────────────────────────────────────────────────────────────────
 * @RestControllerAdvice = @ControllerAdvice + @ResponseBody
 *
 * @ControllerAdvice:
 *   Intercepta exceções lançadas em QUALQUER Controller da aplicação.
 *   É um componente Spring (@Component especializado) — detectado pelo @ComponentScan.
 *
 * @ResponseBody:
 *   Serializa automaticamente o objeto retornado pelos métodos em JSON.
 *   (Igual ao que @RestController faz para Controllers normais.)
 *
 * PRIORIDADE DOS HANDLERS:
 *   O Spring escolhe o handler mais ESPECÍFICO primeiro.
 *   UserNotFoundException > RuntimeException > Exception
 *   Isso garante que cada tipo de erro receba o tratamento correto.
 *
 * HttpServletRequest request:
 *   Parâmetro opcional nos handlers — o Spring injeta automaticamente.
 *   Usado para obter: método HTTP, URI da requisição.
 *   Incluímos no ErrorResponse para facilitar o debug do cliente.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Logger para registrar eventos de erro
    // Use o NOME COMPLETO da classe para identificar a origem no log
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ═══════════════════════════════════════════════════════════════════════════
    //  HANDLER 1: Erros de Validação (Bean Validation)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Captura erros do @Valid no Controller.
     *
     * Quando o @Valid falha, o Spring lança MethodArgumentNotValidException
     * ANTES de chamar o método do Controller.
     * Essa exceção contém TODOS os campos que falharam (não apenas o primeiro).
     *
     * Por que retornar TODOS os erros de uma vez?
     *   UX: o usuário prefere ver "nome inválido, email inválido" de uma vez
     *   do que corrigir um por vez e descobrir o próximo só depois de reenviar.
     *
     * Exemplo de resposta:
     * HTTP 400
     * {
     *   "timestamp": "2025-03-14T10:30:00",
     *   "status": 400,
     *   "error": "Validation Error",
     *   "message": "Um ou mais campos são inválidos",
     *   "path": "/api/users",
     *   "fieldErrors": [
     *     "Email deve ter formato válido",
     *     "Nome é obrigatório",
     *     "Senha inválida: mínimo 8 caracteres"
     *   ]
     * }
     *
     * @ExceptionHandler(X.class) → "este método trata exceções do tipo X"
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        // Extrai as mensagens de todos os campos que falharam
        //
        // ex.getBindingResult() → resultado do processo de validação
        // .getFieldErrors()     → lista de FieldError (um por campo inválido)
        // .stream()             → abre um fluxo para processar a lista
        // .map(FieldError::getDefaultMessage) → pega a mensagem de cada erro
        //   (o texto do atributo "message" das anotações @NotBlank, @Email, etc.)
        // .sorted()             → ordena alfabeticamente para resposta previsível
        // .toList()             → coleta em lista imutável
        List<String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .sorted()
                .toList();

        // Log em nível WARN — erro do cliente, não do servidor
        // request.getMethod() → "POST", "GET", "PUT"...
        // request.getRequestURI() → "/api/users", "/api/users/5"...
        log.warn("Validação falhou para {} {}: {}",
                request.getMethod(), request.getRequestURI(), fieldErrors);

        // Usa o factory method withFieldErrors() para incluir a lista de erros
        ErrorResponse error = ErrorResponse.withFieldErrors(
                HttpStatus.BAD_REQUEST.value(),   // 400
                "Validation Error",
                "Um ou mais campos são inválidos",
                request.getRequestURI(),
                fieldErrors
        );

        // ResponseEntity.badRequest() → atalho para HTTP 400
        return ResponseEntity.badRequest().body(error);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  HANDLER 2: Usuário Não Encontrado (HTTP 404)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Captura UserNotFoundException lançada pelo Service.
     *
     * Quando buscar, atualizar ou deletar um ID que não existe,
     * o Service lança UserNotFoundException.
     * Este handler a intercepta e retorna HTTP 404.
     *
     * HTTP 404 Not Found:
     *   O recurso com o ID informado não existe.
     *   "Procurei no banco e não encontrei."
     *
     * Exemplo de resposta:
     * HTTP 404
     * {
     *   "timestamp": "2025-03-14T10:31:00",
     *   "status": 404,
     *   "error": "Not Found",
     *   "message": "Usuário não encontrado com ID: 99",
     *   "path": "/api/users/99"
     * }
     * (sem fieldErrors — @JsonInclude(NON_NULL) omite campos null)
     */
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(
            UserNotFoundException ex,
            HttpServletRequest request) {

        // INFO (não WARN) — não é um erro, é um resultado esperado
        // Buscar um ID que não existe é comportamento normal de uma API
        log.info("Usuário não encontrado: id={}", ex.getUserId());

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(), // 404
                "Not Found",
                ex.getMessage(), // "Usuário não encontrado com ID: 99"
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(error);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  HANDLER 3: Email Duplicado (HTTP 409)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Captura EmailAlreadyExistsException lançada pelo Service.
     *
     * HTTP 409 Conflict:
     *   O dado enviado está correto no formato, mas conflita com dados existentes.
     *   "O email é válido, mas já pertence a outro usuário."
     *
     * Diferença importante:
     *   400 → formato errado ("joaoemail.com" → sem @)
     *   409 → formato correto, mas conflita ("joao@email.com" → já cadastrado)
     *
     * Exemplo de resposta:
     * HTTP 409
     * {
     *   "status": 409,
     *   "error": "Conflict",
     *   "message": "Email já cadastrado: joao@email.com",
     *   "path": "/api/users"
     * }
     */
    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleEmailConflict(
            EmailAlreadyExistsException ex,
            HttpServletRequest request) {

        log.info("Conflito de email: {}", ex.getEmail());

        ErrorResponse error = new ErrorResponse(
                HttpStatus.CONFLICT.value(), // 409
                "Conflict",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(error);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  HANDLER 4: Argumento Inválido (HTTP 400 — troca de senha, etc.)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Captura IllegalArgumentException — erros de lógica de negócio simples.
     *
     * Usado quando o UserService lança:
     *   throw new IllegalArgumentException("Senha atual incorreta");
     *   throw new IllegalArgumentException("Nova senha e confirmação não coincidem");
     *
     * Em projetos maiores, crie exceções específicas:
     *   InvalidPasswordException, PasswordMismatchException
     * Aqui usamos IllegalArgumentException para simplificar.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {

        log.warn("Argumento inválido em {} {}: {}",
                request.getMethod(), request.getRequestURI(), ex.getMessage());

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(), // 400
                "Bad Request",
                ex.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.badRequest().body(error);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  HANDLER 5: Tipo Inválido na URL (HTTP 400)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Captura erros de tipo nas variáveis de path.
     *
     * Exemplo:
     *   GET /api/users/abc → o Spring tenta converter "abc" para Long
     *   Falha → MethodArgumentTypeMismatchException
     *
     * Sem este handler, o Spring retornaria um erro técnico confuso.
     * Com ele, retornamos: "Parâmetro 'id' deve ser do tipo Long"
     *
     * String.format():
     *   "Parâmetro '%s' deve ser do tipo %s"
     *   %s → placeholder substituído pelo valor do argumento
     *   ex.getName() → "id" (nome do parâmetro na URL)
     *   ex.getRequiredType().getSimpleName() → "Long"
     *   Resultado: "Parâmetro 'id' deve ser do tipo Long"
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        // Formata mensagem amigável ao invés do erro técnico do Spring
        String message = String.format(
                "Parâmetro '%s' deve ser do tipo %s. Valor recebido: '%s'",
                ex.getName(),
                ex.getRequiredType() != null
                        ? ex.getRequiredType().getSimpleName()
                        : "desconhecido",
                ex.getValue()
        );

        log.warn("Tipo inválido na URL: {}", message);

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(), // 400
                "Bad Request",
                message,
                request.getRequestURI()
        );

        return ResponseEntity.badRequest().body(error);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  HANDLER 6: Fallback — qualquer outro erro (HTTP 500)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Captura QUALQUER exceção não tratada pelos handlers anteriores.
     *
     * Exception.class é a "mãe" de todas as exceções verificadas.
     * Este handler funciona como "pega tudo" — última linha de defesa.
     *
     * HTTP 500 Internal Server Error:
     *   "Algo deu muito errado no servidor que não prevemos."
     *   Não é culpa do cliente — é um bug ou situação inesperada no servidor.
     *
     * REGRA DE SEGURANÇA IMPORTANTE:
     *   Nunca exponha a mensagem técnica da exceção ao cliente em produção!
     *   ex.getMessage() pode conter:
     *     - Stack traces com nomes de classes internas
     *     - Queries SQL (revela estrutura do banco)
     *     - Dados sensíveis (nunca, mas pode acontecer por bug)
     *
     *   Logue o erro COMPLETO para investigação (com stack trace).
     *   Retorne ao cliente apenas mensagem genérica.
     *
     * Nível de log ERROR:
     *   Grave e urgente — deve gerar alerta de monitoramento em produção.
     *   O parâmetro final "ex" no log.error() inclui o stack trace completo.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericError(
            Exception ex,
            HttpServletRequest request) {

        // Log COMPLETO com stack trace para investigação no servidor
        log.error("Erro inesperado em {} {}: {}",
                request.getMethod(), request.getRequestURI(),
                ex.getMessage(), ex); // o "ex" no final inclui o stack trace

        // Resposta GENÉRICA ao cliente — sem detalhes técnicos
        ErrorResponse error = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(), // 500
                "Internal Server Error",
                "Ocorreu um erro inesperado. Tente novamente mais tarde " +
                "ou contate o suporte se o problema persistir.",
                request.getRequestURI()
                // ex.getMessage() NÃO é incluído — pode conter info sensível
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(error);
    }
}
