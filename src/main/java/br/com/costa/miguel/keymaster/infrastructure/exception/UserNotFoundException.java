package br.com.costa.miguel.keymaster.infrastructure.exception;

import java.util.UUID;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(UUID id) {
        super("Usuário não encontrado: " + id);
    }

    public UserNotFoundException(String keycloakId) {
        super("Usuário não encontrado pelo keycloakId: " + keycloakId);
    }
}
