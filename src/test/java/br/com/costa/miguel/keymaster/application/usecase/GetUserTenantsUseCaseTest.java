package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetUserTenantsUseCaseTest {

    @Mock
    private UserDataProvider userDataProvider;
    @Mock
    private UserTenantDataProvider userTenantDataProvider;

    @InjectMocks
    private GetUserTenantsUseCase getUserTenantsUseCase;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID TENANT_ID_1 = UUID.randomUUID();
    private static final UUID TENANT_ID_2 = UUID.randomUUID();

    @Test
    @DisplayName("execute — deve retornar lista de vínculos do usuário")
    void deveRetornarListaDeVinculosDoUsuario() {
        // Arrange
        UserDomain user = UserDomain.builder().id(USER_ID).build();
        List<UserTenantDomain> links = List.of(
                UserTenantDomain.builder()
                        .tenantId(TENANT_ID_1).tenantName("acervo")
                        .roles(List.of("user", "editor")).grantedAt(LocalDateTime.now()).build(),
                UserTenantDomain.builder()
                        .tenantId(TENANT_ID_2).tenantName("constructor")
                        .roles(List.of("user")).grantedAt(LocalDateTime.now()).build()
        );

        when(userDataProvider.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userTenantDataProvider.findAllByUserId(USER_ID)).thenReturn(links);

        // Act
        List<UserTenantDomain> result = getUserTenantsUseCase.execute(USER_ID);

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getTenantName()).isEqualTo("acervo");
        assertThat(result.get(0).getRoles()).containsExactlyInAnyOrder("user", "editor");
        assertThat(result.get(1).getTenantName()).isEqualTo("constructor");
    }

    @Test
    @DisplayName("execute — deve retornar lista vazia quando usuário não tem vínculos")
    void deveRetornarListaVaziaQuandoSemVinculos() {
        // Arrange
        UserDomain user = UserDomain.builder().id(USER_ID).build();
        when(userDataProvider.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userTenantDataProvider.findAllByUserId(USER_ID)).thenReturn(List.of());

        // Act
        List<UserTenantDomain> result = getUserTenantsUseCase.execute(USER_ID);

        // Assert
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando usuário não existe")
    void deveLancarExcecaoQuandoUsuarioNaoExiste() {
        // Arrange
        when(userDataProvider.findById(USER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> getUserTenantsUseCase.execute(USER_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(USER_ID.toString());

        verify(userTenantDataProvider, never()).findAllByUserId(USER_ID);
    }
}
