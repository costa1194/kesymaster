package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Busca usuário por ID interno com seus tenants — Sprint 2.
 */
@Component
@RequiredArgsConstructor
public class GetUserUseCase {

    private final UserDataProvider userDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;

    public UserDomain execute(UUID id) {
        UserDomain user = userDataProvider.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        user.setTenants(userTenantDataProvider.findAllByUserId(id));
        return user;
    }
}
