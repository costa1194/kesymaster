package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.AssignUserTenantRolesUseCase;
import br.com.costa.miguel.keymaster.application.usecase.GetUserTenantsUseCase;
import br.com.costa.miguel.keymaster.application.usecase.RemoveUserTenantUseCase;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantResponse;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.UserTenantDtoMapper;
import br.com.costa.miguel.keymaster.infrastructure.config.SecurityConfig;
import br.com.costa.miguel.keymaster.infrastructure.exception.ErrorMessages;
import br.com.costa.miguel.keymaster.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserTenantController.class)
@Import(SecurityConfig.class)
class UserTenantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignUserTenantRolesUseCase assignUserTenantRolesUseCase;
    @MockitoBean
    private GetUserTenantsUseCase getUserTenantsUseCase;
    @MockitoBean
    private RemoveUserTenantUseCase removeUserTenantUseCase;
    @MockitoBean
    private UserTenantDtoMapper userTenantDtoMapper;

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    private UserTenantResponse buildResponse(List<String> roles) {
        return UserTenantResponse.builder()
                .userId(USER_ID)
                .tenantId(TENANT_ID)
                .tenantName("acervo")
                .roles(roles)
                .grantedAt(LocalDateTime.now())
                .build();
    }

    // ── POST /tenants/{tenantId}/users/{userId}/roles ─────────────────────

    @Test
    @DisplayName("POST roles — deve retornar 200 com vínculo atualizado")
    void deveRetornar200AoAdicionarRoles() throws Exception {
        UserTenantDomain domain = UserTenantDomain.builder()
                .tenantId(TENANT_ID).roles(List.of("user", "editor")).build();
        UserTenantResponse response = buildResponse(List.of("user", "editor"));

        when(assignUserTenantRolesUseCase.execute(eq(USER_ID), eq(TENANT_ID), any()))
                .thenReturn(domain);
        when(userTenantDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(post("/tenants/{tenantId}/users/{userId}/roles", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["editor"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantName").value("acervo"))
                .andExpect(jsonPath("$.roles").isArray())
                .andExpect(jsonPath("$.roles.length()").value(2));
    }

    @Test
    @DisplayName("POST roles — deve retornar 403 quando não é admin")
    void deveRetornar403AoAdicionarRolesSemAdmin() throws Exception {
        mockMvc.perform(post("/tenants/{tenantId}/users/{userId}/roles", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["editor"]}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST roles — deve retornar 404 quando tenant não existe")
    void deveRetornar404QuandoTenantNaoExiste() throws Exception {
        when(assignUserTenantRolesUseCase.execute(eq(USER_ID), eq(TENANT_ID), any()))
                .thenThrow(new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, TENANT_ID));

        mockMvc.perform(post("/tenants/{tenantId}/users/{userId}/roles", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["editor"]}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST roles — deve retornar 404 quando usuário não existe")
    void deveRetornar404QuandoUsuarioNaoExiste() throws Exception {
        when(assignUserTenantRolesUseCase.execute(eq(USER_ID), eq(TENANT_ID), any()))
                .thenThrow(new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, USER_ID));

        mockMvc.perform(post("/tenants/{tenantId}/users/{userId}/roles", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["editor"]}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST roles — deve retornar 404 quando vínculo não existe")
    void deveRetornar404QuandoVinculoNaoExiste() throws Exception {
        when(assignUserTenantRolesUseCase.execute(eq(USER_ID), eq(TENANT_ID), any()))
                .thenThrow(new NotFoundException(ErrorMessages.USER_TENANT_LINK_NOT_FOUND, USER_ID, TENANT_ID));

        mockMvc.perform(post("/tenants/{tenantId}/users/{userId}/roles", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roles": ["editor"]}
                                """))
                .andExpect(status().isNotFound());
    }

    // ── GET /users/{id}/tenants ───────────────────────────────────────────

    @Test
    @DisplayName("GET /users/{id}/tenants — deve retornar lista de vínculos")
    void deveRetornarListaDeVinculos() throws Exception {
        UserTenantDomain domain1 = UserTenantDomain.builder()
                .tenantId(TENANT_ID).tenantName("acervo").roles(List.of("user", "editor")).build();
        UserTenantDomain domain2 = UserTenantDomain.builder()
                .tenantId(UUID.randomUUID()).tenantName("constructor").roles(List.of("user")).build();
        UserTenantResponse response1 = buildResponse(List.of("user", "editor"));
        UserTenantResponse response2 = UserTenantResponse.builder()
                .tenantName("constructor").roles(List.of("user")).build();

        when(getUserTenantsUseCase.execute(USER_ID)).thenReturn(List.of(domain1, domain2));
        when(userTenantDtoMapper.toResponse(domain1)).thenReturn(response1);
        when(userTenantDtoMapper.toResponse(domain2)).thenReturn(response2);

        mockMvc.perform(get("/users/{id}/tenants", USER_ID)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tenantName").value("acervo"))
                .andExpect(jsonPath("$[1].tenantName").value("constructor"));
    }

    @Test
    @DisplayName("GET /users/{id}/tenants — deve retornar lista vazia quando sem vínculos")
    void deveRetornarListaVaziaQuandoSemVinculos() throws Exception {
        when(getUserTenantsUseCase.execute(USER_ID)).thenReturn(List.of());

        mockMvc.perform(get("/users/{id}/tenants", USER_ID)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @DisplayName("GET /users/{id}/tenants — deve retornar 404 quando usuário não existe")
    void deveRetornar404QuandoUsuarioNaoExisteAoBuscarTenants() throws Exception {
        when(getUserTenantsUseCase.execute(USER_ID))
                .thenThrow(new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, USER_ID));

        mockMvc.perform(get("/users/{id}/tenants", USER_ID)
                        .with(jwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /users/{id}/tenants — deve retornar 401 quando sem token")
    void deveRetornar401SemTokenAoBuscarTenants() throws Exception {
        mockMvc.perform(get("/users/{id}/tenants", USER_ID))
                .andExpect(status().isUnauthorized());
    }

    // ── DELETE /tenants/{tenantId}/users/{userId} ─────────────────────────

    @Test
    @DisplayName("DELETE — deve retornar 204 ao remover vínculo com sucesso")
    void deveRetornar204AoRemoverVinculo() throws Exception {
        mockMvc.perform(delete("/tenants/{tenantId}/users/{userId}", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE — deve retornar 403 quando não é admin")
    void deveRetornar403AoRemoverSemAdmin() throws Exception {
        mockMvc.perform(delete("/tenants/{tenantId}/users/{userId}", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE — deve retornar 404 quando vínculo não existe")
    void deveRetornar404QuandoVinculoNaoExisteAoRemover() throws Exception {
        doThrow(new NotFoundException(ErrorMessages.USER_TENANT_LINK_NOT_FOUND, USER_ID, TENANT_ID))
                .when(removeUserTenantUseCase).execute(USER_ID, TENANT_ID);

        mockMvc.perform(delete("/tenants/{tenantId}/users/{userId}", TENANT_ID, USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE — deve retornar 401 quando sem token")
    void deveRetornar401SemTokenAoRemover() throws Exception {
        mockMvc.perform(delete("/tenants/{tenantId}/users/{userId}", TENANT_ID, USER_ID))
                .andExpect(status().isUnauthorized());
    }
}