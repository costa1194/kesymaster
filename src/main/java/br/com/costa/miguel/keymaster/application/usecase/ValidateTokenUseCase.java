package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.TenantNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Validação de token com contexto de tenant — Sprint 2.
 *
 * Evolução da Sprint 1: além de validar o JWT, agora:
 *   1. Busca ou cria o usuário local pelo keycloakId
 *   2. Valida que o tenant existe no banco
 *   3. Busca ou cria o vínculo user-tenant com role padrão ["user"]
 *   4. Retorna roles globais (Keycloak) + roles do tenant
 */
@Component
@RequiredArgsConstructor
public class ValidateTokenUseCase {

    private static final List<String> DEFAULT_TENANT_ROLES = List.of("user");

    private final JwtDecoder jwtDecoder;
    private final UserDataProvider userDataProvider;
    private final TenantDataProvider tenantDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;

    /**
     * @param rawToken   token JWT bruto (sem o prefixo "Bearer ")
     * @param tenantName nome do tenant vindo do header X-Tenant-ID
     */
    public TokenValidationDomain execute(String rawToken, String tenantName) {
        Jwt jwt = jwtDecoder.decode(rawToken);

        String keycloakId = jwt.getSubject();
        List<String> realmRoles = extractRealmRoles(jwt);

        // Tenant precisa existir — não cria automaticamente
        TenantDomain tenant = tenantDataProvider.findByName(tenantName)
                .orElseThrow(() -> new TenantNotFoundException(tenantName));

        // Busca ou cria o usuário local
        UserDomain user = userDataProvider.findByKeycloakId(keycloakId)
                .orElseGet(() -> createUserFromJwt(jwt));

        // Busca ou cria o vínculo user-tenant
        Optional<UserTenantDomain> existingLink =
                userTenantDataProvider.findByUserIdAndTenantId(user.getId(), tenant.getId());

        UserTenantDomain tenantLink = existingLink
                .orElseGet(() -> userTenantDataProvider.save(
                        user.getId(), tenant.getId(), DEFAULT_TENANT_ROLES));

        return TokenValidationDomain.builder()
                .valid(true)
                .subject(keycloakId)
                .username(jwt.getClaimAsString("preferred_username"))
                .email(jwt.getClaimAsString("email"))
                .realmRoles(realmRoles)
                .tenantRoles(tenantLink.getRoles())
                .tenantId(tenant.getId())
                .tenantName(tenant.getName())
                .tenantLinked(existingLink.isPresent())
                .build();
    }

    /**
     * Auto-registro: cria o usuário local com dados do JWT.
     * Chamado na primeira vez que o usuário acessa qualquer tenant.
     */
    private UserDomain createUserFromJwt(Jwt jwt) {
        UserDomain newUser = UserDomain.builder()
                .keycloakId(jwt.getSubject())
                .username(jwt.getClaimAsString("preferred_username"))
                .email(jwt.getClaimAsString("email"))
                .active(true)
                .build();
        return userDataProvider.save(newUser);
    }

    private List<String> extractRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null) return Collections.emptyList();
        Object roles = realmAccess.get("roles");
        if (roles instanceof List<?> list) {
            return list.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return Collections.emptyList();
    }
}
