package br.com.costa.miguel.keymaster.application.dataprovider;

import br.com.costa.miguel.keymaster.domain.UserDomain;

import java.util.Optional;
import java.util.UUID;

/**
 * Porta de saída para operações de usuário.
 * Definida em application/ — implementada em infrastructure/.
 */
public interface UserDataProvider {

    /** Salva um usuário novo. Lança exceção se keycloakId já existir. */
    UserDomain save(UserDomain domain);

    /** Busca por ID interno (UUID da tabela users). */
    Optional<UserDomain> findById(UUID id);

    /** Busca pelo keycloakId — usado no auto-registro e validação de token. */
    Optional<UserDomain> findByKeycloakId(String keycloakId);

    /**
     * Auto-registro idempotente: insere o usuário se não existir, retorna o registro
     * existente em caso de conflito. Seguro para requisições concorrentes com o mesmo keycloakId.
     */
    UserDomain saveOrFind(UserDomain domain);

    /** Atualiza o campo active do usuário. */
    UserDomain updateStatus(UUID id, Boolean active);
}
