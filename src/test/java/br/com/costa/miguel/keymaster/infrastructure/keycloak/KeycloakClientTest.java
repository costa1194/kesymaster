package br.com.costa.miguel.keymaster.infrastructure.keycloak;

import br.com.costa.miguel.keymaster.domain.KeycloakUserDomain;
import br.com.costa.miguel.keymaster.infrastructure.config.KeycloakProperties;
import br.com.costa.miguel.keymaster.infrastructure.exception.KeycloakUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeycloakClientTest {

    private KeycloakClient keycloakClient;

    @Mock
    private KeycloakProperties props;

    private ExchangeFunction exchangeFunction;

    private static final String KEYCLOAK_ID = "abc-123";

    @BeforeEach
    void setUp() {
        exchangeFunction = mock(ExchangeFunction.class);
        WebClient webClient = WebClient.builder()
                .baseUrl("http://keycloak-test")
                .exchangeFunction(exchangeFunction)
                .build();
        keycloakClient = new KeycloakClient(webClient, props);
        when(props.getRealm()).thenReturn("test-realm");
    }

    @Test
    @DisplayName("findByKeycloakId — deve retornar o usuário quando encontrado no Keycloak")
    void deveRetornarUsuarioQuandoEncontrado() {
        ClientResponse response = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("""
                        {"id":"%s","username":"miguel","email":"miguel@test.com","enabled":true,
                        "firstName":"Miguel","lastName":"Costa"}
                        """.formatted(KEYCLOAK_ID))
                .build();
        when(exchangeFunction.exchange(any())).thenReturn(Mono.just(response));

        Optional<KeycloakUserDomain> result = keycloakClient.findByKeycloakId(KEYCLOAK_ID);

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(KEYCLOAK_ID);
        assertThat(result.get().getUsername()).isEqualTo("miguel");
        assertThat(result.get().getEnabled()).isTrue();
    }

    @Test
    @DisplayName("findByKeycloakId — deve retornar Optional.empty() quando usuário não existe (404)")
    void deveRetornarVazioQuandoNaoEncontrado() {
        ClientResponse response = ClientResponse.create(HttpStatus.NOT_FOUND)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("")
                .build();
        when(exchangeFunction.exchange(any())).thenReturn(Mono.just(response));

        Optional<KeycloakUserDomain> result = keycloakClient.findByKeycloakId(KEYCLOAK_ID);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findByKeycloakId — deve lançar KeycloakUnavailableException quando Keycloak retorna 5xx")
    void deveLancarExcecaoQuandoKeycloakIndisponivel() {
        ClientResponse response = ClientResponse.create(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("")
                .build();
        when(exchangeFunction.exchange(any())).thenReturn(Mono.just(response));

        assertThatThrownBy(() -> keycloakClient.findByKeycloakId(KEYCLOAK_ID))
                .isInstanceOf(KeycloakUnavailableException.class)
                .hasMessageContaining("indisponível");
    }
}
