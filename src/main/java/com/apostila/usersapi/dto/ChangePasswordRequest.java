package com.apostila.usersapi.dto;

import com.apostila.usersapi.validation.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

// ═══════════════════════════════════════════════════════════════════════════════
//  POR QUE TROCAR SENHA É UM ENDPOINT SEPARADO?
// ───────────────────────────────────────────────────────────────────────────────
//  Troca de senha tem regras especiais de segurança:
//    1. O usuário deve confirmar a senha ATUAL antes de trocar (prova identidade)
//    2. A nova senha deve ser confirmada (digitada duas vezes) para evitar erros
//    3. Em sistemas com JWT, pode ser necessário invalidar todos os tokens ativos
//
//  Por isso, separamos a troca de senha do endpoint PUT /api/users/{id},
//  que atualiza apenas nome, email e telefone.
//
//  Endpoint: PATCH /api/users/{id}/password
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * DTO PARA TROCA DE SENHA
 * ─────────────────────────────────────────────────────────────────────────────
 * Contém três campos:
 *   - currentPassword: senha atual (para confirmar identidade)
 *   - newPassword:     nova senha (validada pelo @ValidPassword)
 *   - confirmPassword: repetição da nova senha (verificada no Service)
 *
 * A verificação de que newPassword == confirmPassword é feita no Service,
 * não aqui — validações que envolvem múltiplos campos são mais simples
 * de implementar na camada de serviço.
 *
 * (Existem formas de fazer isso com Bean Validation — @AssertTrue em um método
 * isPasswordsMatch() — mas complica o DTO desnecessariamente para iniciantes.)
 */
@Schema(description = "Dados para alterar a senha do usuário")
public class ChangePasswordRequest {

    /**
     * SENHA ATUAL — para confirmar que é o próprio usuário
     * ────────────────────────────────────────────────────────────────────────
     * O Service vai:
     *   1. Buscar o usuário no banco (que tem o hash da senha atual)
     *   2. Usar passwordEncoder.matches(currentPassword, user.getPassword())
     *   3. Se não bater → lança exceção (senha incorreta)
     *   4. Se bater → prossegue com a troca
     *
     * Isso garante que, mesmo que alguém acesse a API sem autorização,
     * não conseguirá trocar a senha sem saber a atual.
     * (Quando implementarmos JWT, a autenticação também protegerá isso.)
     */
    @Schema(
        description = "Senha atual do usuário (para confirmar identidade)",
        example = "SenhaAtual@123"
    )
    @NotBlank(message = "Senha atual é obrigatória")
    private String currentPassword;

    /**
     * NOVA SENHA — validada pelas mesmas regras de criação
     * ────────────────────────────────────────────────────────────────────────
     * @ValidPassword reutiliza a mesma lógica de validação do cadastro:
     *   - Mínimo 8 caracteres
     *   - Pelo menos 1 letra maiúscula
     *   - Pelo menos 1 letra minúscula
     *   - Pelo menos 1 número
     *
     * Isso garante que o usuário não possa enfraquecer a própria senha
     * em uma troca.
     */
    @Schema(
        description = "Nova senha (mín. 8 chars, 1 maiúscula, 1 minúscula, 1 número)",
        example = "NovaSenha@456"
    )
    @NotBlank(message = "Nova senha é obrigatória")
    @ValidPassword
    private String newPassword;

    /**
     * CONFIRMAÇÃO DA NOVA SENHA — previne erros de digitação
     * ────────────────────────────────────────────────────────────────────────
     * Pedir a senha duas vezes é uma prática UX para evitar que o usuário
     * cometa um erro de digitação e fique sem acesso à conta.
     *
     * A comparação newPassword == confirmPassword é feita no Service.
     * Aqui apenas garantimos que o campo foi enviado.
     */
    @Schema(
        description = "Confirmação da nova senha (deve ser igual à nova senha)",
        example = "NovaSenha@456"
    )
    @NotBlank(message = "Confirmação de senha é obrigatória")
    private String confirmPassword;

    // ─── Construtor padrão obrigatório para o Jackson ──────────────────────
    // O Jackson precisa deste construtor para desserializar o JSON da requisição
    public ChangePasswordRequest() {}

    // ─── Construtor de conveniência (útil nos testes) ──────────────────────
    // Permite criar o objeto com todos os campos de uma vez:
    //   new ChangePasswordRequest("atual", "nova", "nova")
    public ChangePasswordRequest(String currentPassword,
                                  String newPassword,
                                  String confirmPassword) {
        this.currentPassword = currentPassword;
        this.newPassword     = newPassword;
        this.confirmPassword = confirmPassword;
    }

    // ─── Getters e Setters ──────────────────────────────────────────────────
    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    // toString() sem as senhas (segurança em logs)
    @Override
    public String toString() {
        return "ChangePasswordRequest{" +
                "currentPassword='[PROTECTED]'" +
                ", newPassword='[PROTECTED]'" +
                ", confirmPassword='[PROTECTED]'" +
                '}';
    }
}
