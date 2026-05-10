package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RemoveUserTenantUseCase {

    private final TenantDataProvider tenantDataProvider;
    private final UserDataProvider userDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;

    public void execute(UUID userId, UUID tenantId) {
        tenantDataProvider.findById(tenantId)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, tenantId));

        userDataProvider.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, userId));

        userTenantDataProvider.findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.USER_TENANT_LINK_NOT_FOUND, userId, tenantId));

        userTenantDataProvider.deleteByUserIdAndTenantId(userId, tenantId);
    }
}
