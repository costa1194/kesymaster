package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.CreateTenantUseCase;
import br.com.costa.miguel.keymaster.application.usecase.GetTenantUseCase;
import br.com.costa.miguel.keymaster.application.usecase.ListTenantsUseCase;
import br.com.costa.miguel.keymaster.application.usecase.UpdateTenantStatusUseCase;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.TenantResponse;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.TenantDtoMapper;
import br.com.costa.miguel.keymaster.infrastructure.config.SecurityConfig;
import br.com.costa.miguel.keymaster.infrastructure.exception.AlreadyExistsException;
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

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TenantController.class)
@Import(SecurityConfig.class)
class TenantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateTenantUseCase createTenantUseCase;
    @MockitoBean
    private GetTenantUseCase getTenantUseCase;
    @MockitoBean
    private ListTenantsUseCase listTenantsUseCase;
    @MockitoBean
    private UpdateTenantStatusUseCase updateTenantStatusUseCase;
    @MockitoBean
    private TenantDtoMapper tenantDtoMapper;

    private static final UUID TENANT_ID = UUID.randomUUID();

    private TenantResponse buildResponse() {
        return TenantResponse.builder()
                .id(TENANT_ID)
                .name("acervo")
                .clientId("acervo-client")
                .active(true)
                .build();
    }

    // ── POST /tenants ────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /tenants — deve retornar 201 quando admin cria tenant")
    void deveCriarTenantComoAdmin() throws Exception {
        TenantDomain domain = TenantDomain.builder().build();
        TenantResponse response = buildResponse();

        when(tenantDtoMapper.toDomain(any())).thenReturn(domain);
        when(createTenantUseCase.execute(domain)).thenReturn(domain);
        when(tenantDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(post("/tenants")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "acervo", "clientId": "acervo-client"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("acervo"))
                .andExpect(jsonPath("$.id").value(TENANT_ID.toString()));
    }

    @Test
    @DisplayName("POST /tenants — deve retornar 403 quando usuário não é admin")
    void deveRetornar403QuandoNaoAdmin() throws Exception {
        mockMvc.perform(post("/tenants")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "acervo", "clientId": "acervo-client"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /tenants — deve retornar 401 quando sem token")
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(post("/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /tenants — deve retornar 409 quando name já existe")
    void deveRetornar409QuandoNameJaExiste() throws Exception {
        when(tenantDtoMapper.toDomain(any())).thenReturn(TenantDomain.builder().build());
        when(createTenantUseCase.execute(any()))
                .thenThrow(new AlreadyExistsException(
                        ErrorMessages.TENANT_ALREADY_EXISTS_NAME, "acervo"));

        mockMvc.perform(post("/tenants")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "acervo", "clientId": "acervo-client"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /tenants — deve retornar 400 quando body inválido")
    void deveRetornar400QuandoBodyInvalido() throws Exception {
        mockMvc.perform(post("/tenants")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": ""}
                                """))
                .andExpect(status().isBadRequest());
    }

    // ── GET /tenants/{id} ────────────────────────────────────────────────

    @Test
    @DisplayName("GET /tenants/{id} — deve retornar 200 com dados do tenant")
    void deveBuscarTenantPorId() throws Exception {
        TenantDomain domain = TenantDomain.builder().id(TENANT_ID).build();
        TenantResponse response = buildResponse();

        when(getTenantUseCase.execute(TENANT_ID)).thenReturn(domain);
        when(tenantDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(get("/tenants/{id}", TENANT_ID)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(TENANT_ID.toString()))
                .andExpect(jsonPath("$.name").value("acervo"));
    }

    @Test
    @DisplayName("GET /tenants/{id} — deve retornar 404 quando tenant não existe")
    void deveRetornar404QuandoTenantNaoExiste() throws Exception {
        when(getTenantUseCase.execute(TENANT_ID))
                .thenThrow(new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, TENANT_ID));

        mockMvc.perform(get("/tenants/{id}", TENANT_ID)
                        .with(jwt()))
                .andExpect(status().isNotFound());
    }

    // ── GET /tenants ─────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /tenants — deve retornar lista de tenants ativos")
    void deveListarTenantsAtivos() throws Exception {
        TenantDomain domain = TenantDomain.builder().id(TENANT_ID).build();
        TenantResponse response = buildResponse();

        when(listTenantsUseCase.execute()).thenReturn(List.of(domain));
        when(tenantDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(get("/tenants")
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].name").value("acervo"));
    }

    @Test
    @DisplayName("GET /tenants — deve retornar lista vazia quando não há tenants ativos")
    void deveRetornarListaVaziaQuandoSemTenants() throws Exception {
        when(listTenantsUseCase.execute()).thenReturn(List.of());

        mockMvc.perform(get("/tenants")
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    // ── PATCH /tenants/{id}/status ────────────────────────────────────────

    @Test
    @DisplayName("PATCH /tenants/{id}/status — deve retornar 200 ao desativar tenant")
    void deveAtualizarStatusDoTenant() throws Exception {
        TenantDomain domain = TenantDomain.builder().id(TENANT_ID).active(false).build();
        TenantResponse response = buildResponse();
        response.setActive(false);

        when(updateTenantStatusUseCase.execute(TENANT_ID, false)).thenReturn(domain);
        when(tenantDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(patch("/tenants/{id}/status", TENANT_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"active": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    @DisplayName("PATCH /tenants/{id}/status — deve retornar 403 quando não é admin")
    void deveRetornar403AoAtualizarStatusSemAdmin() throws Exception {
        mockMvc.perform(patch("/tenants/{id}/status", TENANT_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"active": false}
                                """))
                .andExpect(status().isForbidden());
    }
}
