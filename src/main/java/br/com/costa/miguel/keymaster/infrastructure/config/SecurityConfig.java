package br.com.costa.miguel.keymaster.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Configura toda a segurança HTTP do Keymaster.
 * <p>
 * O Keymaster age como RESOURCE SERVER: ele não faz login, não redireciona
 * para o Keycloak. Ele apenas recebe um JWT já emitido pelo Keycloak e valida
 * se a assinatura é legítima.
 * <p>
 * A validação da assinatura é automática: o Spring busca a chave pública do
 * Keycloak via jwks-uri (configurado no application.properties) e verifica
 * cada token recebido. Você não precisa escrever código para isso.
 */
@Configuration
@EnableWebSecurity

// Permite usar @PreAuthorize("hasRole('admin')") diretamente nos métodos dos controllers.
// Útil para regras mais finas sem poluir o filterChain abaixo.
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * SecurityFilterChain é a "lista de regras da portaria".
     * O Spring avalia as regras de cima para baixo — a primeira que bater, aplica.
     * Por isso endpoints mais específicos devem vir antes dos genéricos.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {

        http
                // ── 1. CSRF ────────────────────────────────────────────────────────────
                // Desabilitado porque APIs REST stateless com JWT não precisam de CSRF.
                // CSRF protege contra ataques em sessões de browser com cookie de sessão.
                // Como usamos JWT no header Authorization, não há sessão para atacar.
                .csrf(AbstractHttpConfigurer::disable)

                // ── 2. SESSÃO ──────────────────────────────────────────────────────────
                // STATELESS = o servidor nunca cria nem usa HttpSession.
                // Cada requisição traz o JWT e é autenticada de forma independente.
                // Isso é obrigatório para APIs REST com token — sem isso o Spring
                // tentaria criar sessão e quebraria o modelo JWT.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // ── 3. REGRAS DE ACESSO ────────────────────────────────────────────────
                .authorizeHttpRequests(auth -> auth

                        // Endpoints públicos — não precisam de token.
                        // Use requestMatchers para listar paths específicos.
                        .requestMatchers(
                                "/actuator/health",     // health check (Kubernetes, load balancer)
                                "/actuator/info",       // informações da app
                                "/v3/api-docs/**",      // Swagger: spec JSON
                                "/swagger-ui/**",       // Swagger: UI
                                "/swagger-ui.html"      // Swagger: redirect
                        ).permitAll()

                        // Endpoints exclusivos para administradores do sistema.
                        // "ROLE_" é prefixado automaticamente pelo Spring quando
                        // você usa hasRole(). Se usar hasAuthority(), precisa do prefixo manual.
                        .requestMatchers("/admin/**").hasRole("admin")

                        // Qualquer outra requisição exige token JWT válido.
                        // "authenticated()" = token presente e com assinatura válida.
                        // Não valida roles aqui — isso fica nos @PreAuthorize dos controllers.
                        .anyRequest().authenticated()
                )

                // ── 4. RESOURCE SERVER (JWT) ───────────────────────────────────────────
                // Ativa o modo resource server: o Spring vai interceptar cada requisição,
                // extrair o header "Authorization: Bearer <token>", validar a assinatura
                // do JWT contra a chave pública do Keycloak, e popular o SecurityContext.
                //
                // A URL do Keycloak (issuer-uri) é lida do application.properties:
                // spring.security.oauth2.resourceserver.jwt.issuer-uri=...
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt ->
                                // Customiza como as roles do JWT viram GrantedAuthority no Spring.
                                // Sem isso, o Spring não sabe onde estão as roles no token Keycloak.
                                jwt.jwtAuthenticationConverter(keycloakJwtAuthenticationConverter())
                        )
                );

        return http.build();
    }

    /**
     * Converte as roles do JWT do Keycloak para o formato que o Spring Security entende.
     * <p>
     * PROBLEMA: O Keycloak coloca as roles em "realm_access.roles" dentro do JWT.
     * O Spring Security por padrão procura em "scope" ou "scp".
     * Resultado: sem esse converter, hasRole("admin") nunca funciona.
     * <p>
     * SOLUÇÃO: Esse converter diz ao Spring onde procurar as roles no token.
     * <p>
     * Estrutura do JWT do Keycloak:
     * {
     * "realm_access": {
     * "roles": ["admin", "user", "offline_access"]
     * }
     * }
     */
    @Bean
    public JwtAuthenticationConverter keycloakJwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || !realmAccess.containsKey("roles")) {
                return List.of();
            }
            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) realmAccess.get("roles");
            return roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .collect(Collectors.toList());
        });
        return converter;
    }
}