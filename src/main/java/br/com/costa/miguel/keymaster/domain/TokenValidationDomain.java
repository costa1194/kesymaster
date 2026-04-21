package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Resultado da validação de um JWT.
 * Retornado pelo ValidateTokenUseCase e exposto via TokenController.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TokenValidationDomain {

    /** Subject do token — geralmente o keycloakId do usuário. */
    private String subject;

    /** Username extraído do claim "preferred_username". */
    private String username;

    /** Email do usuário. */
    private String email;

    /** Roles do realm extraídas de realm_access.roles. */
    private List<String> roles;

    /** Se o token é válido e não expirado. */
    private boolean valid;
}
