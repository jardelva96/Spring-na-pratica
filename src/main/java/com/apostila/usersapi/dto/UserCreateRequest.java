package com.apostila.usersapi.dto;

import com.apostila.usersapi.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

// ═══════════════════════════════════════════════════════════════════════════════
//  O QUE É UM DTO? (Data Transfer Object)
// ───────────────────────────────────────────────────────────────────────────────
//  DTO é um objeto que carrega dados entre camadas da aplicação.
//  Pense nele como um "formulário" — exatamente os campos que o cliente
//  deve preencher para realizar uma operação.
//
//  POR QUE NÃO USAR A ENTIDADE USER DIRETAMENTE?
//
//  Problema sem DTO:
//    Controller recebe User (entidade) → o JSON pode incluir QUALQUER campo!
//    Ex: {"id": 999, "role": "ADMIN", "active": true, "name": "Hacker"}
//    O usuário mal-intencionado definiria o próprio ID, role e status!
//
//  Solução com DTO:
//    Controller recebe UserCreateRequest (DTO) → apenas os campos definidos aqui.
//    O DTO é como um formulário com campos fixos — o cliente não pode inventar novos.
//
//  RESPONSABILIDADE DE CADA DTO:
//    UserCreateRequest → dados para CRIAR um usuário (este arquivo)
//    UpdateUserRequest → dados para ATUALIZAR (sem senha)
//    ChangePasswordRequest → dados para TROCAR a senha
//    UserResponse → dados retornados AO cliente (sem senha!)
//    ErrorResponse → formato padronizado de erro
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * DTO DE CRIAÇÃO — dados enviados pelo cliente para criar um usuário
 * ─────────────────────────────────────────────────────────────────────────────
 * Este objeto é preenchido automaticamente pelo Jackson quando o Spring
 * recebe o JSON no corpo da requisição POST /api/users.
 *
 * JSON esperado:
 * {
 *   "name":     "João da Silva",
 *   "email":    "joao@email.com",
 *   "password": "MinhaSenh@123",
 *   "phone":    "(11) 98765-4321"   ← opcional
 * }
 *
 * O que acontece se o JSON vier com campos errados?
 *   - Campo obrigatório ausente → @NotBlank falha → HTTP 400 com mensagem
 *   - Email com formato errado  → @Email falha → HTTP 400
 *   - Senha fraca               → @ValidPassword falha → HTTP 400
 *   - Campo desconhecido        → Jackson ignora (configuração default)
 */
@Schema(description = "Dados para criar um novo usuário no sistema")
public class UserCreateRequest {

    /**
     * NOME COMPLETO
     * ────────────────────────────────────────────────────────────────────────
     * GUIA DAS ANOTAÇÕES DE VALIDAÇÃO DE TEXTO:
     *
     *   @NotNull   → campo não pode ser null
     *               {"email": "a@b.com"} (sem name) → name é null → FALHA
     *
     *   @NotEmpty  → campo não pode ser null NEM vazio ("")
     *               {"name": ""}  → vazio → FALHA
     *               {"name": " "} → só espaços → PASSA (problema!)
     *
     *   @NotBlank  → campo não pode ser null, NEM vazio, NEM só espaços ← MELHOR!
     *               {"name": "  "} → só espaços → FALHA
     *               Use sempre @NotBlank para campos de texto!
     *
     *   @Size      → controla tamanho mínimo e máximo do texto
     *               min = 2 → pelo menos 2 caracteres
     *               max = 100 → no máximo 100 caracteres
     *
     * Como funciona a validação:
     *   1. Controller recebe o JSON e anota @Valid no parâmetro
     *   2. Spring chama o Bean Validation (Hibernate Validator)
     *   3. Todas as anotações são verificadas
     *   4. Se alguma falhar → MethodArgumentNotValidException
     *   5. GlobalExceptionHandler captura → HTTP 400 com lista de erros
     */
    @Schema(description = "Nome completo do usuário", example = "João da Silva")
    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
    private String name;

    /**
     * EMAIL (ÚNICO NO SISTEMA)
     * ────────────────────────────────────────────────────────────────────────
     * @Email valida o FORMATO do email — não verifica se existe de verdade!
     *   "joao@email.com"     → VÁLIDO
     *   "joao@email"         → INVÁLIDO (sem extensão)
     *   "joaoemail.com"      → INVÁLIDO (sem @)
     *   "j@e.c"              → VÁLIDO (tecnicamente válido pelo RFC 5322)
     *
     * A unicidade (não duplicar no banco) é verificada no UserService.
     *
     * Por que a validação de unicidade não está aqui?
     *   Bean Validation é "stateless" — sem acesso ao banco.
     *   Para verificar unicidade, precisamos de uma query SQL.
     *   Isso é responsabilidade do Service (que tem acesso ao Repository).
     */
    @Schema(description = "Email único do usuário", example = "joao.silva@email.com")
    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email deve ter formato válido (ex: usuario@dominio.com)")
    @Size(max = 150, message = "Email não pode ter mais de 150 caracteres")
    private String email;

    /**
     * SENHA
     * ────────────────────────────────────────────────────────────────────────
     * @ValidPassword é nossa anotação personalizada (ver ValidPassword.java).
     * Ela exige:
     *   ✅ Mínimo 8 caracteres
     *   ✅ Pelo menos 1 letra MAIÚSCULA
     *   ✅ Pelo menos 1 letra minúscula
     *   ✅ Pelo menos 1 número
     *
     * Exemplos:
     *   "abc"           → INVÁLIDA (muito curta, sem maiúscula, sem número)
     *   "abcdefgh"      → INVÁLIDA (sem maiúscula e sem número)
     *   "Abcdefgh"      → INVÁLIDA (sem número)
     *   "Abcdefg1"      → VÁLIDA ✅
     *   "MinhaSenh@123" → VÁLIDA ✅
     *
     * LEMBRETE: a senha que chega aqui é o texto puro enviado pelo cliente.
     * O hash BCrypt é aplicado no UserService, não aqui!
     * Este DTO nunca toca no banco.
     */
    @Schema(
        description = "Senha: mínimo 8 caracteres, 1 maiúscula, 1 minúscula, 1 número",
        example     = "MinhaSenh@123"
    )
    @NotBlank(message = "Senha é obrigatória")
    @ValidPassword
    // @ValidPassword já inclui sua própria mensagem de erro detalhada
    // (ver PasswordValidator.java para a lógica completa)
    private String password;

    /**
     * TELEFONE (OPCIONAL)
     * ────────────────────────────────────────────────────────────────────────
     * Sem @NotBlank → o campo é opcional.
     * O cliente pode:
     *   - Enviar o campo com valor → salva o telefone
     *   - Enviar o campo como null → telefone fica null
     *   - Não enviar o campo → Jackson define como null automaticamente
     *
     * @Size sem @NotBlank:
     *   @Size ainda funciona quando o valor não é null.
     *   Se enviar phone="12345678901234567890123456", ultrapassa 20 → FALHA.
     *   Se enviar phone=null → @Size não valida null → PASSA.
     */
    @Schema(
        description = "Telefone do usuário (opcional)",
        example     = "(11) 98765-4321",
        nullable    = true
    )
    @Size(max = 20, message = "Telefone não pode ter mais de 20 caracteres")
    private String phone;

    // ─── Construtor padrão OBRIGATÓRIO para o Jackson ──────────────────────
    // O Jackson usa este construtor para criar o objeto antes de preencher
    // os campos com os valores do JSON.
    // Sem ele: com.fasterxml.jackson.databind.exc.InvalidDefinitionException
    public UserCreateRequest() {}

    // ─── Construtor de conveniência para testes ────────────────────────────
    public UserCreateRequest(String name, String email, String password, String phone) {
        this.name     = name;
        this.email    = email;
        this.password = password;
        this.phone    = phone;
    }

    // ─── Getters e Setters ──────────────────────────────────────────────────
    // IMPORTANTE: O Jackson usa os GETTERS para serializar (objeto → JSON)
    // e os SETTERS para desserializar (JSON → objeto).
    // Se não tiver getter/setter, o campo não é lido/escrito pelo Jackson!

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    // toString() sem a senha — nunca logamos senhas!
    @Override
    public String toString() {
        return "UserCreateRequest{" +
                "name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", password='[PROTECTED]'" + // senha NUNCA aparece em logs
                ", phone='" + phone + '\'' +
                '}';
    }
}
