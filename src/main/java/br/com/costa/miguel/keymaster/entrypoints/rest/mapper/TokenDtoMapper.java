package br.com.costa.miguel.keymaster.entrypoints.rest.mapper;

import br.com.costa.miguel.keymaster.domain.TokenResponse;
import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * Converte TokenValidationDomain → TokenResponse.
 *
 * Localização: entrypoints/rest/mapper/ — responsabilidade de conversão
 * entre o domínio interno e o contrato HTTP de saída.
 *
 * Todos os campos têm o mesmo nome nos dois objetos hoje.
 * Quando TokenResponse precisar divergir (ex: ocultar subject, formatar roles),
 * basta adicionar @Mapping aqui — sem tocar no controller nem no use case.
 */
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class TokenDtoMapper {

    public abstract TokenResponse toResponse(TokenValidationDomain domain);
}
