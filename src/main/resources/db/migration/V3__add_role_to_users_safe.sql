-- =============================================================================
--  V3__add_role_to_users_safe.sql
--  Adiciona coluna role (perfil) à tabela users
--
--  LIÇÃO AVANÇADA: Padrão de 3 passos para NOT NULL em tabela com dados
--  ───────────────────────────────────────────────────────────────────────────
--  O campo "role" (USER ou ADMIN) é obrigatório — todo usuário tem um perfil.
--  Mas não podemos adicionar NOT NULL diretamente se já há registros!
--
--  PROBLEMA:
--    ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL;
--    → Erro: "column role of relation users contains null values"
--    Os registros existentes não têm valor para role → violação de NOT NULL
--
--  SOLUÇÃO: 3 passos que garantem segurança
--    Passo 1: ADD COLUMN nullable (permite null nos registros existentes)
--    Passo 2: UPDATE todos os existentes com um valor padrão
--    Passo 3: ALTER COLUMN para NOT NULL (agora todos têm valor → sem erro)
--
--  Em produção com muitos dados, o UPDATE (passo 2) pode ser lento.
--  Para tabelas com milhões de linhas, considere:
--    - Fazer em horário de baixo tráfego
--    - Processar em lotes: UPDATE ... WHERE id BETWEEN 1 AND 10000
--    - Ou usar DEFAULT no ALTER COLUMN (PostgreSQL 11+ faz atomicamente)
-- =============================================================================

-- ─── PASSO 1: Adiciona a coluna como nullable ─────────────────────────────────
-- DEFAULT 'USER' instrui o banco a preencher registros existentes automaticamente.
-- No PostgreSQL 11+, ADD COLUMN com DEFAULT não reescreve todos os registros
-- (operação rápida). Em versões mais antigas, reescrevia a tabela inteira.
ALTER TABLE users
    ADD COLUMN role VARCHAR(20) DEFAULT 'USER';
-- Após este comando:
--   - Registros existentes: role = 'USER' (pelo DEFAULT)
--   - Novos registros sem role informado: role = 'USER' (pelo DEFAULT)
--   - A coluna ainda aceita NULL explícito (é nullable ainda)

-- ─── PASSO 2: Garante que NENHUM registro ficou sem valor ────────────────────
-- O DEFAULT do passo 1 já preencheu tudo, mas este UPDATE é uma garantia
-- adicional — bom para documentar a intenção e cobrir edge cases.
-- Em bancos mais antigos que não aplicam DEFAULT automaticamente, este passo
-- é essencial.
UPDATE users
    SET role = 'USER'
    WHERE role IS NULL;
-- role IS NULL (e não role = NULL!) — em SQL, comparação com NULL usa IS NULL

-- ─── PASSO 3: Agora todos têm valor — pode aplicar NOT NULL ──────────────────
-- Sem este passo, um INSERT futuro poderia omitir role (ficaria NULL).
-- Queremos garantir que todo usuário SEMPRE tenha um perfil.
ALTER TABLE users
    ALTER COLUMN role SET NOT NULL;
-- A partir de agora: qualquer INSERT sem role explícito usa o DEFAULT 'USER'
-- e qualquer UPDATE role = NULL falha com constraint violation.

-- ─── ÍNDICE PARA BUSCA POR ROLE ──────────────────────────────────────────────
-- Consultas como "listar todos os ADMINs" se beneficiam deste índice:
--   SELECT * FROM users WHERE role = 'ADMIN' AND active = true
--
-- Índice B-tree (padrão) funciona bem para igualdade (= 'ADMIN').
-- Para poucas categorias (USER/ADMIN), o PostgreSQL pode preferir sequential scan
-- em tabelas pequenas, mas o índice ajuda em tabelas grandes.
CREATE INDEX idx_users_role ON users(role);

-- ─── COMENTÁRIO DE DOCUMENTAÇÃO ──────────────────────────────────────────────
COMMENT ON COLUMN users.role IS 'Perfil de acesso: USER (padrão) ou ADMIN. Nunca NULL.';
