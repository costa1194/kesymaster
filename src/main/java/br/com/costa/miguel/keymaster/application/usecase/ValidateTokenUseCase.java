package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.KeycloakUserProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.KeycloakUserDomain;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import br.com.costa.miguel.keymaster.infrastructure.exception.UserDisabledException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ValidateTokenUseCase {

    private static final List<String> DEFAULT_TENANT_ROLES = List.of("user");

    private final JwtDecoder jwtDecoder;
    private final UserDataProvider userDataProvider;
    private final TenantDataProvider tenantDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;
    private final KeycloakUserProvider keycloakUserProvider;

    public TokenValidationDomain execute(String rawToken, String tenantName) {
        Jwt jwt = jwtDecoder.decode(rawToken);

        String keycloakId = jwt.getSubject();
        List<String> realmRoles = extractRealmRoles(jwt);

        TenantDomain tenant = tenantDataProvider.findByClientId(tenantName)
                .orElseThrow(() -> new NotFoundException(
                        ErrorMessages.TENANT_NOT_FOUND_BY_NAME, tenantName));

        UserDomain user = userDataProvider.findByKeycloakId(keycloakId)
                .orElseGet(() -> registerFromKeycloak(jwt));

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

    private UserDomain registerFromKeycloak(Jwt jwt) {
        String keycloakId = jwt.getSubject();

        KeycloakUserDomain kcUser = keycloakUserProvider.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new NotFoundException(
                        ErrorMessages.KEYCLOAK_USER_NOT_FOUND, keycloakId));

        if (!Boolean.TRUE.equals(kcUser.getEnabled())) {
            throw new UserDisabledException(ErrorMessages.KEYCLOAK_USER_DISABLED, keycloakId);
        }

        return userDataProvider.saveOrFind(UserDomain.builder()
                .keycloakId(keycloakId)
                .username(jwt.getClaimAsString("preferred_username"))
                .email(jwt.getClaimAsString("email"))
                .active(true)
                .build());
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
