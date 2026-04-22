package br.com.costa.miguel.keymaster.application.dataprovider;

import br.com.costa.miguel.keymaster.domain.TenantDomain;

import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para operações de tenant.
 * Definida em application/ — implementada em infrastructure/.
 */
public interface TenantDataProvider {

    /** Busca tenant pelo ID. */
    Optional<TenantDomain> findById(UUID id);

    /** Busca tenant pelo nome — usado na validação via X-Tenant-ID. */
    Optional<TenantDomain> findByName(String name);
}
