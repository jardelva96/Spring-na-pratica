package com.apostila.usersapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

// ═══════════════════════════════════════════════════════════════════════════════
//  POR QUE O SPRING SECURITY ESTÁ NO PROJETO SE NÃO HÁ LOGIN?
// ───────────────────────────────────────────────────────────────────────────────
//  Boa pergunta! Há dois motivos:
//
//  1. BCryptPasswordEncoder:
//     O Spring Security fornece a melhor implementação de hash de senha disponível.
//     Precisamos do BCrypt para fazer hash das senhas ao cadastrar usuários.
//     Sem o Spring Security, teríamos que usar uma biblioteca externa.
//
//  2. Preparação para o futuro (JWT):
//     O próximo módulo implementa autenticação JWT.
//     Ter o Spring Security configurado agora facilita a expansão.
//
//  O PROBLEMA COM O SPRING SECURITY SEM CONFIGURAÇÃO:
//  ─────────────────────────────────────────────────────────────────────────────
//  Ao adicionar spring-boot-starter-security no pom.xml:
//    - O Spring protege TODOS os endpoints por padrão
//    - Retorna HTTP 401 (não autenticado) para todas as requisições
//    - Gera uma senha aleatória no console a cada start
//
//  Sem esta classe de configuração, você não conseguiria nem testar a API!
//  Esta classe sobrescreve o comportamento padrão e deixa tudo público (por ora).
// ═══════════════════════════════════════════════════════════════════════════════

/**
 * CONFIGURAÇÃO DE SEGURANÇA
 * ─────────────────────────────────────────────────────────────────────────────
 * @Configuration:
 *   Indica que esta classe define Beans Spring.
 *   Métodos anotados com @Bean são gerenciados pelo container Spring.
 *   O Spring garante que cada @Bean seja criado apenas uma vez (singleton).
 *
 * @EnableWebSecurity:
 *   Habilita o módulo de segurança web do Spring.
 *   Sem esta anotação, as configurações abaixo seriam ignoradas.
 *
 * ESTADO ATUAL: todos os endpoints são públicos (sem autenticação).
 * Isso é intencional para esta fase — estamos aprendendo a construir a API.
 *
 * PRÓXIMO PASSO — Autenticação JWT:
 *   ┌─────────────────────────────────────────────────────────────────────┐
 *   │  1. POST /api/auth/login → retorna um token JWT                    │
 *   │  2. Requisições protegidas exigem: Authorization: Bearer <token>   │
 *   │  3. O JwtAuthenticationFilter valida o token a cada requisição     │
 *   │  4. Endpoints configurados aqui (públicos vs. protegidos)          │
 *   └─────────────────────────────────────────────────────────────────────┘
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ═══════════════════════════════════════════════════════════════════════════
    //  BEAN 1: PasswordEncoder — hash de senhas com BCrypt
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Registra o BCryptPasswordEncoder como Bean Spring.
     *
     * @Bean:
     *   O Spring chama este método UMA VEZ ao inicializar e armazena o retorno.
     *   Todo componente que declare PasswordEncoder como dependência receberá
     *   esta instância (singleton — o mesmo objeto para toda a aplicação).
     *
     * O UserService declara: private final PasswordEncoder passwordEncoder;
     * O Spring injeta este bean automaticamente no construtor do UserService.
     *
     * ┌─────────────────────────────────────────────────────────────────────┐
     * │  POR QUE BCRYPT?                                                    │
     * │                                                                     │
     * │  MD5 e SHA (EVITAR):                                                │
     * │    - Rápidos demais → fáceis de quebrar com força bruta            │
     * │    - Determinísticos → a mesma senha sempre gera o mesmo hash      │
     * │    - Rainbow tables funcionam (tabelas pré-calculadas de hashes)   │
     * │                                                                     │
     * │  BCrypt (USAR):                                                     │
     * │    ✅ Lento intencionalmente (2^12 iterações por padrão)           │
     * │    ✅ Salt automático e único a cada hash (sem rainbow tables)      │
     * │    ✅ Projetado especificamente para senhas (diferente de SHA)      │
     * │    ✅ Fator de custo aumenta com hardware mais rápido              │
     * └─────────────────────────────────────────────────────────────────────┘
     *
     * FATOR DE CUSTO:
     *   new BCryptPasswordEncoder()    → fator 10 (padrão)
     *   new BCryptPasswordEncoder(12)  → fator 12 (mais seguro, mais lento)
     *   new BCryptPasswordEncoder(4)   → fator 4  (mais rápido para testes)
     *
     *   Quanto maior o fator, mais iterações, mais lento para um atacante.
     *   O custo de verificação também sobe — não exagere!
     *   Fator 10-12 é o equilíbrio recomendado para produção.
     *
     * COMO USAR:
     *   // Ao criar usuário — gera hash único:
     *   String hash = passwordEncoder.encode("MinhaSenh@123");
     *   // hash = "$2a$10$xLq9f..." (diferente a cada chamada!)
     *
     *   // Ao verificar login — compara sem descriptografar:
     *   boolean correto = passwordEncoder.matches("MinhaSenh@123", hash);
     *   // → true (senha correta)
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
        // Para aumentar segurança em produção:
        // return new BCryptPasswordEncoder(12);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  BEAN 2: SecurityFilterChain — pipeline de segurança HTTP
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Define as regras de segurança para as requisições HTTP.
     *
     * SecurityFilterChain = série de filtros aplicados a cada requisição:
     * Requisição → [CorsFilter] → [CsrfFilter] → [AuthFilter] → Controller
     *
     * O parâmetro HttpSecurity é fornecido pelo Spring Security
     * e permite configurar o pipeline de forma fluente (method chaining).
     *
     * CSRF (Cross-Site Request Forgery):
     * ─────────────────────────────────────────────────────────────────────────
     * CSRF é um ataque onde um site malicioso força o navegador do usuário
     * a fazer requisições não intencionais ao nosso servidor.
     *
     * Exemplo de ataque CSRF:
     *   1. Usuário loga no banco e o banco salva um cookie de sessão
     *   2. Usuário visita site malicioso em outra aba
     *   3. Site malicioso faz: POST banco.com/transferir?valor=1000&destino=hacker
     *   4. O navegador envia o cookie automaticamente
     *   5. O banco executa a transferência sem que o usuário saiba!
     *
     * Por que desabilitamos CSRF?
     *   APIs REST com tokens JWT não usam cookies de sessão.
     *   Sem cookies, não há ataque CSRF possível.
     *   CSRF só é necessário em aplicações web tradicionais (com sessão + cookies).
     *
     * AbstractHttpConfigurer::disable é uma method reference para csrf.disable()
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // ── CSRF: desabilitar para APIs REST ──────────────────────────────
            .csrf(AbstractHttpConfigurer::disable)
            // Equivale a: .csrf(csrf -> csrf.disable())

            // ── AUTORIZAÇÃO: liberar todos os endpoints por enquanto ───────────
            .authorizeHttpRequests(auth ->
                auth.anyRequest().permitAll()
                // anyRequest() → qualquer URL
                // permitAll()  → sem autenticação necessária
                //
                // TODO: quando implementar JWT, ficará assim:
                // auth
                //   .requestMatchers(HttpMethod.POST, "/api/users").permitAll()
                //   .requestMatchers("/api/auth/**").permitAll()
                //   .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                //   .requestMatchers("/api/admin/**").hasRole("ADMIN")
                //   .anyRequest().authenticated()
            );

        return http.build();

        // NOTA: não adicionamos .sessionManagement() aqui.
        // Quando implementar JWT, adicionar:
        // .sessionManagement(session ->
        //     session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        // Isso impede que o Spring crie sessões HTTP (JWT é stateless).
    }
}
