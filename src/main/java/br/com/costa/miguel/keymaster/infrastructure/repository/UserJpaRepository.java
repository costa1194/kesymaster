package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserJpa, UUID> {

    Optional<UserJpa> findByKeycloakId(String keycloakId);
}
