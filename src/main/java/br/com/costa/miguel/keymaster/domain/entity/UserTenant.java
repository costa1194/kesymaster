package br.com.costa.miguel.keymaster.domain.entity;

import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for {@link UserTenantJpa}
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserTenant {

    private List<String> roles;
    private LocalDateTime grantedAt;
}