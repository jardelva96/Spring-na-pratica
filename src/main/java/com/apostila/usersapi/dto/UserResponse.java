package com.apostila.usersapi.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/**
 * DTO DE RESPOSTA — DADOS DO USUÁRIO
 * ─────────────────────────────────────────────────────────────────────────────
 * Representa os dados que a API RETORNA ao cliente sobre um usuário.
 *
 * REGRA FUNDAMENTAL: A SENHA NUNCA APARECE AQUI!
 * Este DTO não tem campo "password" — a senha nunca sai da API.
 *
 * Compare com a entidade User: ela tem todos os campos incluindo password.
 * O Service converte User → UserResponse antes de retornar ao Controller.
 *
 * Sem setters intencionalmente: UserResponse é imutável após criação.
 * Uma vez criado com o construtor, os valores não mudam.
 */
@Schema(description = "Dados do usuário retornados pela API")
public class UserResponse {

    @Schema(description = "ID único do usuário", example = "1")
    private final Long id;

    @Schema(description = "Nome completo", example = "João da Silva")
    private final String name;

    @Schema(description = "Email do usuário", example = "joao.silva@email.com")
    private final String email;

    @Schema(description = "Telefone (pode ser null se não informado)", example = "(11) 98765-4321")
    private final String phone;

    @Schema(description = "Perfil de acesso", example = "USER", allowableValues = {"USER", "ADMIN"})
    private final String role;

    @Schema(description = "Data e hora de criação", example = "2025-03-14T10:30:00")
    private final LocalDateTime createdAt;

    @Schema(description = "Data e hora da última atualização (null se nunca foi atualizado)")
    private final LocalDateTime updatedAt;

    @Schema(description = "Se o usuário está ativo", example = "true")
    private final Boolean active;

    /**
     * Construtor completo — a única forma de criar um UserResponse.
     * O Service usa este construtor para converter User → UserResponse.
     */
    public UserResponse(Long id, String name, String email, String phone,
                        String role, LocalDateTime createdAt,
                        LocalDateTime updatedAt, Boolean active) {
        this.id        = id;
        this.name      = name;
        this.email     = email;
        this.phone     = phone;
        this.role      = role;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.active    = active;
    }

    // ─── Apenas Getters (sem setters — objeto imutável) ──────────────────
    // O Jackson usa os getters para serializar o objeto em JSON
    public Long getId()                { return id; }
    public String getName()            { return name; }
    public String getEmail()           { return email; }
    public String getPhone()           { return phone; }
    public String getRole()            { return role; }
    public LocalDateTime getCreatedAt(){ return createdAt; }
    public LocalDateTime getUpdatedAt(){ return updatedAt; }
    public Boolean getActive()         { return active; }
}
