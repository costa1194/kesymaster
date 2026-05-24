package br.com.costa.miguel.keymaster.domain;

import java.util.List;
import java.util.UUID;

/**
 * Saída HTTP do POST /auth/validate.
 * <p>
 * Evolução Sprint 2: inclui roles do tenant além das roles globais do Keycloak.
 */
public record TokenResponse(

        String subject,
        String username,
        String email,

        /** Roles globais do realm Keycloak. */
        List<String> realmRoles,

        /** Roles do usuário no tenant informado via X-Tenant-ID. */
        List<String> tenantRoles,

        UUID tenantId,
        String tenantName,
        boolean valid,
        boolean tenantLinked
) {
}