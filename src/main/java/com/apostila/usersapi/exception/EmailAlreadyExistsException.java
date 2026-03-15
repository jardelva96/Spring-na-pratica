package com.apostila.usersapi.exception;

// ═══════════════════════════════════════════════════════════════════════════════
//  HTTP 409 CONFLICT — quando usar?
// ───────────────────────────────────────────────────────────────────────────────
//  Muitos desenvolvedores retornam HTTP 400 (Bad Request) para qualquer erro.
//  Mas os códigos HTTP têm significados específicos — usar corretamente
//  ajuda os clientes da API a entenderem o que aconteceu:
//
//  HTTP 400 Bad Request → dados MAL FORMATADOS
//    Ex: email sem @, nome vazio, senha muito curta
//    "O que você enviou está errado no formato"
//
//  HTTP 409 Conflict → dados válidos, mas CONFLITAM com o estado atual
//    Ex: email já cadastrado, username duplicado, versão desatualizada
//    "O que você enviou está correto, mas conflita com o que já existe"
//
//  HTTP 404 Not Found → recurso não existe
//    Ex: buscar usuário id=999 que não existe
//
//  HTTP 422 Unprocessable Entity → semanticamente inválido
//    Ex: data de nascimento no futuro, saldo negativo onde não permitido
//    (Alguns preferem 422 para erros de negócio, outros usam 400/409)
//
//  USO CORRETO NESTA API:
//    Email formato inválido → 400 (Bean Validation: @Email)
//    Email já cadastrado    → 409 (regra de negócio: email único)
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * EXCEÇÃO: EMAIL JÁ CADASTRADO (HTTP 409)
 * ─────────────────────────────────────────────────────────────────────────────
 * Lançada pelo UserService quando tentamos usar um email que já pertence
 * a outro usuário no banco.
 *
 * Situações que causam este erro:
 *   1. POST /api/users → criar usuário com email que já existe
 *   2. PUT /api/users/{id} → atualizar email para um que outro usuário já usa
 *
 * Quem captura: GlobalExceptionHandler.handleEmailConflict()
 * Resposta ao cliente: HTTP 409 Conflict
 *
 * Exemplo de uso no Service:
 *   if (userRepository.existsByEmail(email)) {
 *       throw new EmailAlreadyExistsException(email);
 *   }
 *
 * Exemplo de resposta JSON ao cliente:
 * {
 *   "timestamp": "2025-03-14T10:30:00",
 *   "status": 409,
 *   "error": "Conflict",
 *   "message": "Email já cadastrado: joao@email.com",
 *   "path": "/api/users"
 * }
 */
public class EmailAlreadyExistsException extends RuntimeException {

    /**
     * Email que causou o conflito.
     *
     * Armazenamos o email para:
     *   - O GlobalExceptionHandler logar qual email causou conflito
     *   - A mensagem de erro ser consistente e informativa
     *   - Testes verificarem o email sem depender de string formatada
     *
     * CUIDADO: em APIs públicas, revelar o email pode ser um vazamento de
     * informação (confirma que aquele email está cadastrado).
     * Para APIs com segurança mais estrita, a mensagem seria genérica:
     * "Não foi possível completar o cadastro" (sem revelar o email).
     * Aqui optamos pela clareza didática.
     */
    private final String email;

    /**
     * Construtor com o email duplicado.
     *
     * A mensagem é passada para RuntimeException via super():
     * "Email já cadastrado: joao@email.com"
     *
     * Esta mensagem é acessada pelo GlobalExceptionHandler com ex.getMessage()
     * e incluída no corpo JSON da resposta de erro.
     */
    public EmailAlreadyExistsException(String email) {
        super("Email já cadastrado: " + email);
        this.email = email;
    }

    /**
     * Getter do email — usado pelo GlobalExceptionHandler para logging.
     *
     * log.info("Email conflict: {}", ex.getEmail());
     *   → "Email conflict: joao@email.com"
     */
    public String getEmail() {
        return email;
    }
}
