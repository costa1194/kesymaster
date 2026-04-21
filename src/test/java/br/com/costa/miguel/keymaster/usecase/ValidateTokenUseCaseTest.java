package br.com.costa.miguel.keymaster.usecase;

import br.com.costa.miguel.keymaster.application.usecase.ValidateTokenUseCase;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Testes unitários do ValidateTokenUseCase — Sprint 1.
 * <p>
 * TIPO: teste unitário puro (sem @SpringBootTest, sem contexto Spring).
 * <p>
 * Por que unitário aqui?
 * O use case tem lógica própria: extrai claims específicos do JWT, monta o Domain,
 * trata ausência de realm_access. Essa lógica merece cobertura isolada.
 * Com Mockito controlamos exatamente o que o JwtDecoder devolve —
 * não dependemos do Keycloak estar no ar.
 * <p>
 * O que NÃO testamos aqui:
 * - Se o token tem assinatura válida (responsabilidade do JwtDecoder/Spring)
 * - Se o endpoint HTTP responde corretamente (responsabilidade do TokenControllerTest)
 */
@ExtendWith(MockitoExtension.class)
class ValidateTokenUseCaseTest {

    @Mock
    private JwtDecoder jwtDecoder;

    @InjectMocks
    private ValidateTokenUseCase validateTokenUseCase;

    private static final String RAW_TOKEN = "eyJhbGciOiJSUzI1NiJ9.fake.token";

    private Jwt buildJwt(Map<String, Object> extraClaims) {
        var builder = Jwt.withTokenValue(RAW_TOKEN)
                .header("alg", "RS256")
                .subject("keycloak-uuid-123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("preferred_username", "admin")
                .claim("email", "admin@teste.com");

        extraClaims.forEach(builder::claim);
        return builder.build();
    }

    @Test
    @DisplayName("execute — deve retornar TokenValidationDomain com dados do JWT quando token válido")
    void deveRetornarDadosDoTokenQuandoValido() {
        Jwt jwt = buildJwt(Map.of(
                "realm_access", Map.of("roles", List.of("admin", "user"))
        ));
        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);

        TokenValidationDomain result = validateTokenUseCase.execute(RAW_TOKEN);

        assertThat(result.isValid()).isTrue();
        assertThat(result.getSubject()).isEqualTo("keycloak-uuid-123");
        assertThat(result.getUsername()).isEqualTo("admin");
        assertThat(result.getEmail()).isEqualTo("admin@teste.com");
        assertThat(result.getRoles()).containsExactlyInAnyOrder("admin", "user");
    }

    @Test
    @DisplayName("execute — deve retornar roles vazias quando realm_access ausente no token")
    void deveRetornarRolesVaziasQuandoRealmAccessAusente() {
        Jwt jwt = buildJwt(Map.of());
        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);

        TokenValidationDomain result = validateTokenUseCase.execute(RAW_TOKEN);

        assertThat(result.getRoles()).isEmpty();
        assertThat(result.isValid()).isTrue();
    }

    @Test
    @DisplayName("execute — deve retornar roles vazias quando realm_access existe mas sem roles")
    void deveRetornarRolesVaziasQuandoRolesAusenteNoRealmAccess() {
        Jwt jwt = buildJwt(Map.of("realm_access", Map.of()));
        when(jwtDecoder.decode(RAW_TOKEN)).thenReturn(jwt);

        TokenValidationDomain result = validateTokenUseCase.execute(RAW_TOKEN);

        assertThat(result.getRoles()).isEmpty();
    }

    @Test
    @DisplayName("execute — deve propagar JwtException quando token inválido ou expirado")
    void devePropagaExcecaoQuandoTokenInvalido() {
        when(jwtDecoder.decode(RAW_TOKEN)).thenThrow(new JwtException("Token expirado"));

        assertThatThrownBy(() -> validateTokenUseCase.execute(RAW_TOKEN))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("Token expirado");
    }

    @Test
    @DisplayName("execute — deve propagar JwtException quando token mal formado")
    void devePropagaExcecaoQuandoTokenMalFormado() {
        when(jwtDecoder.decode("token.invalido")).thenThrow(new JwtException("Malformed token"));

        assertThatThrownBy(() -> validateTokenUseCase.execute("token.invalido"))
                .isInstanceOf(JwtException.class);
    }
}
