package br.com.costa.miguel.keymaster.infrastructure.exception;

/**
 * Constantes de mensagens de erro do sistema.
 * Centraliza todas as mensagens para facilitar manutenção.
 * Usar com NotFoundException e AlreadyExistsException — ver DP-002.
 */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    // ── Usuário ──────────────────────────────────────────────────────────
    public static final String USER_NOT_FOUND_BY_ID = "Usuário não encontrado: %s";
    public static final String USER_ALREADY_EXISTS = "Usuário já cadastrado com keycloakId: %s";

    // ── Tenant ───────────────────────────────────────────────────────────
    public static final String TENANT_NOT_FOUND_BY_ID = "Tenant não encontrado: %s";
    public static final String TENANT_NOT_FOUND_BY_NAME = "Tenant não encontrado com nome: %s";
    public static final String TENANT_ALREADY_EXISTS_NAME = "Tenant já cadastrado com nome: %s";
    public static final String TENANT_ALREADY_EXISTS_CLIENT_ID = "Tenant já cadastrado com clientId: %s";

    // ── UserTenant ────────────────────────────────────────────────────────
    public static final String USER_TENANT_LINK_NOT_FOUND = "Vínculo não encontrado para usuário %s no tenant %s";

    // ── Keycloak ──────────────────────────────────────────────────────────
    public static final String KEYCLOAK_USER_NOT_FOUND = "Usuário não encontrado no Keycloak: %s";
    public static final String KEYCLOAK_USER_DISABLED  = "Usuário desativado no Keycloak: %s";
    public static final String KEYCLOAK_UNAVAILABLE    = "Keycloak Admin API indisponível";
}
