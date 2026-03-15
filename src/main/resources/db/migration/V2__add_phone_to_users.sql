-- =============================================================================
--  V2__add_phone_to_users.sql
--  Adiciona coluna de telefone à tabela users
--
--  LIÇÃO: Como adicionar uma coluna com segurança em tabela existente
--  ───────────────────────────────────────────────────────────────────────────
--  Esta migration demonstra a forma CORRETA de adicionar uma coluna.
--
--  Cenário: o banco em produção já tem 10.000 usuários sem telefone.
--  Queremos adicionar a coluna phone sem quebrar nada.
--
--  FORMA ERRADA (quebraria em produção!):
--  ALTER TABLE users ADD COLUMN phone VARCHAR(20) NOT NULL;
--  Erro: "column phone of relation users contains null values"
--  O banco não aceita NOT NULL em colunas novas com registros existentes
--  porque esses registros não têm valor para a nova coluna (seria null).
--
--  FORMA CORRETA (este arquivo):
--  Adicionar como nullable → os registros existentes ficam com NULL.
--  Se quiser NOT NULL depois, use o padrão de 3 passos da V3!
-- =============================================================================

-- ADD COLUMN phone VARCHAR(20):
--   Adiciona a coluna phone à tabela existente
--   VARCHAR(20) → suficiente para qualquer formato:
--     "(11) 98765-4321" → 15 chars
--     "+55 (11) 98765-4321" → 19 chars
--   Sem NOT NULL → nullable por padrão → registros existentes ficam phone = NULL
--
-- Por que nullable e não NOT NULL com DEFAULT?
--   Poderíamos fazer: ADD COLUMN phone VARCHAR(20) DEFAULT 'sem telefone'
--   Mas um valor fake não é melhor que NULL para um campo opcional.
--   NULL significa "não informado" — é o valor semanticamente correto.
ALTER TABLE users
    ADD COLUMN phone VARCHAR(20);
-- NULL = "não informado" — semanticamente correto para campo opcional

-- Índice opcional — descomente se você vai buscar usuários por telefone:
-- CREATE INDEX idx_users_phone ON users(phone);
-- Geralmente não buscamos por telefone, então o índice seria desperdício.

-- Comentário de documentação (visível no psql com \d+ users)
COMMENT ON COLUMN users.phone IS 'Telefone do usuário — opcional, NULL se não informado';
