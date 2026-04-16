package br.com.costa.miguel.keymaster.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServletOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configura o WebClient que o Keymaster usa para chamar a Keycloak Admin API.
 *
 * CONTEXTO: Para criar usuários, roles, ou consultar o Keycloak, o Keymaster
 * precisa se autenticar no próprio Keycloak usando o fluxo client_credentials.
 *
 * FLUXO client_credentials (machine-to-machine):
 *   1. Keymaster envia client_id + client_secret para o Keycloak
 *   2. Keycloak devolve um token de acesso
 *   3. Keymaster usa esse token para chamar a Admin API
 *   4. O Spring cuida da renovação automática quando o token expira
 *
 * Você não precisa gerenciar o token manualmente. O WebClient configurado aqui
 * injeta o token automaticamente em cada chamada para o Keycloak.
 *
 * CONFIGURAÇÃO necessária no application.properties:
 *
 *   # Registro do client (o nome "keycloak-admin" é referenciado no WebClient abaixo)
 *   spring.security.oauth2.client.registration.keycloak-admin.authorization-grant-type=client_credentials
 *   spring.security.oauth2.client.registration.keycloak-admin.client-id=${KC_CLIENT_ID}
 *   spring.security.oauth2.client.registration.keycloak-admin.client-secret=${KC_CLIENT_SECRET}
 *
 *   # Onde buscar o token (token-uri do realm)
 *   spring.security.oauth2.client.provider.keycloak-admin.token-uri=\
 *     http://localhost:${KC_PORT}/realms/${KC_NAME_REALM}/protocol/openid-connect/token
 */
@Configuration
public class KeycloakClientConfig {

    /**
     * OAuth2AuthorizedClientManager gerencia o ciclo de vida dos tokens OAuth2.
     * Ele sabe quando um token expirou e busca um novo automaticamente.
     * É o "gerente" que o WebClient consulta antes de cada chamada.
     */
    @Bean
    public OAuth2AuthorizedClientManager authorizedClientManager(
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientRepository authorizedClientRepository) {

        // Configura o manager para suportar apenas client_credentials.
        // Se no futuro precisar de outros fluxos (authorization_code, refresh_token),
        // adicione-os aqui com .authorizationCode() ou .refreshToken().
        var authorizedClientProvider = OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .build();

        var manager = new DefaultOAuth2AuthorizedClientManager(
                clientRegistrationRepository, authorizedClientRepository);
        manager.setAuthorizedClientProvider(authorizedClientProvider);

        return manager;
    }

    /**
     * WebClient pré-configurado para chamar o Keycloak Admin API.
     *
     * O filtro OAuth2 intercepta cada request, verifica se o token é válido,
     * renova se necessário, e injeta o header "Authorization: Bearer <token>".
     *
     * Uso no KeycloakClient (infrastructure/keycloak/KeycloakClient.java):
     *
     *   @Component
     *   public class KeycloakClient {
     *       private final WebClient keycloakAdminWebClient;
     *
     *       public KeycloakClient(WebClient keycloakAdminWebClient) {
     *           this.keycloakAdminWebClient = keycloakAdminWebClient;
     *       }
     *
     *       public void createUser(UserDomain user) {
     *           keycloakAdminWebClient.post()
     *               .uri("/admin/realms/{realm}/users", realmName)
     *               .bodyValue(toKeycloakUser(user))
     *               .retrieve()
     *               .toBodilessEntity()
     *               .block();
     *       }
     *   }
     */
    @Bean
    public WebClient keycloakAdminWebClient(
            OAuth2AuthorizedClientManager authorizedClientManager,
            KeycloakProperties props) {

        var oauth2Filter = new ServletOAuth2AuthorizedClientExchangeFilterFunction(authorizedClientManager);

        // "keycloak-admin" deve bater com o nome do registration no application.properties
        oauth2Filter.setDefaultClientRegistrationId("keycloak-admin");

        return WebClient.builder()
                .baseUrl(props.getAdminBaseUrl()) // ex: http://localhost:58080
                .apply(oauth2Filter.oauth2Configuration())
                .build();
    }
}
