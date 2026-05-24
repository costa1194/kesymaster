package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotNull;

/**
 * Body do PATCH /users/{id}/status.
 */
public record UserStatusRequest(

        @NotNull(message = "active é obrigatório")
        Boolean active

) {
}
