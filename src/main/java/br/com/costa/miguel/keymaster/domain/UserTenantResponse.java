package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa}
 *
 * Saída HTTP dos endpoints de vínculo usuário-tenant.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserTenantResponse {

    private UUID userId;
    private UUID tenantId;
    private String tenantName;
    private List<String> roles;
    private LocalDateTime grantedAt;
}
