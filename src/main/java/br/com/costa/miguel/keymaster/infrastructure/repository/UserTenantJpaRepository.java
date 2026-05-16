package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserTenantJpaRepository extends JpaRepository<UserTenantJpa, UserTenantJpaId> {

    @Query("SELECT ut FROM UserTenantJpa ut JOIN FETCH ut.tenant WHERE ut.id.userId = :userId AND ut.id.tenantId = :tenantId")
    Optional<UserTenantJpa> findByIdUserIdAndIdTenantId(UUID userId, UUID tenantId);

    @Query("SELECT ut FROM UserTenantJpa ut JOIN FETCH ut.tenant WHERE ut.id.userId = :userId")
    List<UserTenantJpa> findAllByIdUserId(UUID userId);

    void deleteByIdUserIdAndIdTenantId(UUID userId, UUID tenantId);
}
