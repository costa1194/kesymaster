package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotNull;

/**
 * Body do PATCH /tenants/{id}/status.
 */
public record TenantStatusRequest(

        @NotNull(message = "active é obrigatório")
        Boolean active

) {
}
