package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Entrada HTTP do POST /users.
 * Representa a criação manual de um usuário já existente no Keycloak,
 * vinculando-o a um tenant com role padrão ["user"].
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserRequest {

    @NotBlank(message = "keycloakId é obrigatório")
    private String keycloakId;

    @NotBlank(message = "username é obrigatório")
    private String username;

    @Email(message = "email inválido")
    @NotBlank(message = "email é obrigatório")
    private String email;

    @NotNull(message = "tenantId é obrigatório")
    private UUID tenantId;
}
