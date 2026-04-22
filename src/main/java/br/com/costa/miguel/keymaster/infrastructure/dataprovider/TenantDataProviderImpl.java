package br.com.costa.miguel.keymaster.infrastructure.dataprovider;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.mapper.TenantJpaMapper;
import br.com.costa.miguel.keymaster.infrastructure.repository.TenantJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TenantDataProviderImpl implements TenantDataProvider {

    private final TenantJpaRepository tenantJpaRepository;
    private final TenantJpaMapper tenantJpaMapper;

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
}
