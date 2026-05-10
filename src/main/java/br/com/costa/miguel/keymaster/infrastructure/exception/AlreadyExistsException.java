package br.com.costa.miguel.keymaster.infrastructure.exception;

/**
 * Exceção geral para recursos já existentes (conflito).
 *
 * Uso:
 *   throw new AlreadyExistsException(ErrorMessages.USER_ALREADY_EXISTS, keycloakId);
 */
public class AlreadyExistsException extends RuntimeException {

    public AlreadyExistsException(String messageTemplate, Object... args) {
        super(String.format(messageTemplate, args));
    }
}
