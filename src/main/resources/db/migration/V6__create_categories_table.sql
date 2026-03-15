-- =============================================================================
--  V6__create_categories_table.sql
--  ARQUIVO DE EXERCÍCIO — Capítulo 6, Exercício 6.1
--
--  Este arquivo é a SOLUÇÃO do exercício 6.1.
--  Antes de olhar, tente criar do zero com base no enunciado em:
--  docs/exercises/EXERCISES.md
-- =============================================================================

CREATE TABLE categories (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(80)  NOT NULL UNIQUE,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_categories_name ON categories(name);

COMMENT ON TABLE categories IS 'Categorias para classificação de usuários';

-- Seed: insere categorias padrão (exercício 6.3)
INSERT INTO categories (name) VALUES
    ('Tecnologia'),
    ('Negócios'),
    ('Ciência');
