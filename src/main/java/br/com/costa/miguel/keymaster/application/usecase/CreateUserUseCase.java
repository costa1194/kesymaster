package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.KeycloakUserProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.AlreadyExistsException;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CreateUserUseCase {

    private static final List<String> DEFAULT_ROLES = List.of("user");

    private final UserDataProvider userDataProvider;
    private final TenantDataProvider tenantDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;
    private final KeycloakUserProvider keycloakUserProvider;

    public UserDomain execute(UserDomain domain) {
        TenantDomain tenant = tenantDataProvider.findById(domain.getTenantId())
                .orElseThrow(() -> new NotFoundException(
                        ErrorMessages.TENANT_NOT_FOUND_BY_ID, domain.getTenantId()));

        userDataProvider.findByKeycloakId(domain.getKeycloakId())
                .ifPresent(_ -> {
                    throw new AlreadyExistsException(
                            ErrorMessages.USER_ALREADY_EXISTS, domain.getKeycloakId());
                });

        if (!keycloakUserProvider.existsByKeycloakId(domain.getKeycloakId())) {
            throw new NotFoundException(
                    ErrorMessages.KEYCLOAK_USER_NOT_FOUND, domain.getKeycloakId());
        }

        UserDomain saved = userDataProvider.save(domain);
        userTenantDataProvider.save(saved.getId(), tenant.getId(), DEFAULT_ROLES);
        saved.setTenants(userTenantDataProvider.findAllByUserId(saved.getId()));
        return saved;
    }
}
