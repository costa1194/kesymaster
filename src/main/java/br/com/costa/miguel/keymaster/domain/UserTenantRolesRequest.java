package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Body do POST /tenants/{tenantId}/users/{userId}/roles.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserTenantRolesRequest {

    @NotEmpty(message = "roles é obrigatório e não pode ser vazio")
    private List<String> roles;
}
