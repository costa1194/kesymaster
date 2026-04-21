package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response HTTP do endpoint POST /auth/validate.
 * O que o chamador recebe após validar um token com sucesso.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TokenResponse {

    private String subject;
    private String username;
    private String email;
    private List<String> roles;
    private boolean valid;
}
