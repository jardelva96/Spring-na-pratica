package com.apostila.usersapi.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// ═══════════════════════════════════════════════════════════════════════════════
//  O QUE É UMA ENTIDADE JPA? (conceito fundamental)
// ───────────────────────────────────────────────────────────────────────────────
//  JPA = Java Persistence API
//  É uma especificação Java para mapear objetos Java para tabelas de banco.
//
//  Pense assim:
//    Tabela "users" no banco → Classe "User" no Java
//    Linha/registro na tabela → Objeto/instância da classe User
//    Coluna "name"            → Campo String name
//
//  O Hibernate implementa o JPA e faz a "tradução":
//    userRepository.save(user) → INSERT INTO users (...) VALUES (...)
//    userRepository.findById(1) → SELECT * FROM users WHERE id = 1
//    userRepository.delete(user) → DELETE FROM users WHERE id = ?
//
//  IMPORTANTE: A entidade modela o BANCO. O DTO (UserResponse, UserCreateRequest)
//  modela a API. São coisas diferentes! Nunca exponha a entidade diretamente.
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * ENTIDADE USER — Representa um usuário no banco de dados
 * ─────────────────────────────────────────────────────────────────────────────
 * Esta classe é espelhada na tabela "users" do PostgreSQL.
 * Cada campo Java corresponde a uma coluna no banco.
 *
 * ESTRUTURA DA TABELA (criada pela migration V1, expandida por V2, V3, V4):
 * ┌──────────────┬──────────────┬────────────────────────────────────┐
 * │  Coluna SQL  │  Campo Java  │  Descrição                         │
 * ├──────────────┼──────────────┼────────────────────────────────────┤
 * │  id          │  Long id     │  Identificador único (auto gerado) │
 * │  name        │  String name │  Nome completo                     │
 * │  email       │  String email│  Email único para login            │
 * │  password    │  String pass │  Hash BCrypt (NUNCA texto puro)    │
 * │  phone       │  String phone│  Telefone (opcional)               │
 * │  role        │  String role │  Perfil: USER ou ADMIN             │
 * │  created_at  │  LocalDT     │  Data de criação (automática)      │
 * │  updated_at  │  LocalDT     │  Última atualização (automática)   │
 * │  active      │  Boolean     │  Soft delete: false = inativo      │
 * └──────────────┴──────────────┴────────────────────────────────────┘
 */
@Entity
// @Entity → "Esta classe representa uma tabela no banco"
// Sem esta anotação, o Hibernate ignora a classe completamente.

@Table(name = "users")
// @Table → especifica o nome da tabela no banco.
// Por padrão, o Hibernate usaria "user" (nome da classe em lowercase),
// mas "user" é uma palavra reservada no PostgreSQL — daí o nome "users".
// Boa prática: sempre especifique o nome explicitamente!

public class User {

    // ═══════════════════════════════════════════════════════════════════════════
    //  CAMPOS / ATRIBUTOS — cada um vira uma coluna no banco
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * CHAVE PRIMÁRIA (PRIMARY KEY)
     * ────────────────────────────────────────────────────────────────────────
     * Toda tabela precisa de uma coluna que identifique UNICAMENTE cada linha.
     * Aqui usamos Long (número inteiro de 64 bits — suporta bilhões de usuários).
     *
     * @Id              → "Este campo é a chave primária"
     * @GeneratedValue  → "O valor é gerado automaticamente — não passe manualmente"
     *
     * GenerationType.IDENTITY:
     *   Delega a geração ao banco via BIGSERIAL/SEQUENCE.
     *   Após o INSERT, o Hibernate busca o ID gerado e preenche este campo.
     *
     * Outros tipos de GenerationType (para conhecimento):
     *   SEQUENCE → usa uma sequence explícita do banco (mais eficiente em lote)
     *   UUID     → gera UUIDs (strings, não números) — melhor para sistemas distribuídos
     *   AUTO     → o Hibernate escolhe o melhor para o banco (evitar — menos explícito)
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * NOME DO USUÁRIO
     * ────────────────────────────────────────────────────────────────────────
     * @Column permite personalizar como o campo é mapeado para a coluna.
     *
     *   name     = "name"   → nome da coluna (aqui é igual ao campo, seria opcional)
     *   nullable = false    → a coluna é NOT NULL no banco
     *   length   = 100      → VARCHAR(100) — máximo 100 caracteres
     *
     * Quando o campo Java e a coluna têm o mesmo nome (com snake_case automático),
     * @Column é opcional. Mas ser explícito é uma boa prática de documentação!
     */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /**
     * EMAIL DO USUÁRIO (ÚNICO)
     * ────────────────────────────────────────────────────────────────────────
     * unique = true → o Hibernate sabe que este campo é único.
     * MAS ATENÇÃO: com ddl-auto=validate, o Hibernate NÃO cria a constraint
     * UNIQUE no banco — quem cria é a migration V1 (UNIQUE keyword no SQL).
     *
     * Temos duas camadas de proteção contra emails duplicados:
     *   1. Java (Service): verificamos com existsByEmail() antes de salvar
     *   2. Banco (SQL): a constraint UNIQUE na migration impede duplicatas
     *
     * A dupla proteção é importante porque:
     *   - A verificação Java tem uma race condition (dois pedidos simultâneos
     *     passam pela verificação antes de um salvar — raro mas possível)
     *   - O banco é a linha de defesa final e garante consistência
     */
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /**
     * SENHA (ARMAZENADA COMO HASH)
     * ────────────────────────────────────────────────────────────────────────
     * REGRA DE OURO DE SEGURANÇA: JAMAIS armazene senhas em texto puro!
     *
     * O que armazenamos: hash BCrypt — ex: "$2a$12$xLq.../TXBtT..."
     * O que NÃO armazenamos: "minhasenha123"
     *
     * Como o BCrypt funciona:
     *   1. Gera um "salt" aleatório (sequência aleatória única)
     *   2. Combina o salt com a senha
     *   3. Aplica o algoritmo de hash 2^12 vezes (fator de custo 12)
     *   4. Resultado: string de ~60 caracteres, única a cada chamada
     *
     * Para verificar se a senha está correta:
     *   passwordEncoder.matches("senha digitada", hashArmazenado)
     *   → Nunca "descriptografa" o hash; aplica o mesmo processo e compara
     *
     * Por que o hash é diferente toda vez mesmo para a mesma senha?
     *   Porque o salt é aleatório em cada chamada!
     *   Isso evita "rainbow tables" (tabelas pré-calculadas de hashes comuns).
     */
    @Column(nullable = false, length = 255)
    private String password;

    /**
     * TELEFONE (OPCIONAL)
     * ────────────────────────────────────────────────────────────────────────
     * Note que NÃO há nullable = false → a coluna aceita NULL no banco.
     * O campo Java pode ser null — o cliente não precisa enviar.
     *
     * Adicionado na migration V2 (jamais modificamos V1 após executada!).
     */
    @Column(length = 20)
    private String phone;

    /**
     * PERFIL DE ACESSO (ROLE)
     * ────────────────────────────────────────────────────────────────────────
     * "USER"  → usuário comum — acesso às próprias informações
     * "ADMIN" → administrador — acesso a tudo
     *
     * O valor "USER" é o default tanto no Java (abaixo) quanto no banco
     * (migration V3: DEFAULT 'USER').
     *
     * Por que String e não Enum?
     *   Strings são mais simples para iniciantes.
     *   Com Enum, precisaríamos de @Enumerated(EnumType.STRING) e
     *   criar uma classe separada. Para projetos maiores, Enum é preferível.
     *   Aprenderemos Enum no próximo módulo!
     *
     * Adicionado na migration V3.
     */
    @Column(nullable = false, length = 20)
    private String role = "USER"; // valor default no Java — aplicado ao criar new User()

    /**
     * DATA E HORA DE CRIAÇÃO
     * ────────────────────────────────────────────────────────────────────────
     * LocalDateTime = data + hora sem fuso horário.
     * Formato: 2025-03-14T10:30:00
     *
     * updatable = false → MUITO IMPORTANTE!
     *   Quando o Hibernate faz um UPDATE, ele IGNORA este campo.
     *   O createdAt nunca muda depois do primeiro INSERT.
     *   Sem updatable=false, uma atualização acidental poderia mudar a data.
     *
     * O valor é preenchido no método onCreate() com @PrePersist (abaixo).
     * Não recebemos este campo do cliente — é sempre gerado internamente.
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * DATA E HORA DA ÚLTIMA ATUALIZAÇÃO
     * ────────────────────────────────────────────────────────────────────────
     * É NULL até a primeira atualização (por isso sem nullable = false).
     * A resposta da API mostrará null para usuários nunca atualizados.
     *
     * Graças ao @JsonInclude(NON_NULL) no ErrorResponse e nas configurações
     * do Jackson (application.properties), campos null não aparecem no JSON.
     *
     * Adicionado na migration V4.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * SOFT DELETE (DELEÇÃO SUAVE)
     * ────────────────────────────────────────────────────────────────────────
     * true  → usuário ativo (aparece nas listagens)
     * false → usuário "deletado" (oculto, mas existe no banco)
     *
     * Por que não deletar de verdade?
     *   - Auditoria: saber que o usuário existiu
     *   - Evitar problemas: se o usuário tem pedidos, posts, comentários —
     *     deletar causaria erros de FK (Foreign Key)
     *   - Recuperação: se desativou por engano, é fácil reativar
     *   - Análise: dados históricos para relatórios
     *
     * O padrão é true (todo usuário começa ativo).
     */
    @Column(nullable = false)
    private Boolean active = true;

    // ═══════════════════════════════════════════════════════════════════════════
    //  LIFECYCLE CALLBACKS — métodos chamados automaticamente pelo JPA
    // ═══════════════════════════════════════════════════════════════════════════
    //
    //  O JPA define vários "momentos" no ciclo de vida de uma entidade:
    //
    //  @PrePersist  → antes do INSERT (novo registro)
    //  @PostPersist → depois do INSERT
    //  @PreUpdate   → antes do UPDATE (registro existente)
    //  @PostUpdate  → depois do UPDATE
    //  @PreRemove   → antes do DELETE
    //  @PostLoad    → depois de carregar do banco (SELECT)
    //
    //  Usamos @PrePersist e @PreUpdate para preencher timestamps automaticamente.
    //  O cliente nunca precisa enviar esses campos!

    /**
     * Executado ANTES do INSERT.
     * Preenche createdAt com o momento atual.
     *
     * Por que protected e não private?
     *   O JPA pode chamar via subclasses (proxies do Hibernate).
     *   protected permite isso sem expor ao mundo externo.
     */
    @PrePersist
    protected void onCreate() {
        // LocalDateTime.now() = data e hora atual do servidor
        // ATENÇÃO: em sistemas internacionais, use OffsetDateTime ou ZonedDateTime
        // para incluir o fuso horário!
        createdAt = LocalDateTime.now();

        // updatedAt fica NULL no primeiro INSERT
        // Só é preenchido na primeira atualização (@PreUpdate abaixo)
    }

    /**
     * Executado ANTES de cada UPDATE.
     * Atualiza updatedAt toda vez que o usuário é modificado.
     *
     * O Spring/Hibernate detecta automaticamente que a entidade mudou
     * e chama o UPDATE. Esse comportamento chama "dirty checking":
     * o Hibernate compara o estado atual com o estado original e
     * só faz UPDATE se algo mudou.
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  CONSTRUTORES
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * CONSTRUTOR PADRÃO (sem argumentos) — OBRIGATÓRIO!
     * ────────────────────────────────────────────────────────────────────────
     * O Hibernate usa reflection para criar instâncias ao carregar dados do banco.
     * Ele chama: User.class.getDeclaredConstructor().newInstance()
     * Isso exige um construtor sem argumentos.
     *
     * Se você remover este construtor: HibernateException: No default constructor
     *
     * Por que não @NoArgsConstructor do Lombok?
     *   Lombok é uma biblioteca que gera código. Não a usamos aqui para
     *   mostrar explicitamente o que acontece "por baixo dos panos".
     *   Em projetos reais, @NoArgsConstructor do Lombok é muito comum!
     */
    public User() {
        // Corpo vazio intencional — o Hibernate apenas precisa que exista
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  GETTERS E SETTERS — acesso controlado aos campos privados
    // ═══════════════════════════════════════════════════════════════════════════
    //
    //  Por que campos são private?
    //    Encapsulamento: outros objetos não devem acessar os campos diretamente.
    //    Isso permite validar ou transformar os dados no setter se necessário.
    //
    //  Por que precisamos de getters e setters?
    //    - O Jackson (JSON) usa os getters para serializar (objeto → JSON)
    //      e os setters para desserializar (JSON → objeto)
    //    - O Hibernate usa getters/setters para ler e escrever os campos
    //
    //  Dica IntelliJ: Alt+Insert → Getter and Setter (gera automaticamente!)

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    // NOTA: getPassword() existe para o Hibernate e testes,
    // mas nunca incluímos a senha no UserResponse que vai ao cliente!
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    // Sem setter para createdAt — o @PrePersist define o valor automaticamente.
    // O setter público poderia ser usado acidentalmente para sobrescrever.
    // Em código real, você pode omitir o setter de campos updatable=false.
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    // ═══════════════════════════════════════════════════════════════════════════
    //  toString() — representação textual do objeto (para debug/logs)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * toString() é chamado quando você usa o objeto em concatenação de strings
     * ou quando o logger precisa imprimir o objeto.
     *
     * Ex: log.debug("Usuário: {}", user); → chama user.toString()
     *
     * ATENÇÃO: NUNCA inclua o campo "password" no toString()!
     * Logs aparecem em arquivos que podem ser acessados por outras pessoas.
     * Expor senhas (mesmo em hash) em logs é uma vulnerabilidade de segurança.
     *
     * Dica IntelliJ: Alt+Insert → toString() (gera automaticamente!)
     */
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                // password OMITIDO intencionalmente por segurança
                ", phone='" + phone + '\'' +
                ", role='" + role + '\'' +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", active=" + active +
                '}';
    }
}
