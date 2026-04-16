package br.com.costa.miguel.keymaster.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Centraliza todas as propriedades relacionadas ao Keycloak.
 *
 * Lê do application.properties o prefixo "keymaster.keycloak".
 *
 * EXEMPLO no application.properties:
 *
 *   keymaster.keycloak.base-url=http://localhost:${KC_PORT}
 *   keymaster.keycloak.realm=${KC_NAME_REALM}
 *   keymaster.keycloak.admin-base-url=${keymaster.keycloak.base-url}
 *
 * POR QUE usar @ConfigurationProperties em vez de @Value?
 *   - Agrupa propriedades relacionadas em uma classe só.
 *   - Permite validação com @Validated (@NotBlank, @NotNull).
 *   - Mais fácil de testar: basta instanciar e setar os campos.
 *   - Ao contrário de @Value, erros de digitação no nome da propriedade
 *     são detectados na inicialização, não em runtime.
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "keymaster.keycloak")
public class KeycloakProperties {

    /** URL base do Keycloak. Ex: http://localhost:58080 */
    private String baseUrl;

    /** Nome do realm. Ex: Miguel-Costa */
    private String realm;

    /**
     * URL base da Admin API. Geralmente igual ao baseUrl.
     * Separado para permitir que em produção o Admin API fique em rede interna.
     */
    private String adminBaseUrl;

    /** Monta a URL completa da Admin API para um realm. */
    public String getAdminRealmUrl() {
        return adminBaseUrl + "/admin/realms/" + realm;
    }
}
