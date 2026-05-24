package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserJpa, UUID> {

    Optional<UserJpa> findByKeycloakId(String keycloakId);

    @Modifying
    @Query(value = """
            INSERT INTO keymaster.users (id, keycloak_id, username, email, active, created_at)
            VALUES (:id, :keycloakId, :username, :email, :active, :createdAt)
            ON CONFLICT (keycloak_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("keycloakId") String keycloakId,
            @Param("username") String username,
            @Param("email") String email,
            @Param("active") boolean active,
            @Param("createdAt") LocalDateTime createdAt
    );
}
