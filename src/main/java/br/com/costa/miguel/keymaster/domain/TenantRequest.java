package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa}
 * <p>
 * Entrada HTTP do POST /tenants.
 * clientId representa o identificador do client no Keycloak
 * (ex: "acervo", "constructor").
 */
public record TenantRequest(

        @NotBlank(message = "name é obrigatório")
        String name,

        @NotBlank(message = "clientId é obrigatório")
        String clientId

) {
}
