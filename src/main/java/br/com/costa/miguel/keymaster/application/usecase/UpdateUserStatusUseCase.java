package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Ativa ou desativa um usuário — Sprint 2.
 *
 * Valida que o usuário existe antes de alterar o status.
 */
@Component
@RequiredArgsConstructor
public class UpdateUserStatusUseCase {

    private final UserDataProvider userDataProvider;

    public UserDomain execute(UUID id, Boolean active) {
        // Valida existência antes de atualizar
        userDataProvider.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        return userDataProvider.updateStatus(id, active);
    }
}
