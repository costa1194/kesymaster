package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.AssignUserTenantRolesUseCase;
import br.com.costa.miguel.keymaster.application.usecase.GetUserTenantsUseCase;
import br.com.costa.miguel.keymaster.application.usecase.RemoveUserTenantUseCase;
import br.com.costa.miguel.keymaster.domain.UserTenantResponse;
import br.com.costa.miguel.keymaster.domain.UserTenantRolesRequest;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.UserTenantDtoMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
public class UserTenantController {

    private final AssignUserTenantRolesUseCase assignUserTenantRolesUseCase;
    private final GetUserTenantsUseCase getUserTenantsUseCase;
    private final RemoveUserTenantUseCase removeUserTenantUseCase;
    private final UserTenantDtoMapper userTenantDtoMapper;

    @PostMapping("/tenants/{tenantId}/users/{userId}/roles")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<UserTenantResponse> assignRoles(
            @PathVariable UUID tenantId,
            @PathVariable UUID userId,
            @RequestBody @Valid UserTenantRolesRequest request) {
        log.info("POST para atribuir roles ao usuário no tenant - tenantId={}, userId={}, roles={}", tenantId, userId, request.getRoles());
        return ResponseEntity.ok(
                userTenantDtoMapper.toResponse(
                        assignUserTenantRolesUseCase.execute(userId, tenantId, request.getRoles())));
    }

    @GetMapping("/users/{id}/tenants")
    public ResponseEntity<List<UserTenantResponse>> getUserTenants(@PathVariable UUID id) {
        log.info("GET para listar tenants do usuário - userId={}", id);
        return ResponseEntity.ok(
                getUserTenantsUseCase.execute(id)
                        .stream()
                        .map(userTenantDtoMapper::toResponse)
                        .toList());
    }

    @DeleteMapping("/tenants/{tenantId}/users/{userId}")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<Void> removeUserTenant(
            @PathVariable UUID tenantId,
            @PathVariable UUID userId) {
        log.info("DELETE para remover usuário do tenant - tenantId={}, userId={}", tenantId, userId);
        removeUserTenantUseCase.execute(userId, tenantId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
