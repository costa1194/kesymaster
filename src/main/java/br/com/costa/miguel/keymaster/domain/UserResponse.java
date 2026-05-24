package br.com.costa.miguel.keymaster.domain;

import java.util.List;
import java.util.UUID;

/**
 * Saída HTTP dos endpoints de usuário.
 */
public record UserResponse(
        UUID id,
        String username,
        String email,
        String keycloakId,
        Boolean active,
        List<UserTenantDomain> tenants
) {
}
