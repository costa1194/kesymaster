package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Resultado da validação de um JWT com contexto de tenant.
 *
 * Evolução Sprint 2: além dos dados do token, retorna agora as roles
 * do usuário no tenant específico informado via X-Tenant-ID.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TokenValidationDomain {

    /** Subject do token — keycloakId do usuário. */
    private String subject;

    /** Username extraído do claim preferred_username. */
    private String username;

    /** Email do usuário. */
    private String email;

    /** Roles do realm extraídas de realm_access.roles (roles globais do Keycloak). */
    private List<String> realmRoles;

    /** Roles do usuário no tenant específico informado no header X-Tenant-ID. */
    private List<String> tenantRoles;

    /** ID do tenant consultado. */
    private UUID tenantId;

    /** Nome do tenant consultado. */
    private String tenantName;

    /** Se o token é válido e não expirado. */
    private boolean valid;

    /** Se o usuário tem vínculo com o tenant informado. */
    private boolean tenantLinked;
}
