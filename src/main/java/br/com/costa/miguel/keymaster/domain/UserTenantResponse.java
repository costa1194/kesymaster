package br.com.costa.miguel.keymaster.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa}
 *
 * Saída HTTP dos endpoints de vínculo usuário-tenant.
 */
public record UserTenantResponse(
        UUID userId,
        UUID tenantId,
        String tenantName,
        List<String> roles,
        LocalDateTime grantedAt
) {
}
