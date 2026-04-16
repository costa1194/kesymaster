package br.com.costa.miguel.keymaster.domain.entity;

import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * DTO for {@link UserJpa}
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class User {

    private UUID id;
    private String username;
    private String email;
    private String keycloakId;
    private Set<UserTenant> userTenants = new LinkedHashSet<>();
}