package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.TenantNotFoundException;
import br.com.costa.miguel.keymaster.infrastructure.exception.UserAlreadyExistsException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Criação manual de usuário com vínculo a tenant — Sprint 2.
 *
 * Fluxo:
 *   1. Valida que o tenant existe
 *   2. Valida que o keycloakId ainda não está cadastrado
 *   3. Persiste o usuário
 *   4. Cria o vínculo user-tenant com role padrão ["user"]
 *   5. Retorna o domain com os tenants populados
 */
@Component
@RequiredArgsConstructor
public class CreateUserUseCase {

    private static final List<String> DEFAULT_ROLES = List.of("user");

    private final UserDataProvider userDataProvider;
    private final TenantDataProvider tenantDataProvider;
    private final UserTenantDataProvider userTenantDataProvider;

    public UserDomain execute(UserDomain domain) {
        // 1. Tenant deve existir previamente — não cria automaticamente
        TenantDomain tenant = tenantDataProvider.findById(domain.getTenantId())
                .orElseThrow(() -> new TenantNotFoundException(domain.getTenantId()));

        // 2. keycloakId único — evita duplicata
        userDataProvider.findByKeycloakId(domain.getKeycloakId())
                .ifPresent(existing -> {
                    throw new UserAlreadyExistsException(domain.getKeycloakId());
                });

        // 3. Persiste o usuário
        UserDomain saved = userDataProvider.save(domain);

        // 4. Cria vínculo com role padrão
        userTenantDataProvider.save(saved.getId(), tenant.getId(), DEFAULT_ROLES);

        // 5. Retorna com tenants populados
        saved.setTenants(userTenantDataProvider.findAllByUserId(saved.getId()));
        return saved;
    }
}
