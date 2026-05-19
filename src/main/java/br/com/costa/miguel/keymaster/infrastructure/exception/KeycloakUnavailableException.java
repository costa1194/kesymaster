package br.com.costa.miguel.keymaster.infrastructure.exception;

public class KeycloakUnavailableException extends RuntimeException {

    public KeycloakUnavailableException(String message) {
        super(message);
    }
}
