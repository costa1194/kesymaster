package br.com.costa.miguel.keymaster.infrastructure.mapper;

import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * Converte UserDomain ↔ UserJpa.
 * <p>
 * O campo `tenants` (List<UserTenantDomain>) não é mapeado aqui — é populado
 * separadamente pelo DataProviderImpl após buscar os vínculos via UserTenantDataProvider.
 * Isso evita a necessidade de uses = {UserTenantJpaMapper.class} e mantém
 * a responsabilidade de cada mapper isolada.
 * <p>
 * O campo `tenantId` do UserDomain é um campo de transporte do request
 * e não existe em UserJpa — também ignorado.
 */
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserJpaMapper {

    @Mapping(target = "userTenants", ignore = true)
    public abstract UserJpa toJpa(UserDomain domain);

    @Mapping(target = "tenants", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    public abstract UserDomain toDomain(UserJpa jpa);

    @AfterMapping
    void linkUserTenants(@MappingTarget UserJpa userJpa) {
        if (userJpa.getUserTenants() != null) {
            userJpa.getUserTenants().forEach(ut -> ut.setUser(userJpa));
        }
    }
}