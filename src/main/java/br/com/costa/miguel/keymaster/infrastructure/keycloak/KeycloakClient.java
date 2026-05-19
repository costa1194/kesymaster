package br.com.costa.miguel.keymaster.infrastructure.keycloak;

import br.com.costa.miguel.keymaster.application.dataprovider.KeycloakUserProvider;
import br.com.costa.miguel.keymaster.domain.KeycloakUserDomain;
import br.com.costa.miguel.keymaster.infrastructure.config.KeycloakProperties;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.KeycloakUnavailableException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class KeycloakClient implements KeycloakUserProvider {

    private final WebClient keycloakAdminWebClient;
    private final KeycloakProperties props;

    @Override
    public Optional<KeycloakUserDomain> findByKeycloakId(String keycloakId) {
        try {
            return keycloakAdminWebClient.get()
                    .uri("/admin/realms/{realm}/users/{id}", props.getRealm(), keycloakId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, response ->
                            response.bodyToMono(String.class)
                                    .then(Mono.error(new KeycloakUnavailableException(
                                            ErrorMessages.KEYCLOAK_UNAVAILABLE))))
                    .bodyToMono(KeycloakUserDomain.class)
                    .blockOptional();
        } catch (WebClientResponseException.NotFound e) {
            return Optional.empty();
        } catch (WebClientResponseException e) {
            throw new RuntimeException(
                    "Keycloak Admin API retornou erro " + e.getStatusCode().value(), e);
        }
    }
}
