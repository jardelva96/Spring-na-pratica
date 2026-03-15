-- =============================================================================
--  V1__create_users_table.sql
--  MIGRATION INICIAL — cria a tabela principal de usuários
--
--  O QUE É UMA MIGRATION?
--  ───────────────────────────────────────────────────────────────────────────
--  Migration é um arquivo SQL versionado que modifica o schema do banco.
--  O Flyway registra quais migrations já foram executadas e aplica apenas
--  as novas. Assim, todos os ambientes (dev, homologação, produção) ficam
--  sempre no mesmo estado.
--
--  NOMENCLATURA FLYWAY (obrigatória!):
--  V  → Versioned migration (executa uma vez, em ordem crescente)
--  1  → número da versão (deve ser único e crescente)
--  __ → DOIS underscores separam versão de descrição (detalhe importante!)
--  create_users_table → descrição (underscores viram espaços no histórico)
--
--  Outros prefixos Flyway:
--  U → Undo migration (desfaz uma versioned) — requer licença Pro
--  R → Repeatable migration (re-executa quando o conteúdo muda)
--     Útil para: views, stored procedures, functions
--
--  REGRA DE OURO — NUNCA edite um arquivo de migration após executar!
--  ───────────────────────────────────────────────────────────────────────────
--  O Flyway registra o CHECKSUM (hash MD5) de cada arquivo executado.
--  Se você editar o arquivo, o checksum muda e o Flyway rejeita na próxima
--  vez com: "Migration checksum mismatch for migration V1".
--
--  Isso protege contra mudanças acidentais em migrations já aplicadas
--  em outros ambientes.
--
--  Para corrigir algo: CRIE UMA NOVA MIGRATION (V2, V3, etc.)
-- =============================================================================

CREATE TABLE users (

    -- ─── CHAVE PRIMÁRIA ──────────────────────────────────────────────────────
    -- BIGSERIAL = tipo de dado do PostgreSQL que combina:
    --   BIGINT → número inteiro de 64 bits (aceita até ~9,2 quintilhões de valores)
    --   SEQUENCE → cria uma sequence automática que gera o próximo valor
    --
    -- Por que BIGINT e não INT?
    --   INT suporta ~2,1 bilhões (pode parecer muito, mas sistemas grandes alcançam isso)
    --   BIGINT suporta ~9,2 quintilhões (praticamente ilimitado)
    --   Custo? 4 bytes a mais por registro. Vale a pena!
    --
    -- PRIMARY KEY = NOT NULL + UNIQUE + índice B-tree automático
    -- O banco usa este índice para buscas por ID (super rápido!)
    id          BIGSERIAL       PRIMARY KEY,

    -- ─── NOME DO USUÁRIO ─────────────────────────────────────────────────────
    -- VARCHAR(N) = "variable character" — texto de tamanho variável até N chars
    --   "João" ocupa 4 chars no banco (não 100)
    --   Diferente de CHAR(100) que sempre ocupa 100 chars (preenchendo com espaços)
    --
    -- NOT NULL = constraint que impede inserir NULL para este campo
    --   Equivalente ao nullable = false no @Column do Java
    --   O banco rejeita: INSERT INTO users (email, password) ... (sem name)
    name        VARCHAR(100)    NOT NULL,

    -- ─── EMAIL ───────────────────────────────────────────────────────────────
    -- UNIQUE = cria uma constraint de unicidade E um índice B-tree automático
    --
    -- Duas camadas de proteção contra duplicatas:
    --   1ª: Java (Service): userRepository.existsByEmail() → EmailAlreadyExistsException
    --   2ª: Banco (SQL): UNIQUE constraint → rejeita com DataIntegrityViolationException
    --
    -- Por que duas camadas?
    --   A verificação Java tem race condition (dois requests simultâneos podem
    --   passar pela verificação antes de um salvar). O banco é a última garantia.
    email       VARCHAR(150)    NOT NULL UNIQUE,

    -- ─── SENHA (HASH BCRYPT) ──────────────────────────────────────────────────
    -- NUNCA armazene a senha em texto puro!
    --
    -- O que armazenamos: hash BCrypt
    --   Exemplo: "$2a$12$xLq9fJkM.../TXBtT..."
    --   Começa com "$2a$" → identifica que é BCrypt
    --   "$12$" → fator de custo (12 = 2^12 iterações)
    --   O restante: salt (22 chars) + hash (31 chars)
    --
    -- VARCHAR(255) é mais que suficiente (BCrypt gera ~60 chars)
    -- O tamanho maior protege no caso de trocar o algoritmo no futuro
    password    VARCHAR(255)    NOT NULL,

    -- ─── TIMESTAMP DE CRIAÇÃO ─────────────────────────────────────────────────
    -- TIMESTAMP armazena data + hora sem fuso horário
    -- Formato: 2025-03-14 10:30:00.123456
    --
    -- DEFAULT NOW():
    --   O banco preenche automaticamente com a data/hora atual do servidor
    --   O Java também define via @PrePersist — o DEFAULT do banco é um backup
    --
    -- NOT NULL: todo registro deve ter data de criação
    -- No Java: updatable = false no @Column impede que o Hibernate sobrescreva
    created_at  TIMESTAMP       NOT NULL DEFAULT NOW(),

    -- ─── SOFT DELETE ──────────────────────────────────────────────────────────
    -- BOOLEAN armazena true/false (internamente: 1/0)
    --
    -- DEFAULT TRUE: todo usuário começa ativo
    -- NOT NULL: não pode ser null — sempre sabe se está ativo ou não
    --
    -- POR QUE SOFT DELETE (desativar) AO INVÉS DE DELETE (apagar)?
    --   ✅ Auditoria: mantém histórico de que o usuário existiu
    --   ✅ Evita problemas de FK: se o usuário tem pedidos/posts/comentários,
    --      deletar fisicamente quebraria essas relações
    --   ✅ Recuperação: fácil reativar se desativado por engano
    --   ✅ Análise: dados históricos para relatórios e métricas
    --   ❌ Desvantagem: tabela cresce mais. Solução: arquivar periodicamente.
    active      BOOLEAN         NOT NULL DEFAULT TRUE

);

-- =============================================================================
--  ÍNDICES ADICIONAIS
-- =============================================================================

-- O PostgreSQL já cria índices automáticos para:
--   PRIMARY KEY → idx em id
--   UNIQUE → idx em email

-- Índice para consultas de listagem (filtrando ativos):
--   SELECT * FROM users WHERE active = true ORDER BY name ASC
-- Este índice aceleraria a query, mas para tabelas pequenas não é necessário.
-- Descomente quando a tabela crescer (>10.000 registros):
-- CREATE INDEX idx_users_active_name ON users(active, name);

-- =============================================================================
--  COMENTÁRIOS DE DOCUMENTAÇÃO
--  (visíveis com: \d+ users no psql ou em ferramentas como DBeaver)
-- =============================================================================
COMMENT ON TABLE users IS 'Usuários do sistema com suporte a soft delete';
COMMENT ON COLUMN users.password IS 'Hash BCrypt da senha — NUNCA a senha em texto puro';
COMMENT ON COLUMN users.active IS 'Soft delete: false = desativado (não apagado do banco)';
COMMENT ON COLUMN users.created_at IS 'Data de criação — preenchida automaticamente, imutável';
