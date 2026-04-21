package br.com.costa.miguel.keymaster.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDomain {

    private UUID id;
    private String username;
    private String email;
    private String keycloakId;
    private Boolean active;
    private Set<UserTenantDomain> userTenantDomains;
}