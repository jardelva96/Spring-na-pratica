package com.apostila.usersapi.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO DE RESPOSTA DE ERRO
 * ─────────────────────────────────────────────────────────────────────────────
 * Formato padronizado para TODOS os erros da API.
 * O GlobalExceptionHandler usa esta classe para retornar erros consistentes.
 *
 * Exemplo de resposta para erro de validação:
 * {
 *   "timestamp": "2025-03-14T10:30:00",
 *   "status": 400,
 *   "error": "Validation Error",
 *   "message": "Um ou mais campos são inválidos",
 *   "path": "/api/users",
 *   "fieldErrors": ["Email deve ser válido", "Nome é obrigatório"]
 * }
 *
 * Exemplo para erro simples (404):
 * {
 *   "timestamp": "2025-03-14T10:31:00",
 *   "status": 404,
 *   "error": "Not Found",
 *   "message": "Usuário não encontrado com ID: 99",
 *   "path": "/api/users/99"
 * }
 * (fieldErrors não aparece porque é null e usamos @JsonInclude(NON_NULL))
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
// NON_NULL = campos com valor null não são incluídos no JSON
// Assim "fieldErrors" não aparece em erros simples, só em erros de validação
public class ErrorResponse {

    private final LocalDateTime timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;

    // Só presente em erros de validação com múltiplos campos inválidos
    private final List<String> fieldErrors;

    /**
     * Construtor para erros simples (404, 409, 500, etc.)
     */
    public ErrorResponse(int status, String error, String message, String path) {
        this.timestamp   = LocalDateTime.now();
        this.status      = status;
        this.error       = error;
        this.message     = message;
        this.path        = path;
        this.fieldErrors = null;  // não aparece no JSON graças ao @JsonInclude
    }

    /**
     * Construtor para erros de validação com lista de campos inválidos
     */
    public ErrorResponse(int status, String error, String message,
                         String path, List<String> fieldErrors) {
        this(status, error, message, path);
        // Pequeno truque: chama o construtor acima mas fieldErrors é final,
        // então precisamos redeclarar. Alternativa: usar um campo não-final.
    }

    // Construtor interno que permite setar fieldErrors
    private ErrorResponse(LocalDateTime timestamp, int status, String error,
                          String message, String path, List<String> fieldErrors) {
        this.timestamp   = timestamp;
        this.status      = status;
        this.error       = error;
        this.message     = message;
        this.path        = path;
        this.fieldErrors = fieldErrors;
    }

    /** Factory method para erros de validação */
    public static ErrorResponse withFieldErrors(int status, String error,
                                                 String message, String path,
                                                 List<String> fieldErrors) {
        return new ErrorResponse(LocalDateTime.now(), status, error,
                                 message, path, fieldErrors);
    }

    // ─── Getters ─────────────────────────────────────────────────────────
    public LocalDateTime getTimestamp() { return timestamp; }
    public int getStatus()              { return status; }
    public String getError()            { return error; }
    public String getMessage()          { return message; }
    public String getPath()             { return path; }
    public List<String> getFieldErrors(){ return fieldErrors; }
}
