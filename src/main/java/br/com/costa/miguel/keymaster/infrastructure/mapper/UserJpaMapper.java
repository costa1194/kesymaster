package br.com.costa.miguel.keymaster.infrastructure.mapper;

import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING)
public abstract class UserJpaMapper {

    public abstract UserJpa toJpa(UserDomain domain);

    public abstract UserDomain toDomain(UserJpa jpa);

    // Mapeia UserTenantJpa → UserTenantDomain extraindo os campos do tenant e do id composto
    @Mapping(source = "id.tenantId", target = "tenantId")
    @Mapping(source = "tenant.name", target = "tenantName")
    public abstract UserTenantDomain toTenantDomain(UserTenantJpa jpa);

    /**
     * Após montar o UserJpa, garante que cada UserTenantJpa aponte de volta
     * para o UserJpa pai. Necessário para o JPA persistir o relacionamento bidirecional.
     */
    @AfterMapping
    void linkUserTenants(@MappingTarget UserJpa userJpa) {
        if (userJpa.getUserTenants() != null) {
            userJpa.getUserTenants().forEach(ut -> ut.setUser(userJpa));
        }
    }
}