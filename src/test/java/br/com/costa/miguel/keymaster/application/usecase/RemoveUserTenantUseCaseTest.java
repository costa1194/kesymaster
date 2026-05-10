package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RemoveUserTenantUseCaseTest {

    @Mock
    private TenantDataProvider tenantDataProvider;
    @Mock
    private UserDataProvider userDataProvider;
    @Mock
    private UserTenantDataProvider userTenantDataProvider;

    @InjectMocks
    private RemoveUserTenantUseCase removeUserTenantUseCase;

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    @Test
    @DisplayName("execute — deve remover vínculo quando tenant, usuário e vínculo existem")
    void deveRemoverVinculoComSucesso() {
        // Arrange
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).build();
        UserDomain user = UserDomain.builder().id(USER_ID).build();
        UserTenantDomain link = UserTenantDomain.builder()
                .tenantId(TENANT_ID).roles(List.of("user")).build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userTenantDataProvider.findByUserIdAndTenantId(USER_ID, TENANT_ID))
                .thenReturn(Optional.of(link));

        // Act & Assert — não deve lançar exceção
        assertThatCode(() -> removeUserTenantUseCase.execute(USER_ID, TENANT_ID))
                .doesNotThrowAnyException();

        verify(userTenantDataProvider).deleteByUserIdAndTenantId(USER_ID, TENANT_ID);
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando tenant não existe")
    void deveLancarExcecaoQuandoTenantNaoExiste() {
        // Arrange
        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> removeUserTenantUseCase.execute(USER_ID, TENANT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(TENANT_ID.toString());

        verify(userTenantDataProvider, never()).deleteByUserIdAndTenantId(USER_ID, TENANT_ID);
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando usuário não existe")
    void deveLancarExcecaoQuandoUsuarioNaoExiste() {
        // Arrange
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).build();
        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findById(USER_ID)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> removeUserTenantUseCase.execute(USER_ID, TENANT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(USER_ID.toString());

        verify(userTenantDataProvider, never()).deleteByUserIdAndTenantId(USER_ID, TENANT_ID);
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando vínculo não existe")
    void deveLancarExcecaoQuandoVinculoNaoExiste() {
        // Arrange
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).build();
        UserDomain user = UserDomain.builder().id(USER_ID).build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userTenantDataProvider.findByUserIdAndTenantId(USER_ID, TENANT_ID))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> removeUserTenantUseCase.execute(USER_ID, TENANT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(USER_ID.toString())
                .hasMessageContaining(TENANT_ID.toString());

        verify(userTenantDataProvider, never()).deleteByUserIdAndTenantId(USER_ID, TENANT_ID);
    }
}
