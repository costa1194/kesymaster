package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.CreateUserUseCase;
import br.com.costa.miguel.keymaster.application.usecase.GetUserUseCase;
import br.com.costa.miguel.keymaster.application.usecase.UpdateUserStatusUseCase;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserResponse;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.UserDtoMapper;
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

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private CreateUserUseCase createUserUseCase;
    @MockitoBean private GetUserUseCase getUserUseCase;
    @MockitoBean private UpdateUserStatusUseCase updateUserStatusUseCase;
    @MockitoBean private UserDtoMapper userDtoMapper;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID TENANT_ID = UUID.randomUUID();

    private UserResponse buildResponse() {
        return UserResponse.builder()
                .id(USER_ID)
                .username("miguel")
                .email("miguel@teste.com")
                .keycloakId("kc-uuid-123")
                .active(true)
                .tenants(List.of())
                .build();
    }

    @Test
    @DisplayName("POST /users — deve retornar 201 quando usuário criado com sucesso")
    void deveCriarUsuarioERetornar201() throws Exception {
        UserDomain domain = UserDomain.builder().build();
        UserResponse response = buildResponse();

        when(userDtoMapper.toDomain(any())).thenReturn(domain);
        when(createUserUseCase.execute(domain)).thenReturn(domain);
        when(userDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(post("/users")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "keycloakId": "kc-uuid-123",
                                  "username": "miguel",
                                  "email": "miguel@teste.com",
                                  "tenantId": "%s"
                                }
                                """.formatted(TENANT_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("miguel"))
                .andExpect(jsonPath("$.id").value(USER_ID.toString()));
    }

    @Test
    @DisplayName("POST /users — deve retornar 409 quando keycloakId já cadastrado")
    void deveRetornar409QuandoUsuarioJaExiste() throws Exception {
        when(userDtoMapper.toDomain(any())).thenReturn(UserDomain.builder().build());
        when(createUserUseCase.execute(any()))
                .thenThrow(new AlreadyExistsException(ErrorMessages.USER_ALREADY_EXISTS, "kc-uuid-123"));

        mockMvc.perform(post("/users")
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "keycloakId": "kc-uuid-123",
                                  "username": "miguel",
                                  "email": "miguel@teste.com",
                                  "tenantId": "%s"
                                }
                                """.formatted(TENANT_ID)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /users — deve retornar 401 quando sem token")
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /users/{id} — deve retornar 200 com dados do usuário")
    void deveBuscarUsuarioPorId() throws Exception {
        UserDomain domain = UserDomain.builder().id(USER_ID).build();
        UserResponse response = buildResponse();

        when(getUserUseCase.execute(USER_ID)).thenReturn(domain);
        when(userDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(get("/users/{id}", USER_ID)
                        .with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(USER_ID.toString()))
                .andExpect(jsonPath("$.username").value("miguel"));
    }

    @Test
    @DisplayName("GET /users/{id} — deve retornar 404 quando usuário não encontrado")
    void deveRetornar404QuandoUsuarioNaoEncontrado() throws Exception {
        when(getUserUseCase.execute(USER_ID))
                .thenThrow(new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, USER_ID));

        mockMvc.perform(get("/users/{id}", USER_ID)
                        .with(jwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PATCH /users/{id}/status — deve retornar 200 ao atualizar status")
    void deveAtualizarStatusDoUsuario() throws Exception {
        UserDomain domain = UserDomain.builder().id(USER_ID).active(false).build();
        UserResponse response = buildResponse();
        response.setActive(false);

        when(updateUserStatusUseCase.execute(USER_ID, false)).thenReturn(domain);
        when(userDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(patch("/users/{id}/status", USER_ID)
                        .with(jwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"active": false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }
}
