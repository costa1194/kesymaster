package br.com.costa.miguel.keymaster.entrypoints.rest;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Controller de diagnóstico — Sprint 0.
 * <p>
 * Objetivo: validar que toda a cadeia de autenticação está funcionando:
 * 1. Token JWT chega no header Authorization
 * 2. Spring valida a assinatura contra o Keycloak
 * 3. Claims e roles são extraídos corretamente
 * 4. SecurityContext está populado
 * <p>
 * Este controller NÃO vai existir em produção. Ele será removido ao final da Sprint 0
 * após os testes confirmarem que a autenticação está correta.
 */
@Slf4j
@RestController
@RequestMapping("/api/test")
public class TestController {

    /**
     * Endpoint básico — confirma que o token é válido e retorna o nome do usuário.
     * GET /api/test
     */
    @GetMapping
    public ResponseEntity<String> test(Authentication authentication) {
        log.info("GET para checar autenticação - username={}", authentication.getName());
        return ResponseEntity.ok("Usuário autenticado: " + authentication.getName());
    }

    /**
     * Endpoint de diagnóstico completo — expõe todos os claims do JWT.
     * Útil para confirmar que realm_access.roles está chegando corretamente.
     * GET /api/test/claims
     */
    @GetMapping("/claims")
    public ResponseEntity<Map<String, Object>> claims(Authentication authentication) {
        log.info("GET para inspecionar claims do token - username={}", authentication.getName());
        // O principal do resource server é sempre um Jwt quando configurado corretamente
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            return ResponseEntity.ok(jwt.getClaims());
        }
        return ResponseEntity.ok(Map.of("principal", Objects.requireNonNull(authentication.getPrincipal()).toString()));
    }

    /**
     * Endpoint de diagnóstico de roles — confirma que o converter está mapeando corretamente.
     * Deve retornar ["ROLE_admin", "ROLE_user"] para o usuário admin do realm.
     * GET /api/test/roles
     */
    @GetMapping("/roles")
    public ResponseEntity<Map<String, Object>> roles(Authentication authentication) {
        log.info("GET para inspecionar roles do usuário - username={}", authentication.getName());
        var roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "username", authentication.getName(),
                "roles", roles
        ));
    }
}
