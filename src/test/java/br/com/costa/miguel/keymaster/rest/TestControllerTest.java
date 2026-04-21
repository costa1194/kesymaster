package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.infrastructure.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;  // Spring Boot 4 — pacote novo
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes do TestController — Sprint 0.
 * <p>
 * TIPO: @WebMvcTest
 * <p>
 * MUDANÇA Spring Boot 4:
 * - @WebMvcTest agora está em org.springframework.boot.webmvc.test.autoconfigure
 * - @MockBean foi removido — usar @MockitoBean (não necessário aqui pois o
 * TestController não tem dependências injetadas)
 */
@WebMvcTest(TestController.class)
@Import(SecurityConfig.class)
class TestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /api/test — deve retornar 200 quando token JWT válido")
    void deveRetornar200QuandoTokenValido() throws Exception {
        mockMvc.perform(get("/api/test")
                        .with(jwt().jwt(j -> j.subject("admin"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/test — deve retornar 401 quando sem token")
    void deveRetornar401QuandoSemToken() throws Exception {
        mockMvc.perform(get("/api/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/test/roles — deve retornar as roles mapeadas corretamente")
    void deveRetornarRolesDoToken() throws Exception {
        mockMvc.perform(get("/api/test/roles")
                        .with(jwt()
                                .jwt(j -> j
                                        .subject("admin")
                                        .claim("realm_access", Map.of(
                                                "roles", List.of("admin", "user")
                                        )))
                                .authorities(
                                        new SimpleGrantedAuthority("ROLE_admin"),
                                        new SimpleGrantedAuthority("ROLE_user")
                                )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.roles").isArray());
    }

    @Test
    @DisplayName("GET /api/test/claims — deve retornar claims do JWT")
    void deveRetornarClaimsDoToken() throws Exception {
        mockMvc.perform(get("/api/test/claims")
                        .with(jwt().jwt(j -> j
                                .subject("admin")
                                .claim("email", "admin@teste.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sub").value("admin"))
                .andExpect(jsonPath("$.email").value("admin@teste.com"));
    }
}