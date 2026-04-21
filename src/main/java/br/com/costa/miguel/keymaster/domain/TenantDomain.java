package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TenantDomain implements Serializable {

    private UUID id;
    private String name;
    private String clientId;
    private Boolean active;
}