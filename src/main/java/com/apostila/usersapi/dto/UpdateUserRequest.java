package com.apostila.usersapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

// ═══════════════════════════════════════════════════════════════════════════════
//  POR QUE DTO SEPARADO PARA ATUALIZAÇÃO?
// ───────────────────────────────────────────────────────────────────────────────
//  O UserCreateRequest tem o campo "password" — ao criar, a senha é obrigatória.
//  No UPDATE, não queremos que o usuário possa trocar a senha por este endpoint.
//  Troca de senha tem fluxo de segurança próprio (exige senha atual).
//
//  Por isso, UpdateUserRequest tem apenas: name, email, phone.
//  Sem "password" — mesmo que o cliente envie, o campo não existe aqui
//  e o Jackson simplesmente ignora.
//
//  Campos que NÃO podem ser alterados via PUT /api/users/{id}:
//    ❌ id         → imutável, definido pelo banco
//    ❌ password   → endpoint separado: PATCH /api/users/{id}/password
//    ❌ role       → alterado apenas por ADMIN (futuro: JWT + autorização)
//    ❌ active     → endpoints dedicados: DELETE e PATCH /reactivate
//    ❌ createdAt  → imutável, definido no @PrePersist
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * DTO DE ATUALIZAÇÃO — dados que o cliente pode modificar
 * ─────────────────────────────────────────────────────────────────────────────
 * Usado no endpoint: PUT /api/users/{id}
 *
 * Todos os campos são obrigatórios para consistência (é um PUT, não PATCH).
 * Se o cliente não quiser mudar o telefone, deve enviar o atual ou null.
 */
@Schema(description = "Dados para atualizar um usuário existente (nome, email, telefone)")
public class UpdateUserRequest {

    /**
     * NOME — obrigatório mesmo no update
     * ────────────────────────────────────────────────────────────────────────
     * Se o usuário quer mudar só o email, ainda deve enviar o nome atual.
     * Isso é comportamento PUT (substituição total dos campos editáveis).
     *
     * Para PATCH verdadeiro (onde campos ausentes são mantidos), precisaríamos
     * de uma lógica diferente no Service — verificar cada campo se é null
     * antes de atualizar. Implementaremos isso em um exercício avançado!
     */
    @Schema(description = "Novo nome completo do usuário", example = "João Silva Santos")
    @NotBlank(message = "Nome é obrigatório")
    @Size(
        min     = 2,
        max     = 100,
        message = "Nome deve ter entre 2 e 100 caracteres"
    )
    private String name;

    /**
     * EMAIL — deve ser único no sistema (verificado no Service)
     * ────────────────────────────────────────────────────────────────────────
     * O @Email valida apenas o FORMAT (algo@dominio.com).
     * A verificação de unicidade (não existe outro usuário com este email)
     * é feita no UserService.update() — pois requer consulta ao banco.
     *
     * Por que a anotação @Email não verifica unicidade?
     *   Bean Validation é stateless (sem acesso ao banco).
     *   Verificar unicidade exige consulta → responsabilidade da camada de Service.
     */
    @Schema(description = "Novo email único do usuário", example = "joao.novo@email.com")
    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email deve ter formato válido (ex: usuario@dominio.com)")
    @Size(max = 150, message = "Email não pode ter mais de 150 caracteres")
    private String email;

    /**
     * TELEFONE — opcional
     * ────────────────────────────────────────────────────────────────────────
     * Sem @NotBlank → pode ser null ou vazio.
     * O cliente pode:
     *   - Enviar "(11) 99999-0000" → salva o telefone
     *   - Enviar null              → remove o telefone
     *   - Não enviar o campo       → Jackson define como null → remove o telefone
     */
    @Schema(description = "Novo telefone (opcional, null para remover)",
            example = "(21) 91234-5678",
            nullable = true)
    @Size(max = 20, message = "Telefone não pode ter mais de 20 caracteres")
    private String phone;

    // ─── Construtor padrão (obrigatório para o Jackson) ────────────────────
    // O Jackson precisa criar o objeto antes de preencher os campos
    public UpdateUserRequest() {}

    // ─── Construtor de conveniência (útil nos testes) ──────────────────────
    public UpdateUserRequest(String name, String email, String phone) {
        this.name  = name;
        this.email = email;
        this.phone = phone;
    }

    // ─── Getters e Setters ──────────────────────────────────────────────────
    // Jackson usa os getters para serializar (objeto → JSON)
    // e os setters para desserializar (JSON → objeto)
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return "UpdateUserRequest{" +
                "name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phone='" + phone + '\'' +
                '}';
    }
}
