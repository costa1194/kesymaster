package br.com.costa.miguel.keymaster.entrypoints.rest.mapper;

import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.domain.UserRequest;
import br.com.costa.miguel.keymaster.domain.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserDtoMapper {

    // Request → Domain: tenantId vem do request para o domain
    // O campo tenants (lista) não existe no request — ignorado
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "tenants", ignore = true)
    public abstract UserDomain toDomain(UserRequest request);

    // Domain → Response
    public abstract UserResponse toResponse(UserDomain domain);
}
