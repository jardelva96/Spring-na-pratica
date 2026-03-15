package com.apostila.usersapi.service;

import com.apostila.usersapi.dto.ChangePasswordRequest;
import com.apostila.usersapi.dto.UpdateUserRequest;
import com.apostila.usersapi.dto.UserCreateRequest;
import com.apostila.usersapi.dto.UserResponse;
import com.apostila.usersapi.entity.User;
import com.apostila.usersapi.exception.EmailAlreadyExistsException;
import com.apostila.usersapi.exception.UserNotFoundException;
import com.apostila.usersapi.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// ═══════════════════════════════════════════════════════════════════════════════
//  A CAMADA DE SERVIÇO — ONDE MORA A INTELIGÊNCIA DO SISTEMA
// ───────────────────────────────────────────────────────────────────────────────
//  A arquitetura em camadas divide responsabilidades:
//
//  ┌─────────────────────────────────────────────────────────────────────────┐
//  │  Cliente (Postman/Browser)                                              │
//  │       ↕ JSON (HTTP)                                                     │
//  │  Controller → só conhece HTTP (verbos, status codes, rotas)             │
//  │       ↕ DTOs (Java)                                                     │
//  │  Service → conhece as REGRAS DE NEGÓCIO (aqui!)                        │
//  │       ↕ Entidades (Java)                                                │
//  │  Repository → só conhece o banco de dados (SQL)                        │
//  │       ↕ SQL                                                             │
//  │  PostgreSQL                                                             │
//  └─────────────────────────────────────────────────────────────────────────┘
//
//  O Service é o cérebro. Ele:
//    ✅ Aplica regras de negócio ("email deve ser único", "senha atual correta")
//    ✅ Orquestra chamadas ao Repository (e potencialmente a outros serviços)
//    ✅ Converte entidades em DTOs (User → UserResponse)
//    ✅ Gerencia transações (@Transactional)
//    ✅ Lança exceções de negócio (UserNotFoundException, etc.)
//
//  O que NÃO é responsabilidade do Service:
//    ❌ Saber o código HTTP de resposta (isso é do Controller)
//    ❌ Escrever SQL (isso é do Repository)
//    ❌ Serializar JSON (isso é do Jackson/Controller)
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * SERVIÇO DE USUÁRIOS
 * ─────────────────────────────────────────────────────────────────────────────
 * @Service = @Component especializado para camada de serviço.
 * Funcionalmente equivalente a @Component, mas comunica claramente a intenção:
 * "esta classe contém lógica de negócio".
 *
 * SOBRE INJEÇÃO DE DEPENDÊNCIA:
 * Usamos injeção via CONSTRUTOR (não @Autowired em campo).
 *
 * Comparação:
 *
 *   ❌ Campo (evitar):              ✅ Construtor (preferir):
 *   @Autowired                     public UserService(
 *   private UserRepository repo;       UserRepository repo,
 *                                      PasswordEncoder encoder) {
 *                                    this.repo    = repo;
 *                                    this.encoder = encoder;
 *                                  }
 *
 * Vantagens do construtor:
 *   1. Campos podem ser "final" (imutáveis — mais seguro)
 *   2. Testes ficam simples: new UserService(mockRepo, mockEncoder)
 *   3. Dependências obrigatórias são explícitas
 *   4. Ciclos de dependência são detectados na inicialização
 *   5. Não precisa de @Autowired (Spring injeta automaticamente se há um construtor)
 */
@Service
public class UserService {

    // SLF4J Logger — a forma profissional de registrar eventos
    // Nunca use System.out.println() em produção!
    //
    // Níveis de log (do menos ao mais grave):
    //   TRACE → detalhe máximo (raramente usado)
    //   DEBUG → informações de desenvolvimento
    //   INFO  → eventos normais importantes
    //   WARN  → situações inesperadas mas recuperáveis
    //   ERROR → erros que precisam de atenção
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    // final = o campo nunca pode ser reatribuído após o construtor
    // Isso garante imutabilidade — o Service sempre usa os mesmos objetos
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * O Spring detecta este construtor e injeta os beans automaticamente.
     * Não precisa de @Autowired quando há apenas um construtor.
     * O Spring procura beans do tipo UserRepository e PasswordEncoder
     * e os passa aqui quando cria o UserService.
     */
    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  CREATE — Criar novo usuário
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Cria um novo usuário no sistema.
     *
     * FLUXO:
     *   1. Verificar se email já existe (regra de negócio)
     *   2. Criar entidade User a partir do DTO
     *   3. Fazer hash da senha com BCrypt
     *   4. Salvar no banco
     *   5. Retornar UserResponse (sem a senha!)
     *
     * @Transactional — MUITO IMPORTANTE!
     * ─────────────────────────────────────────────────────────────────────────
     * Uma transação é um conjunto de operações que devem acontecer TODAS ou NENHUMA.
     *
     * Analogia: transferência bancária.
     *   1. Débita R$100 da conta A
     *   2. Credita R$100 na conta B
     *   Se o passo 2 falhar, o passo 1 deve ser REVERTIDO (rollback).
     *   Se não tivesse transação, a conta A perderia R$100 sem que B recebesse!
     *
     * Com @Transactional:
     *   - Se qualquer Exception não verificada (RuntimeException) ocorrer → rollback
     *   - Se tudo der certo → commit ao final do método
     *   - O Spring gerencia isso automaticamente
     *
     * Sem @Transactional:
     *   Cada chamada ao repository é uma transação separada.
     *   Se o existsByEmail() passar mas o save() falhar, nada é revertido.
     */
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        log.debug("Iniciando criação de usuário com email: {}", request.getEmail());

        // ── REGRA DE NEGÓCIO: email único no sistema ──────────────────────────
        // Verificamos ANTES de tentar inserir.
        // Se não verificássemos, o banco lançaria DataIntegrityViolationException
        // (erro técnico, difícil de apresentar bem ao cliente).
        // Com essa verificação, lançamos EmailAlreadyExistsException
        // (capturada pelo GlobalExceptionHandler → HTTP 409 com mensagem clara).
        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Tentativa de criar usuário com email duplicado: {}", request.getEmail());
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        // ── MONTAR A ENTIDADE ─────────────────────────────────────────────────
        // Nunca receba User (entidade) diretamente do Controller!
        // A entidade tem campos internos (id, createdAt, active) que o cliente
        // não deve poder definir. O DTO limita exatamente o que o cliente pode enviar.
        User user = new User();
        user.setName(request.getName());

        // Normaliza o email: lowercase + sem espaços nas bordas
        // "Joao@EMAIL.com " → "joao@email.com"
        // Isso evita duplicatas por diferença de case ou espaço acidental
        user.setEmail(request.getEmail().toLowerCase().trim());

        user.setPhone(request.getPhone()); // pode ser null — o setter aceita

        // ── HASH DA SENHA ─────────────────────────────────────────────────────
        // encode() aplica BCrypt:
        //   1. Gera um salt aleatório (sequência única)
        //   2. Combina salt + senha
        //   3. Aplica o algoritmo 2^12 vezes (fator de custo padrão)
        //   4. Retorna: "$2a$12$[salt][hash]" (~60 caracteres)
        //
        // Por que o hash é diferente toda vez para a mesma senha?
        //   Porque o salt é gerado aleatoriamente!
        //   Isso impede "rainbow table attacks" (tabelas pré-calculadas de hashes).
        //
        // NUNCA salve "request.getPassword()" diretamente!
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // active = true (default na entidade) — não precisa setar explicitamente
        // role = "USER" (default na entidade) — não precisa setar explicitamente

        // O @PrePersist em User.onCreate() vai preencher createdAt antes do INSERT
        User saved = userRepository.save(user);

        log.info("Usuário criado: id={}, email={}", saved.getId(), saved.getEmail());

        // Converte para UserResponse (sem a senha!) antes de retornar
        return toResponse(saved);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  READ — Consultas
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Lista todos os usuários ativos, ordenados por nome.
     *
     * @Transactional(readOnly = true):
     * ─────────────────────────────────────────────────────────────────────────
     * Diz ao Spring/banco que esta transação só vai LER dados.
     *
     * Benefícios:
     *   - Banco pode usar modo snapshot (leitura sem lock de escrita)
     *   - Hibernate desabilita o "dirty checking" (não verifica se entidades mudaram)
     *   - Mais performático para operações de leitura
     *
     * REGRA: sempre use readOnly = true em métodos que apenas leem.
     *        Use @Transactional (sem readOnly) em métodos que escrevem.
     *
     * STREAMS em Java — o que é esse .stream().map().toList()?
     * ─────────────────────────────────────────────────────────────────────────
     * Stream é uma forma funcional de processar coleções.
     * É como uma linha de montagem:
     *
     *   [User1, User2, User3]    → lista de entidades
     *     .stream()              → "abre o fluxo" para processar
     *     .map(this::toResponse) → transforma cada User em UserResponse
     *     .toList()              → coleta o resultado em uma List
     *
     * Equivalente imperativo (mais verboso):
     *   List<UserResponse> resultado = new ArrayList<>();
     *   for (User user : usuarios) {
     *       resultado.add(toResponse(user));
     *   }
     *   return resultado;
     *
     * this::toResponse é uma "method reference" — forma curta de: user -> this.toResponse(user)
     */
    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        log.debug("Buscando todos os usuários ativos");

        return userRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList(); // Java 16+ — cria lista imutável
    }

    /**
     * Busca um usuário específico pelo ID.
     *
     * orElseThrow():
     * ─────────────────────────────────────────────────────────────────────────
     * findById() retorna Optional<User> — pode ter ou não ter um valor.
     * orElseThrow() diz: "se não tiver, lança esta exceção".
     *
     * Alternativas (para entender o Optional):
     *   .orElse(null)          → retorna null se não existir (evitar!)
     *   .orElse(new User())    → retorna um User vazio (evitar!)
     *   .isPresent()           → verifica se tem valor (verboso)
     *   .orElseThrow(...)      → lança exceção se não tiver ← PREFERIDO
     *
     * A UserNotFoundException é capturada pelo GlobalExceptionHandler
     * e transformada em HTTP 404 com mensagem clara.
     */
    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        log.debug("Buscando usuário por id={}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        // A lambda () -> ... é avaliada apenas se o Optional estiver vazio.
        // Ou seja, o objeto UserNotFoundException só é criado se necessário.

        return toResponse(user);
    }

    /**
     * Busca usuários ativos pelo nome (busca parcial, case-insensitive).
     *
     * Exemplos:
     *   searchByName("silva") → encontra "João Silva", "Carlos da Silva", "Silvana"
     *   searchByName("JOÃO")  → encontra "João" (ignora maiúsculas)
     *   searchByName("")      → retorna todos os ativos (mesma lógica de findAll)
     *
     * Se o nome for em branco, delegamos ao findAll() para não retornar
     * uma lista vazia desnecessariamente.
     */
    @Transactional(readOnly = true)
    public List<UserResponse> searchByName(String name) {
        log.debug("Buscando usuários por nome: '{}'", name);

        if (name == null || name.isBlank()) {
            // Se não informou nome, retorna todos os ativos
            return findAll();
        }

        return userRepository.findByNameContainingIgnoreCaseAndActiveTrue(name)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  UPDATE — Atualizar dados do usuário
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Atualiza nome, email e telefone de um usuário.
     *
     * POR QUE VERIFICAÇÃO DE EMAIL É MAIS COMPLEXA AQUI?
     * ─────────────────────────────────────────────────────────────────────────
     * Não podemos simplesmente verificar "o email já existe?".
     * O usuário pode estar atualizando outros campos mantendo o mesmo email.
     *
     * Cenário problemático sem a verificação correta:
     *   Usuário id=5 tem email "joao@email.com"
     *   Ele tenta atualizar o NOME para "João Santos" (mesmo email)
     *   existsByEmail("joao@email.com") → true → bloquearia erroneamente!
     *
     * Solução: verificar se o email pertence a OUTRO usuário (não ao próprio).
     *
     * DIRTY CHECKING — como o Hibernate detecta mudanças:
     * ─────────────────────────────────────────────────────────────────────────
     * Quando você carrega uma entidade dentro de uma @Transactional,
     * o Hibernate tira um "snapshot" do estado original.
     * Ao final da transação, compara o estado atual com o original.
     * Se mudou, gera automaticamente o UPDATE (mesmo sem chamar save()!).
     *
     * Mas chamamos save() explicitamente para deixar o código mais claro.
     * Em equipes grandes, código explícito é sempre melhor que "magia".
     */
    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        log.debug("Atualizando usuário id={}", id);

        // Busca o usuário — lança UserNotFoundException se não existir
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        // Normaliza o novo email para comparação justa
        String novoEmail = request.getEmail().toLowerCase().trim();

        // Verifica conflito de email APENAS se o email está mudando
        boolean emailMudando = !user.getEmail().equals(novoEmail);
        if (emailMudando && userRepository.existsByEmail(novoEmail)) {
            throw new EmailAlreadyExistsException(novoEmail);
        }

        // Atualiza apenas os campos que podem ser alterados
        user.setName(request.getName());
        user.setEmail(novoEmail);
        user.setPhone(request.getPhone());
        // O @PreUpdate em User.onUpdate() vai preencher updatedAt antes do UPDATE

        // save() → detecta que o user já tem ID → faz UPDATE (não INSERT)
        User atualizado = userRepository.save(user);
        log.info("Usuário atualizado: id={}", atualizado.getId());

        return toResponse(atualizado);
    }

    /**
     * Altera a senha de um usuário.
     *
     * FLUXO DE SEGURANÇA:
     * ─────────────────────────────────────────────────────────────────────────
     *   1. Busca o usuário (se não existir → 404)
     *   2. Verifica a senha ATUAL (se incorreta → IllegalArgumentException)
     *   3. Verifica se nova senha == confirmação (se diferente → IllegalArgumentException)
     *   4. Faz hash da nova senha e salva
     *
     * passwordEncoder.matches():
     *   Nunca "descriptografa" o hash — isso é impossível!
     *   Em vez disso, aplica o mesmo algoritmo na senha digitada e
     *   compara os hashes. Se forem iguais, a senha está correta.
     *
     * Por que IllegalArgumentException aqui?
     *   São erros de entrada inválida que deveríamos capturar no handler.
     *   Em um projeto real, crie exceções específicas:
     *     InvalidPasswordException, PasswordMismatchException.
     *   Usamos IllegalArgumentException aqui para simplificar.
     */
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request) {
        log.debug("Alterando senha do usuário id={}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        // Verifica se a senha ATUAL está correta
        // matches(senhaDigitada, hashNoBANCO) → compara sem descriptografar
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            // ATENÇÃO: mensagem vaga intencionalmente!
            // Não diga "senha atual incorreta" — um atacante saberia que o email existe.
            // Diga apenas que a operação falhou.
            throw new IllegalArgumentException("Senha atual incorreta");
        }

        // Verifica se nova senha e confirmação batem
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException(
                    "Nova senha e confirmação não coincidem"
            );
        }

        // Faz hash da nova senha e salva
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        // O @PreUpdate vai atualizar updatedAt automaticamente
        userRepository.save(user);

        log.info("Senha alterada com sucesso para o usuário id={}", id);
        // Não retornamos a entidade — a operação de troca de senha
        // não precisa devolver dados ao cliente. HTTP 204 No Content.
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  DELETE (SOFT) — Desativar usuário
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Desativa um usuário (soft delete — não apaga do banco).
     *
     * IDEMPOTÊNCIA:
     * ─────────────────────────────────────────────────────────────────────────
     * Uma operação idempotente pode ser chamada múltiplas vezes com o mesmo
     * resultado. Desativar um usuário já inativo não deve gerar erro.
     *
     * Analogia: pressionar o botão de fechar a janela quando ela já está fechada.
     * Não gera erro — simplesmente não faz nada.
     *
     * Isso é importante para clientes que podem reenviar requisições
     * (retry logic em caso de falha de rede).
     */
    @Transactional
    public void deactivate(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        // Se já está inativo, apenas loga e retorna (operação idempotente)
        if (Boolean.FALSE.equals(user.getActive())) {
            log.warn("Usuário id={} já estava inativo — nenhuma ação necessária", id);
            return; // encerra o método sem fazer nada
        }

        user.setActive(false);
        // Não alteramos updatedAt explicitamente — o @PreUpdate cuida disso
        userRepository.save(user);
        log.info("Usuário desativado: id={}", id);
    }

    /**
     * Reativa um usuário previamente desativado.
     * Útil para casos de desativação acidental.
     */
    @Transactional
    public UserResponse reactivate(Long id) {
        log.debug("Reativando usuário id={}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        user.setActive(true);
        User reativado = userRepository.save(user);
        log.info("Usuário reativado: id={}", id);

        return toResponse(reativado);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  MÉTODO PRIVADO DE CONVERSÃO — Entidade → DTO
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Converte User (entidade) → UserResponse (DTO de resposta).
     *
     * É PRIVADO — apenas o próprio Service chama este método.
     * É chamado em todo método que precisa retornar dados ao Controller.
     *
     * POR QUE CONVERTER E NÃO RETORNAR A ENTIDADE DIRETAMENTE?
     * ─────────────────────────────────────────────────────────────────────────
     * 1. SEGURANÇA: a entidade tem o campo password (hash BCrypt).
     *    Se retornássemos a entidade, a senha apareceria no JSON de resposta!
     *    (Poderíamos usar @JsonIgnore na entidade, mas separação é mais limpa.)
     *
     * 2. CONTROLE DE CONTRATO: você decide exatamente o que expõe na API.
     *    Amanhã, se adicionar um campo "cpf" na entidade, ele não aparecerá
     *    automaticamente na API — você controla quando e o que adicionar ao DTO.
     *
     * 3. DESACOPLAMENTO: mudanças na entidade não quebram a API.
     *    Renomeie um campo interno? Apenas atualiza o getter neste método.
     *    Os clientes da API não percebem a mudança interna.
     *
     * Em projetos maiores, essa conversão é feita por uma biblioteca chamada
     * MapStruct, que gera o código de mapeamento automaticamente.
     * Aqui fazemos manualmente para entender o que acontece!
     */
    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getActive()
                // Note: user.getPassword() NÃO é passado — senha nunca vai ao cliente!
        );
    }
}
