package br.com.costa.miguel.keymaster.infrastructure.mapper;

import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserTenantJpaMapper {

    @Mapping(source = "id.userId", target = "userId")
    @Mapping(source = "id.tenantId", target = "tenantId")
    @Mapping(source = "tenant.name", target = "tenantName")
    public abstract UserTenantDomain toDomain(UserTenantJpa jpa);
}
