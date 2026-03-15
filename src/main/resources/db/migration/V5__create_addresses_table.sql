-- =============================================================================
--  V5__create_addresses_table.sql
--  Cria tabela de endereços com chave estrangeira para users
--
--  RELACIONAMENTO: Um usuário pode ter múltiplos endereços (1:N)
--  Do lado do banco: a tabela addresses tem uma coluna user_id (FK → users.id)
--  Do lado do Java:  User tem @OneToMany, Address tem @ManyToOne
-- =============================================================================

CREATE TABLE addresses (
    id          BIGSERIAL       PRIMARY KEY,

    -- CHAVE ESTRANGEIRA: referencia o id da tabela users
    -- NOT NULL: todo endereço pertence a algum usuário
    user_id     BIGINT          NOT NULL,

    street      VARCHAR(200)    NOT NULL,
    number      VARCHAR(20),                -- pode ser nulo (ex: "sem número")
    complement  VARCHAR(100),               -- pode ser nulo (apto, bloco, etc.)
    city        VARCHAR(100)    NOT NULL,
    state       CHAR(2)         NOT NULL,   -- sigla do estado (SP, RJ, MG...)
    zip_code    VARCHAR(9)      NOT NULL,   -- CEP: 00000-000
    country     VARCHAR(50)     NOT NULL DEFAULT 'Brasil',

    created_at  TIMESTAMP       NOT NULL DEFAULT NOW(),

    -- CONSTRAINT DE CHAVE ESTRANGEIRA
    -- Nomear a constraint facilita identificar erros nos logs
    CONSTRAINT fk_address_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,      -- ao deletar o user, deleta todos os endereços dele
        -- Alternativas:
        -- ON DELETE SET NULL   → coloca NULL no user_id (só se nullable)
        -- ON DELETE RESTRICT   → impede deletar o user se tiver endereços
        -- ON DELETE NO ACTION  → padrão — erro se houver dependentes

    -- Valida que o estado tem exatamente 2 caracteres maiúsculos
    CONSTRAINT chk_state_format CHECK (state ~ '^[A-Z]{2}$')
);

-- ÍNDICE NA CHAVE ESTRANGEIRA
-- Sempre crie índice em colunas de FK!
-- Sem índice, JOINs entre users e addresses fazem full scan da tabela
CREATE INDEX idx_addresses_user_id ON addresses(user_id);

-- Índice para busca por CEP (comum em sistemas que buscam endereços por região)
CREATE INDEX idx_addresses_zip_code ON addresses(zip_code);

COMMENT ON TABLE addresses IS 'Endereços dos usuários — relação 1:N com users';
COMMENT ON COLUMN addresses.user_id IS 'FK para users.id — dono do endereço';
