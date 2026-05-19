package br.com.costa.miguel.keymaster.infrastructure.exception;

public class UserDisabledException extends RuntimeException {

    public UserDisabledException(String messageTemplate, Object... args) {
        super(String.format(messageTemplate, args));
    }
}
