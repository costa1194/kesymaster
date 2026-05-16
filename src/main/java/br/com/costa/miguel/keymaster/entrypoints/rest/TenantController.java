package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.CreateTenantUseCase;
import br.com.costa.miguel.keymaster.application.usecase.GetTenantUseCase;
import br.com.costa.miguel.keymaster.application.usecase.ListTenantsUseCase;
import br.com.costa.miguel.keymaster.application.usecase.UpdateTenantStatusUseCase;
import br.com.costa.miguel.keymaster.domain.TenantRequest;
import br.com.costa.miguel.keymaster.domain.TenantResponse;
import br.com.costa.miguel.keymaster.domain.TenantStatusRequest;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.TenantDtoMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final CreateTenantUseCase createTenantUseCase;
    private final GetTenantUseCase getTenantUseCase;
    private final ListTenantsUseCase listTenantsUseCase;
    private final UpdateTenantStatusUseCase updateTenantStatusUseCase;
    private final TenantDtoMapper tenantDtoMapper;

    // Apenas admins podem criar tenants — ver SecurityConfig @EnableMethodSecurity
    @PostMapping
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<TenantResponse> create(@RequestBody @Valid TenantRequest request) {
        log.info("POST para criar tenant - name={}, clientId={}", request.getName(), request.getClientId());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(tenantDtoMapper.toResponse(
                        createTenantUseCase.execute(
                                tenantDtoMapper.toDomain(request))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TenantResponse> findById(@PathVariable UUID id) {
        log.info("GET para buscar tenant - id={}", id);
        return ResponseEntity.ok(
                tenantDtoMapper.toResponse(
                        getTenantUseCase.execute(id)));
    }

    @GetMapping
    public ResponseEntity<List<TenantResponse>> listActive() {
        log.info("GET para listar tenants ativos");
        return ResponseEntity.ok(
                listTenantsUseCase.execute()
                        .stream()
                        .map(tenantDtoMapper::toResponse)
                        .toList());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('admin')")
    public ResponseEntity<TenantResponse> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid TenantStatusRequest request) {
        log.info("PATCH para atualizar status do tenant - id={}, active={}", id, request.getActive());
        return ResponseEntity.ok(
                tenantDtoMapper.toResponse(
                        updateTenantStatusUseCase.execute(id, request.getActive())));
    }
}
