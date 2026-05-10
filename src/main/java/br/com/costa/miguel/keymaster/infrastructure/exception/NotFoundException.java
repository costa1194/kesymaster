package br.com.costa.miguel.keymaster.infrastructure.exception;

/**
 * Exceção geral para recursos não encontrados.
 * Substitui UserNotFoundException, TenantNotFoundException e similares.
 *
 * Uso:
 *   throw new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, id);
 *   throw new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_NAME, name);
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String messageTemplate, Object... args) {
        super(String.format(messageTemplate, args));
    }
}
