package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AssignUserTenantRolesUseCase {

    private final TenantDataProvider tenantDataProvider;
    private final UserDataProvider userDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;

    public UserTenantDomain execute(UUID userId, UUID tenantId, List<String> roles) {
        tenantDataProvider.findById(tenantId)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, tenantId));

        userDataProvider.findById(userId)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, userId));

        userTenantDataProvider.findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new NotFoundException(ErrorMessages.USER_TENANT_LINK_NOT_FOUND, userId, tenantId));

        return userTenantDataProvider.addRoles(userId, tenantId, roles);
    }
}
