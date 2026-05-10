package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Busca tenant por ID — Sprint 3.
 */
@Component
@RequiredArgsConstructor
public class GetTenantUseCase {

    private final TenantDataProvider tenantDataProvider;

    public TenantDomain execute(UUID id) {
        return tenantDataProvider.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        ErrorMessages.TENANT_NOT_FOUND_BY_ID, id));
    }
}
