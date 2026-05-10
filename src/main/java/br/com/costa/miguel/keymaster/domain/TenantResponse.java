package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa}
 *
 * Saída HTTP dos endpoints de tenant.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TenantResponse {

    private UUID id;
    private String name;
    private String clientId;
    private Boolean active;
}
