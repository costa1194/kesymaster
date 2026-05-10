package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa}
 *
 * Entrada HTTP do POST /tenants.
 * clientId representa o identificador do client no Keycloak
 * (ex: "acervo", "constructor").
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TenantRequest {

    @NotBlank(message = "name é obrigatório")
    private String name;

    @NotBlank(message = "clientId é obrigatório")
    private String clientId;
}
