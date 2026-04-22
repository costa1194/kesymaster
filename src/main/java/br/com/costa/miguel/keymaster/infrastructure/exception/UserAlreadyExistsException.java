package br.com.costa.miguel.keymaster.infrastructure.exception;

public class UserAlreadyExistsException extends RuntimeException {

    public UserAlreadyExistsException(String keycloakId) {
        super("Usuário já cadastrado com keycloakId: " + keycloakId);
    }
}
