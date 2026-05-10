package br.com.costa.miguel.keymaster.entrypoints.rest.mapper;

import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.domain.TenantRequest;
import br.com.costa.miguel.keymaster.domain.TenantResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class TenantDtoMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    public abstract TenantDomain toDomain(TenantRequest request);

    public abstract TenantResponse toResponse(TenantDomain domain);
}
