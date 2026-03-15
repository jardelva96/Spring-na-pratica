package com.apostila.usersapi.repository;

import com.apostila.usersapi.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

// ═══════════════════════════════════════════════════════════════════════════════
//  O QUE É UM REPOSITORY? (conceito fundamental)
// ───────────────────────────────────────────────────────────────────────────────
//  Repository é o padrão de design que isola o acesso ao banco de dados.
//
//  Analogia: pense no Repository como um "depósito" onde seus dados ficam.
//  O Service pede ao Repository: "me dê o usuário de ID 5", "salve este usuário",
//  "delete aquele usuário" — sem saber COMO isso é feito internamente.
//
//  BENEFÍCIOS:
//    ✅ Código de banco centralizado em um lugar
//    ✅ Service não conhece SQL — facilita trocar o banco (ex: MySQL → PostgreSQL)
//    ✅ Fácil de mockar em testes (substitui o banco por um fake)
//    ✅ Consultas testáveis de forma isolada
//
//  COMO O SPRING DATA JPA FUNCIONA:
//    Você declara a interface, o Spring gera a implementação automaticamente!
//    Você escreve: Optional<User> findByEmail(String email);
//    O Spring gera: SELECT * FROM users WHERE email = ?
//
//    Isso é o "Spring Magic" — código que funciona sem você escrever a implementação.
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * REPOSITÓRIO DE USUÁRIOS
 * ─────────────────────────────────────────────────────────────────────────────
 * Esta interface estende JpaRepository, que já oferece dezenas de métodos
 * prontos para operações CRUD. Você só precisa adicionar métodos extras
 * para consultas específicas do seu negócio.
 *
 * JpaRepository<User, Long>:
 *   User → o tipo da entidade que este repositório gerencia
 *   Long → o tipo do campo @Id da entidade User
 *
 * ┌─────────────────────────────────────────────────────────────────────────┐
 * │  MÉTODOS GRATUITOS (herdados do JpaRepository):                         │
 * │                                                                         │
 * │  save(user)              → INSERT ou UPDATE (auto-detecta pelo ID)      │
 * │  findById(id)            → SELECT WHERE id = ? → retorna Optional<User> │
 * │  findAll()               → SELECT * FROM users (todos, sem filtro)      │
 * │  findAll(Pageable)       → SELECT * com paginação e ordenação           │
 * │  existsById(id)          → SELECT COUNT(*) > 0 WHERE id = ?            │
 * │  deleteById(id)          → DELETE WHERE id = ?                          │
 * │  count()                 → SELECT COUNT(*)                              │
 * │  saveAll(List<User>)     → INSERT em lote (mais eficiente que um a um)  │
 * └─────────────────────────────────────────────────────────────────────────┘
 *
 * COMO CRIAR QUERY METHODS (o "Spring Magic"):
 *   O Spring gera SQL automaticamente a partir do nome do método!
 *   Padrão: find[By][Campo][Condição]And[OutroCampo]...
 *
 *   Exemplos:
 *     findByEmail           → WHERE email = ?
 *     findByNameAndActive   → WHERE name = ? AND active = ?
 *     findByActiveTrue      → WHERE active = true
 *     findByNameContaining  → WHERE name LIKE '%?%'
 *     existsByEmail         → SELECT COUNT(*) > 0 WHERE email = ?
 *     countByRole           → SELECT COUNT(*) WHERE role = ?
 */
@Repository
// @Repository:
//   1. Marca como componente Spring (o @ComponentScan detecta e registra)
//   2. Habilita tradução de exceções do banco → exceções Spring
//      (ex: DataIntegrityViolationException em vez de PSQLException)
//   3. É uma boa prática documentar a intenção (mesmo que funcione sem ela)
public interface UserRepository extends JpaRepository<User, Long> {

    // ─── CONSULTAS POR CAMPO SIMPLES ─────────────────────────────────────────

    /**
     * Busca usuário pelo email.
     *
     * SQL GERADO AUTOMATICAMENTE:
     *   SELECT u.* FROM users u WHERE u.email = ?
     *
     * Por que retornar Optional<User> e não User?
     *   Optional = "pode ou não ter um valor".
     *   Se retornássemos User direto e o email não existisse, teríamos null.
     *   null é perigoso — pode causar NullPointerException sem aviso.
     *
     *   Com Optional, o chamador É OBRIGADO a lidar com o caso de ausência:
     *     userRepository.findByEmail(email).orElseThrow(...)
     *     userRepository.findByEmail(email).isPresent()
     *     userRepository.findByEmail(email).ifPresent(u -> ...)
     *
     * Uso no Service:
     *   User user = userRepository.findByEmail(email)
     *       .orElseThrow(() -> new UserNotFoundException(0L));
     */
    Optional<User> findByEmail(String email);

    /**
     * Verifica se existe usuário com o email informado.
     *
     * SQL GERADO:
     *   SELECT COUNT(u.id) > 0 FROM users u WHERE u.email = ?
     *
     * Mais eficiente que findByEmail() para verificação de existência:
     *   findByEmail → carrega o objeto COMPLETO do banco (todos os campos)
     *   existsByEmail → só verifica se existe (uma flag boolean)
     *
     * Use quando você só precisa saber "existe?" e não precisa dos dados.
     * No Service de criação: verificamos existência ANTES de tentar inserir.
     */
    boolean existsByEmail(String email);

    // ─── CONSULTAS COM MÚLTIPLAS CONDIÇÕES ───────────────────────────────────

    /**
     * Lista usuários ativos ordenados por nome.
     *
     * SQL GERADO:
     *   SELECT u.* FROM users u
     *   WHERE u.active = true
     *   ORDER BY u.name ASC
     *
     * Partes do nome que o Spring reconhece:
     *   findBy        → SELECT ... WHERE
     *   ActiveTrue    → active = true  (False seria active = false)
     *   OrderBy       → ORDER BY
     *   Name          → coluna name
     *   Asc           → ASC (crescente) — Desc seria DESC
     *
     * Esta é a consulta principal da API: GET /api/users
     */
    List<User> findByActiveTrueOrderByNameAsc();

    /**
     * Busca usuários ativos pelo nome (busca parcial, sem diferenciar maiúsculas).
     *
     * SQL GERADO:
     *   SELECT u.* FROM users u
     *   WHERE LOWER(u.name) LIKE LOWER('%?%')
     *   AND u.active = true
     *
     * Partes do nome:
     *   Containing  → LIKE '%valor%' (busca se CONTÉM o texto)
     *   IgnoreCase  → ignora maiúsculas/minúsculas na comparação
     *   AndActiveTrue → AND active = true
     *
     * Exemplo: buscarByName("silva") encontra "João Silva", "Ana Silvana", "Carlos da Silva"
     *
     * Usado pelo endpoint: GET /api/users/search?name=silva
     */
    List<User> findByNameContainingIgnoreCaseAndActiveTrue(String name);

    // ─── JPQL — quando o Query Method fica complicado demais ─────────────────

    /**
     * Busca usuário ativo pelo email usando JPQL.
     *
     * JPQL vs SQL:
     *   SQL   usa tabelas e colunas:  SELECT * FROM users WHERE email = ?
     *   JPQL  usa classes e campos:   SELECT u FROM User u WHERE u.email = :email
     *
     * JPQL é "orientado a objetos" — você fala a linguagem do Java, não do banco.
     * Vantagem: portável entre bancos diferentes (MySQL, PostgreSQL, H2...)
     * Desvantagem: algumas funções específicas do banco não são suportadas
     *
     * @Query("SELECT u FROM User u WHERE u.email = :email AND u.active = true")
     *         ↑              ↑     ↑      ↑                   ↑
     *         JPQL          entidade alias  campo Java         campo Java
     *
     * :email → parâmetro nomeado, ligado ao @Param("email") abaixo
     */
    @Query("SELECT u FROM User u WHERE u.email = :email AND u.active = true")
    Optional<User> findActiveByEmail(@Param("email") String email);

    // ─── NATIVE QUERY — SQL puro quando necessário ───────────────────────────

    /**
     * Conta usuários ativos por perfil usando SQL nativo.
     *
     * nativeQuery = true → passa o SQL diretamente para o banco, sem tradução JPQL.
     *
     * Quando usar native query:
     *   ✅ Funções específicas do banco (ex: regexp, full-text search)
     *   ✅ Queries muito complexas (CTEs, window functions)
     *   ✅ Performance crítica (SQL manual pode ser mais eficiente)
     *
     * Quando NÃO usar:
     *   ❌ Consultas simples (use Query Methods)
     *   ❌ Quando portabilidade de banco importa
     *
     * Exemplo de uso: quantos ADMINs ativos existem?
     *   long admins = userRepository.countActiveByRole("ADMIN");
     */
    @Query(
        value = "SELECT COUNT(*) FROM users WHERE role = :role AND active = true",
        nativeQuery = true
    )
    long countActiveByRole(@Param("role") String role);

    // ─── PAGINAÇÃO — para listar grandes quantidades de dados ────────────────

    /**
     * Lista usuários ativos com PAGINAÇÃO e ORDENAÇÃO.
     *
     * Pageable = objeto que contém:
     *   - Número da página (0 = primeira)
     *   - Tamanho da página (quantos por página)
     *   - Ordenação (por qual campo, crescente ou decrescente)
     *
     * Page<User> = resultado paginado que contém:
     *   - List<User> content → os usuários da página atual
     *   - long totalElements → total de registros (todas as páginas)
     *   - int totalPages → número total de páginas
     *   - boolean hasNext → tem próxima página?
     *   - boolean hasPrevious → tem página anterior?
     *
     * COMO USAR NO SERVICE:
     *   Pageable pageable = PageRequest.of(0, 10, Sort.by("name").ascending());
     *   Page<User> page = userRepository.findByActiveTrue(pageable);
     *   List<User> usuarios = page.getContent();
     *   long total = page.getTotalElements();
     *
     * COMO O CLIENTE CHAMA:
     *   GET /api/users?page=0&size=10&sort=name,asc
     *
     * Paginação é essencial quando a tabela tem muitos registros!
     * Retornar 100.000 usuários de uma vez destruiria o servidor.
     */
    Page<User> findByActiveTrue(Pageable pageable);

    // ─── @Modifying — para UPDATE/DELETE direto pelo Repository ──────────────

    /**
     * Atualiza diretamente o campo "active" no banco sem carregar a entidade.
     *
     * Por que usar @Modifying?
     *   Normalmente fazemos: buscar → modificar → salvar (3 operações).
     *   Com @Modifying, fazemos apenas: UPDATE direto (1 operação).
     *   É mais eficiente para soft deletes em massa.
     *
     * @Modifying → informa ao Spring que esta query modifica dados
     * @Transactional → necessário para queries @Modifying (DML precisa de transação)
     *
     * Retorna int = número de registros afetados pelo UPDATE.
     *
     * ATENÇÃO: queries @Modifying pulam o cache de primeiro nível do Hibernate.
     * Se você buscou o usuário antes de chamar este método, a entidade em memória
     * ficará desatualizada. Use com cuidado!
     *
     * Uso típico: desativar todos os usuários com determinado role de uma vez.
     */
    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.active = :active WHERE u.id = :id")
    int updateActiveStatus(@Param("id") Long id, @Param("active") Boolean active);
}
