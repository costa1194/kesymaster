package br.com.costa.miguel.keymaster.domain;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body do PATCH /users/{id}/status.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserStatusRequest {

    @NotNull(message = "active é obrigatório")
    private Boolean active;
}
