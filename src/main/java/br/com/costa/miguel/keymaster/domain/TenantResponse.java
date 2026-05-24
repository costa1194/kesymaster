package br.com.costa.miguel.keymaster.domain;

import java.util.UUID;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa}
 * <p>
 * Saída HTTP dos endpoints de tenant.
 */
public record TenantResponse(
        UUID id,
        String name,
        String clientId,
        Boolean active
) {
}
