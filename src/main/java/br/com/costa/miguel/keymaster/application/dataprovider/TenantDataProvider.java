package br.com.costa.miguel.keymaster.application.dataprovider;

import br.com.costa.miguel.keymaster.domain.TenantDomain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para operações de tenant.
 * Definida em application/ — implementada em infrastructure/.
 */
public interface TenantDataProvider {

    /** Salva um tenant novo. Lança exceção se name ou clientId já existirem. */
    TenantDomain save(TenantDomain domain);

    /** Busca tenant pelo ID. */
    Optional<TenantDomain> findById(UUID id);

    /** Busca tenant pelo nome — usado na validação via X-Tenant-ID. */
    Optional<TenantDomain> findByName(String name);

    /** Busca tenant pelo clientId do Keycloak. */
    Optional<TenantDomain> findByClientId(String clientId);

    /** Lista todos os tenants ativos. */
    List<TenantDomain> findAllActive();

    /** Atualiza o campo active do tenant. */
    TenantDomain updateStatus(UUID id, Boolean active);
}
