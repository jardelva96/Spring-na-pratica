-- =============================================================================
--  V4__add_updated_at_to_users.sql
--  Adiciona coluna updated_at para rastrear quando o registro foi modificado
--
--  Por que nullable?
--  No INSERT inicial, updated_at fica NULL (o registro ainda não foi atualizado).
--  O @PreUpdate no Java preenche automaticamente na primeira atualização.
-- =============================================================================

ALTER TABLE users
    ADD COLUMN updated_at TIMESTAMP;   -- nullable: NULL até a primeira atualização

COMMENT ON COLUMN users.updated_at IS 'Data/hora da última atualização — NULL se nunca foi atualizado';
