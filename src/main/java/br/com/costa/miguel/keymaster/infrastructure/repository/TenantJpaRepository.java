package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantJpaRepository extends JpaRepository<TenantJpa, UUID> {

    Optional<TenantJpa> findByName(String name);

    Optional<TenantJpa> findByClientId(String clientId);

    List<TenantJpa> findAllByActiveTrue();
}
