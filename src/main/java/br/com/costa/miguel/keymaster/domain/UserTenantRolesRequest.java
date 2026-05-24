package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Body do POST /tenants/{tenantId}/users/{userId}/roles.
 */
public record UserTenantRolesRequest(

        @NotEmpty(message = "roles é obrigatório e não pode ser vazio")
        List<String> roles

) {
}
