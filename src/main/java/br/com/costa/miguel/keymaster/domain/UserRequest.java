package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Entrada HTTP do POST /users.
 * Representa a criação manual de um usuário já existente no Keycloak,
 * vinculando-o a um tenant com role padrão ["user"].
 */
public record UserRequest(

        @NotBlank(message = "keycloakId é obrigatório")
        String keycloakId,

        @NotBlank(message = "username é obrigatório")
        String username,

        @Email(message = "email inválido")
        @NotBlank(message = "email é obrigatório")
        String email,

        @NotNull(message = "tenantId é obrigatório")
        UUID tenantId

) {
}
