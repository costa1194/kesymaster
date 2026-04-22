package br.com.costa.miguel.keymaster.infrastructure.mapper;

import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * Converte UserDomain ↔ UserJpa.
 * <p>
 * Nota: a conversão de UserTenantJpa → UserTenantDomain foi extraída
 * para UserTenantJpaMapper — responsabilidade única por mapper.
 * O campo tenants do UserDomain é populado pelo DataProviderImpl
 * após buscar os vínculos separadamente.
 */
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserJpaMapper {

    public abstract UserJpa toJpa(UserDomain domain);

    public abstract UserDomain toDomain(UserJpa jpa);

    @AfterMapping
    void linkUserTenants(@MappingTarget UserJpa userJpa) {
        if (userJpa.getUserTenants() != null) {
            userJpa.getUserTenants().forEach(ut -> ut.setUser(userJpa));
        }
    }
}
