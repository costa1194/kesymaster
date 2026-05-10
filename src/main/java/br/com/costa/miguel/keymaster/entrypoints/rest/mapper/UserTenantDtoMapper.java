package br.com.costa.miguel.keymaster.entrypoints.rest.mapper;

import br.com.costa.miguel.keymaster.domain.UserTenantDomain;
import br.com.costa.miguel.keymaster.domain.UserTenantResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserTenantDtoMapper {

    public abstract UserTenantResponse toResponse(UserTenantDomain domain);
}
