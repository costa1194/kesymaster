package br.com.costa.miguel.keymaster.entrypoints.rest.mapper;

import br.com.costa.miguel.keymaster.domain.TokenResponse;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Converte TokenValidationDomain → TokenResponse.
 * Todos os campos têm o mesmo nome — nenhum @Mapping necessário.
 */
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class TokenDtoMapper {

    public abstract TokenResponse toResponse(TokenValidationDomain domain);
}
