package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.application.dataprovider.UserTenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.TenantNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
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
class ValidateTokenUseCaseTest {

    @Mock private JwtDecoder jwtDecoder;
    @Mock private UserDataProvider userDataProvider;
    @Mock private TenantDataProvider tenantDataProvider;
    @Mock private UserTenantDataProvider userTenantDataProvider;

    @InjectMocks
    private ValidateTokenUseCase validateTokenUseCase;

    private static final String RAW_TOKEN = "eyJhbGciOiJSUzI1NiJ9.fake.token";
    private static final String TENANT_NAME = "acervo";
    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();
    private static final String KEYCLOAK_ID = "kc-uuid-123";

    private Jwt buildJwt(Map<String, Object> extraClaims) {
        var builder = Jwt.withTokenValue(RAW_TOKEN)
                .header("alg", "RS256")
                .subject(KEYCLOAK_ID)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("preferred_username", "miguel")
                .claim("email", "miguel@teste.com");
        extraClaims.forEach(builder::claim);
        return builder.build();
    }

    @Test
    @DisplayName("execute — deve retornar dados completos quando usuário e vínculo existem")
    void deveRetornarDadosCompletosQuandoUsuarioEVinculoExistem() {
        // Arrange
        Jwt jwt = buildJwt(Map.of("realm_access", Map.of("roles", List.of("admin"))));
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name(TENANT_NAME).build();
        UserDomain user = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();
        UserTenantDomain link = UserTenantDomain.builder()
                .tenantId(TENANT_ID).roles(List.of("user")).build();

        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);
        when(tenantDataProvider.findByName(TENANT_NAME)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(user));
        when(userTenantDataProvider.findByUserIdAndTenantId(USER_ID, TENANT_ID))
                .thenReturn(Optional.of(link));

        // Act
        TokenValidationDomain result = validateTokenUseCase.execute(RAW_TOKEN, TENANT_NAME);

        // Assert
        assertThat(result.isValid()).isTrue();
        assertThat(result.getUsername()).isEqualTo("miguel");
        assertThat(result.getRealmRoles()).containsExactly("admin");
        assertThat(result.getTenantRoles()).containsExactly("user");
        assertThat(result.getTenantName()).isEqualTo(TENANT_NAME);
        assertThat(result.isTenantLinked()).isTrue();
        verify(userTenantDataProvider, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("execute — deve auto-registrar usuário quando não existe localmente")
    void deveAutoRegistrarUsuarioQuandoNaoExisteLocalmente() {
        // Arrange
        Jwt jwt = buildJwt(Map.of());
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name(TENANT_NAME).build();
        UserDomain newUser = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();
        UserTenantDomain link = UserTenantDomain.builder()
                .tenantId(TENANT_ID).roles(List.of("user")).build();

        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);
        when(tenantDataProvider.findByName(TENANT_NAME)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(userDataProvider.save(any())).thenReturn(newUser);
        when(userTenantDataProvider.findByUserIdAndTenantId(USER_ID, TENANT_ID))
                .thenReturn(Optional.empty());
        when(userTenantDataProvider.save(USER_ID, TENANT_ID, List.of("user")))
                .thenReturn(link);

        // Act
        TokenValidationDomain result = validateTokenUseCase.execute(RAW_TOKEN, TENANT_NAME);

        // Assert
        assertThat(result.isValid()).isTrue();
        assertThat(result.isTenantLinked()).isFalse(); // vínculo era novo
        verify(userDataProvider).save(any());
        verify(userTenantDataProvider).save(eq(USER_ID), eq(TENANT_ID), eq(List.of("user")));
    }

    @Test
    @DisplayName("execute — deve criar vínculo automático quando usuário existe mas sem tenant")
    void deveCriarVinculoQuandoUsuarioExisteSemTenant() {
        // Arrange
        Jwt jwt = buildJwt(Map.of());
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name(TENANT_NAME).build();
        UserDomain user = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();
        UserTenantDomain newLink = UserTenantDomain.builder()
                .tenantId(TENANT_ID).roles(List.of("user")).build();

        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);
        when(tenantDataProvider.findByName(TENANT_NAME)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.of(user));
        when(userTenantDataProvider.findByUserIdAndTenantId(USER_ID, TENANT_ID))
                .thenReturn(Optional.empty());
        when(userTenantDataProvider.save(USER_ID, TENANT_ID, List.of("user")))
                .thenReturn(newLink);

        // Act
        TokenValidationDomain result = validateTokenUseCase.execute(RAW_TOKEN, TENANT_NAME);

        // Assert
        assertThat(result.getTenantRoles()).containsExactly("user");
        assertThat(result.isTenantLinked()).isFalse();
        verify(userTenantDataProvider).save(eq(USER_ID), eq(TENANT_ID), eq(List.of("user")));
    }

    @Test
    @DisplayName("execute — deve lançar TenantNotFoundException quando tenant não existe")
    void deveLancarExcecaoQuandoTenantNaoExiste() {
        // Arrange
        Jwt jwt = buildJwt(Map.of());
        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);
        when(tenantDataProvider.findByName(TENANT_NAME)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> validateTokenUseCase.execute(RAW_TOKEN, TENANT_NAME))
                .isInstanceOf(TenantNotFoundException.class)
                .hasMessageContaining(TENANT_NAME);
    }

    @Test
    @DisplayName("execute — deve propagar JwtException quando token inválido")
    void devePropagaExcecaoQuandoTokenInvalido() {
        // Arrange
        when(jwtDecoder.decode(RAW_TOKEN)).thenThrow(new JwtException("Token expirado"));

        // Act & Assert
        assertThatThrownBy(() -> validateTokenUseCase.execute(RAW_TOKEN, TENANT_NAME))
                .isInstanceOf(JwtException.class);
    }
}
