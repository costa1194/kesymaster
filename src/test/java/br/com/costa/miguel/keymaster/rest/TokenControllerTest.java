package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.ValidateTokenUseCase;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.TokenDtoMapper;
import br.com.costa.miguel.keymaster.infrastructure.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;  // Spring Boot 4 — pacote novo
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;  // Spring Boot 4 — substitui @MockBean
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do TokenController — Sprint 1.
 * <p>
 * TIPO: @WebMvcTest
 * <p>
 * MUDANÇAS Spring Boot 4:
 * - @WebMvcTest: import de org.springframework.boot.webmvc.test.autoconfigure
 * - @MockBean removido: substituído por @MockitoBean
 * import: org.springframework.test.context.bean.override.mockito.MockitoBean
 */
@WebMvcTest(TokenController.class)
@Import(SecurityConfig.class)
class TokenControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Spring Boot 4: @MockitoBean substitui @MockBean
    @MockitoBean
    private ValidateTokenUseCase validateTokenUseCase;

    // TokenDtoMapper também precisa ser mockado — é injetado no controller
    @MockitoBean
    private TokenDtoMapper tokenDtoMapper;

    private static final String BEARER_TOKEN = "Bearer eyJhbGciOiJSUzI1NiJ9.fake.token";

    @Test
    @DisplayName("POST /auth/validate — deve retornar 200 com dados do usuário quando token válido")
    void deveRetornar200ComDadosQuandoTokenValido() throws Exception {
        var domain = TokenValidationDomain.builder()
                .valid(true)
                .subject("keycloak-uuid-123")
                .username("admin")
                .email("admin@teste.com")
                .roles(List.of("admin", "user"))
                .build();

        when(validateTokenUseCase.execute(anyString())).thenReturn(domain);

        // TokenDtoMapper.toResponse() precisa retornar algo — sem isso NullPointerException
        var response = br.com.costa.miguel.keymaster.domain.TokenResponse.builder()
                .valid(true)
                .subject("keycloak-uuid-123")
                .username("admin")
                .email("admin@teste.com")
                .roles(List.of("admin", "user"))
                .build();
        when(tokenDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(post("/auth/validate")
                        .with(jwt())
                        .header("Authorization", BEARER_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.email").value("admin@teste.com"))
                .andExpect(jsonPath("$.subject").value("keycloak-uuid-123"))
                .andExpect(jsonPath("$.roles").isArray());
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 401 quando sem token de acesso")
    void deveRetornar401QuandoSemToken() throws Exception {
        mockMvc.perform(post("/auth/validate"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 401 quando token inválido ou expirado")
    void deveRetornar401QuandoTokenInvalido() throws Exception {
        when(validateTokenUseCase.execute(anyString()))
                .thenThrow(new JwtException("Token expirado"));

        mockMvc.perform(post("/auth/validate")
                        .with(jwt())
                        .header("Authorization", BEARER_TOKEN))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 400 quando header Authorization ausente")
    void deveRetornar400QuandoHeaderAusente() throws Exception {
        mockMvc.perform(post("/auth/validate")
                        .with(jwt()))
                .andExpect(status().isBadRequest());
    }
}