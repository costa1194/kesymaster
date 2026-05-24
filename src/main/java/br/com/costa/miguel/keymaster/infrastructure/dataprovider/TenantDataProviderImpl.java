package br.com.costa.miguel.keymaster.infrastructure.dataprovider;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.mapper.TenantJpaMapper;
import br.com.costa.miguel.keymaster.infrastructure.repository.TenantJpaRepository;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TenantDataProviderImpl implements TenantDataProvider {

    private final TenantJpaRepository tenantJpaRepository;
    private final TenantJpaMapper tenantJpaMapper;

    @Override
    public TenantDomain save(TenantDomain domain) {
        var jpa = tenantJpaMapper.toJpa(domain);
        jpa.setActive(true);
        jpa.setCreatedAt(LocalDateTime.now());
        return tenantJpaMapper.toDomain(tenantJpaRepository.save(jpa));
    }

    @Override
    public Optional<TenantDomain> findById(UUID id) {
        return tenantJpaRepository.findById(id)
                .map(tenantJpaMapper::toDomain);
    }

    @Override
    public Optional<TenantDomain> findByName(String name) {
        return tenantJpaRepository.findByName(name)
                .map(tenantJpaMapper::toDomain);
    }

    @Override
    public Optional<TenantDomain> findByClientId(String clientId) {
        return tenantJpaRepository.findByClientId(clientId)
                .map(tenantJpaMapper::toDomain);
    }

    @Override
    public List<TenantDomain> findAllActive() {
        return tenantJpaRepository.findAllByActiveTrue()
                .stream()
                .map(tenantJpaMapper::toDomain)
                .toList();
    }

    @Override
    public TenantDomain updateStatus(UUID id, Boolean active) {
        var jpa = tenantJpaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, id));
        jpa.setActive(active);
        jpa.setUpdatedAt(LocalDateTime.now());
        return tenantJpaMapper.toDomain(tenantJpaRepository.save(jpa));
    }
}
