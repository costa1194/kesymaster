package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.KeycloakUserProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.KeycloakUserDomain;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.AlreadyExistsException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateUserUseCaseTest {

    @Mock
    private UserDataProvider userDataProvider;

    @Mock
    private TenantDataProvider tenantDataProvider;

    @Mock
    private UserTenantDataProvider userTenantDataProvider;

    @Mock
    private KeycloakUserProvider keycloakUserProvider;

    @InjectMocks
    private CreateUserUseCase createUserUseCase;

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String KEYCLOAK_ID = "kc-uuid-123";

    private UserDomain buildRequest() {
        return UserDomain.builder()
                .keycloakId(KEYCLOAK_ID)
                .username("miguel")
                .email("miguel@teste.com")
                .tenantId(TENANT_ID)
                .build();
    }

    @Test
    @DisplayName("execute — deve criar usuário e vínculo com tenant quando dados válidos")
    void deveCriarUsuarioEVinculoQuandoDadosValidos() {
        UserDomain request = buildRequest();
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name("acervo").build();
        UserDomain saved = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();
        UserTenantDomain link = UserTenantDomain.builder()
                .tenantId(TENANT_ID).roles(List.of("user")).build();
        KeycloakUserDomain kcUser = KeycloakUserDomain.builder().id(KEYCLOAK_ID).build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(keycloakUserProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(kcUser));
        when(userDataProvider.save(request)).thenReturn(saved);
        when(userTenantDataProvider.save(USER_ID, TENANT_ID, List.of("user"))).thenReturn(link);
        when(userTenantDataProvider.findAllByUserId(USER_ID)).thenReturn(List.of(link));

        UserDomain result = createUserUseCase.execute(request);

        assertThat(result.getId()).isEqualTo(USER_ID);
        assertThat(result.getTenants()).hasSize(1);
        assertThat(result.getTenants().getFirst().getRoles()).containsExactly("user");
        verify(userTenantDataProvider).save(USER_ID, TENANT_ID, List.of("user"));
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando tenant não existe")
    void deveLancarExcecaoQuandoTenantNaoExiste() {
        UserDomain request = buildRequest();
        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> createUserUseCase.execute(request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(TENANT_ID.toString());

        verify(userDataProvider, never()).save(any());
    }

    @Test
    @DisplayName("execute — deve lançar AlreadyExistsException quando keycloakId já cadastrado")
    void deveLancarExcecaoQuandoKeycloakIdJaExiste() {
        UserDomain request = buildRequest();
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name("acervo").build();
        UserDomain existing = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> createUserUseCase.execute(request))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessageContaining(KEYCLOAK_ID);

        verify(userDataProvider, never()).save(any());
    }

    @Test
    @DisplayName("execute — deve criar vínculo com role padrão [user]")
    void deveCriarVinculoComRolePadrao() {
        UserDomain request = buildRequest();
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name("acervo").build();
        UserDomain saved = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();
        KeycloakUserDomain kcUser = KeycloakUserDomain.builder().id(KEYCLOAK_ID).build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(keycloakUserProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(kcUser));
        when(userDataProvider.save(request)).thenReturn(saved);
        when(userTenantDataProvider.save(any(), any(), any())).thenReturn(
                UserTenantDomain.builder().roles(List.of("user")).build());
        when(userTenantDataProvider.findAllByUserId(any())).thenReturn(List.of());

        createUserUseCase.execute(request);

        verify(userTenantDataProvider).save(eq(USER_ID), eq(TENANT_ID), eq(List.of("user")));
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando keycloakId não existe no Keycloak")
    void deveLancarExcecaoQuandoKeycloakIdNaoExisteNoKeycloak() {
        UserDomain request = buildRequest();
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name("acervo").build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(keycloakUserProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> createUserUseCase.execute(request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(KEYCLOAK_ID);

        verify(userDataProvider, never()).save(any());
    }
}
