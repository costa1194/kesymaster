package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.ValidateTokenUseCase;
import br.com.costa.miguel.keymaster.domain.TokenResponse;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.TokenDtoMapper;
import br.com.costa.miguel.keymaster.infrastructure.config.SecurityConfig;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TokenController.class)
@Import(SecurityConfig.class)
class TokenControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private ValidateTokenUseCase validateTokenUseCase;
    @MockitoBean private TokenDtoMapper tokenDtoMapper;

    private static final String BEARER_TOKEN = "Bearer eyJhbGciOiJSUzI1NiJ9.fake.token";
    private static final String TENANT_NAME = "acervo";
    private static final UUID TENANT_ID = UUID.randomUUID();

    @Test
    @DisplayName("POST /auth/validate — deve retornar 200 com roles do tenant")
    void deveRetornar200ComRolesDoTenant() throws Exception {
        var domain = TokenValidationDomain.builder()
                .valid(true)
                .subject("kc-uuid-123")
                .username("miguel")
                .realmRoles(List.of("admin"))
                .tenantRoles(List.of("user"))
                .tenantId(TENANT_ID)
                .tenantName(TENANT_NAME)
                .tenantLinked(true)
                .build();

        var response = TokenResponse.builder()
                .valid(true)
                .subject("kc-uuid-123")
                .username("miguel")
                .realmRoles(List.of("admin"))
                .tenantRoles(List.of("user"))
                .tenantId(TENANT_ID)
                .tenantName(TENANT_NAME)
                .tenantLinked(true)
                .build();

        when(validateTokenUseCase.execute(anyString(), anyString())).thenReturn(domain);
        when(tokenDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(post("/auth/validate")
                        .with(jwt())
                        .header("Authorization", BEARER_TOKEN)
                        .header("X-Tenant-ID", TENANT_NAME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.username").value("miguel"))
                .andExpect(jsonPath("$.tenantName").value(TENANT_NAME))
                .andExpect(jsonPath("$.tenantRoles[0]").value("user"))
                .andExpect(jsonPath("$.realmRoles[0]").value("admin"))
                .andExpect(jsonPath("$.tenantLinked").value(true));
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 401 quando sem token de acesso")
    void deveRetornar401QuandoSemToken() throws Exception {
        mockMvc.perform(post("/auth/validate"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 401 quando token inválido")
    void deveRetornar401QuandoTokenInvalido() throws Exception {
        when(validateTokenUseCase.execute(anyString(), anyString()))
                .thenThrow(new JwtException("Token expirado"));

        mockMvc.perform(post("/auth/validate")
                        .with(jwt())
                        .header("Authorization", BEARER_TOKEN)
                        .header("X-Tenant-ID", TENANT_NAME))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 404 quando tenant não existe")
    void deveRetornar404QuandoTenantNaoExiste() throws Exception {
        when(validateTokenUseCase.execute(anyString(), anyString()))
                .thenThrow(new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_NAME, TENANT_NAME));

        mockMvc.perform(post("/auth/validate")
                        .with(jwt())
                        .header("Authorization", BEARER_TOKEN)
                        .header("X-Tenant-ID", TENANT_NAME))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /auth/validate — deve retornar 400 quando X-Tenant-ID ausente")
    void deveRetornar400QuandoTenantHeaderAusente() throws Exception {
        mockMvc.perform(post("/auth/validate")
                        .with(jwt())
                        .header("Authorization", BEARER_TOKEN))
                .andExpect(status().isBadRequest());
    }
}
