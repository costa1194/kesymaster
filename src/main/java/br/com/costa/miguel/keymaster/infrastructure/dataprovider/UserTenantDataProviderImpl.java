package br.com.costa.miguel.keymaster.infrastructure.dataprovider;

import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpaId;
import br.com.costa.miguel.keymaster.infrastructure.mapper.UserTenantJpaMapper;
import br.com.costa.miguel.keymaster.infrastructure.repository.TenantJpaRepository;
import br.com.costa.miguel.keymaster.infrastructure.repository.UserJpaRepository;
import br.com.costa.miguel.keymaster.infrastructure.repository.UserTenantJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserTenantDataProviderImpl implements UserTenantDataProvider {

    private final UserTenantJpaRepository userTenantJpaRepository;
    private final UserJpaRepository userJpaRepository;
    private final TenantJpaRepository tenantJpaRepository;
    private final UserTenantJpaMapper userTenantJpaMapper;

    @Override
    public UserTenantDomain save(UUID userId, UUID tenantId, List<String> roles) {
        // Busca as referências JPA para montar o relacionamento
        UserJpa user = userJpaRepository.findById(userId).orElseThrow();
        TenantJpa tenant = tenantJpaRepository.findById(tenantId).orElseThrow();

        UserTenantJpa jpa = new UserTenantJpa();
        jpa.setId(new UserTenantJpaId(userId, tenantId));
        jpa.setUser(user);
        jpa.setTenant(tenant);
        jpa.setRoles(roles);
        jpa.setGrantedAt(LocalDateTime.now());

        return userTenantJpaMapper.toDomain(userTenantJpaRepository.save(jpa));
    }

    @Override
    public Optional<UserTenantDomain> findByUserIdAndTenantId(UUID userId, UUID tenantId) {
        return userTenantJpaRepository
                .findByIdUserIdAndIdTenantId(userId, tenantId)
                .map(userTenantJpaMapper::toDomain);
    }

    @Override
    public List<UserTenantDomain> findAllByUserId(UUID userId) {
        return userTenantJpaRepository.findAllByIdUserId(userId)
                .stream()
                .map(userTenantJpaMapper::toDomain)
                .toList();
    }

    @Override
    public UserTenantDomain addRoles(UUID userId, UUID tenantId, List<String> roles) {
        UserTenantJpa jpa = userTenantJpaRepository
                .findByIdUserIdAndIdTenantId(userId, tenantId)
                .orElseThrow();

        List<String> current = jpa.getRoles() != null ? jpa.getRoles() : List.of();
        List<String> merged = new java.util.ArrayList<>(current);
        roles.forEach(r -> {
            if (!merged.contains(r)) merged.add(r);
        });
        jpa.setRoles(merged);

        return userTenantJpaMapper.toDomain(userTenantJpaRepository.save(jpa));
    }

    @Override
    public void deleteByUserIdAndTenantId(UUID userId, UUID tenantId) {
        userTenantJpaRepository.deleteByIdUserIdAndIdTenantId(userId, tenantId);
    }
}
