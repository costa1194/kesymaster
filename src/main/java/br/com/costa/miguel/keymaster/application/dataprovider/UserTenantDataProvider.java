package br.com.costa.miguel.keymaster.application.dataprovider;

import br.com.costa.miguel.keymaster.domain.UserTenantDomain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para operações do vínculo user-tenant.
 * Definida em application/ — implementada em infrastructure/.
 */
public interface UserTenantDataProvider {

    /** Cria vínculo entre usuário e tenant com as roles informadas. */
    UserTenantDomain save(UUID userId, UUID tenantId, List<String> roles);

    /** Busca o vínculo de um usuário em um tenant específico. */
    Optional<UserTenantDomain> findByUserIdAndTenantId(UUID userId, UUID tenantId);

    /** Retorna todos os tenants de um usuário. */
    List<UserTenantDomain> findAllByUserId(UUID userId);

    /** Adiciona roles ao vínculo existente, ignorando duplicatas. */
    UserTenantDomain addRoles(UUID userId, UUID tenantId, List<String> roles);

    /** Remove o vínculo entre usuário e tenant. */
    void deleteByUserIdAndTenantId(UUID userId, UUID tenantId);
}
