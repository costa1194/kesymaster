package br.com.costa.miguel.keymaster.application.dataprovider;

import br.com.costa.miguel.keymaster.domain.KeycloakUserDomain;

import java.util.Optional;

public interface KeycloakUserProvider {

    Optional<KeycloakUserDomain> findByKeycloakId(String keycloakId);

    default boolean existsByKeycloakId(String keycloakId) {
        return findByKeycloakId(keycloakId).isPresent();
    }
}
