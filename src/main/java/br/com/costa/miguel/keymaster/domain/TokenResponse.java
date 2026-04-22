package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Saída HTTP do POST /auth/validate.
 *
 * Evolução Sprint 2: inclui roles do tenant além das roles globais do Keycloak.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TokenResponse {

    private String subject;
    private String username;
    private String email;

    /** Roles globais do realm Keycloak. */
    private List<String> realmRoles;

    /** Roles do usuário no tenant informado via X-Tenant-ID. */
    private List<String> tenantRoles;

    private UUID tenantId;
    private String tenantName;
    private boolean valid;
    private boolean tenantLinked;
}
