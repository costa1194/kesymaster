package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Lista todos os tenants ativos — Sprint 3.
 */
@Component
@RequiredArgsConstructor
public class ListTenantsUseCase {

    private final TenantDataProvider tenantDataProvider;

    public List<TenantDomain> execute() {
        return tenantDataProvider.findAllActive();
    }
}
