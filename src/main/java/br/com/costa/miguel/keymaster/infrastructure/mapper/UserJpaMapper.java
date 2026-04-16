package br.com.costa.miguel.keymaster.infrastructure.mapper;

import br.com.costa.miguel.keymaster.domain.entity.User;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

@Mapper
public abstract class UserJpaMapper {

    public static final UserJpaMapper INSTANCE = Mappers.getMapper(UserJpaMapper.class);

    public abstract UserJpa toJpa(User user);

    public abstract User toDomain(UserJpa userJpa);

    @AfterMapping
    void linkUserTenants(@MappingTarget UserJpa userJpa) {
        userJpa.getUserTenants().forEach(userTenant -> userTenant.setUser(userJpa));
    }
}