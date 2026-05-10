package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.AlreadyExistsException;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Criação de tenant — Sprint 3.
 * <p>
 * Fluxo:
 * 1. Valida unicidade do name
 * 2. Valida unicidade do clientId
 * 3. Persiste o tenant ativo
 */
@Component
@RequiredArgsConstructor
public class CreateTenantUseCase {

    private final TenantDataProvider tenantDataProvider;

    public TenantDomain execute(TenantDomain domain) {
        tenantDataProvider.findByName(domain.getName())
                .ifPresent(_ -> {
                    throw new AlreadyExistsException(
                            ErrorMessages.TENANT_ALREADY_EXISTS_NAME, domain.getName());
                });

        tenantDataProvider.findByClientId(domain.getClientId())
                .ifPresent(_ -> {
                    throw new AlreadyExistsException(
                            ErrorMessages.TENANT_ALREADY_EXISTS_CLIENT_ID, domain.getClientId());
                });

        domain.setActive(true);
        return tenantDataProvider.save(domain);
    }
}
