package br.com.costa.miguel.keymaster.infrastructure.dataprovider;

import br.com.costa.miguel.keymaster.application.dataprovider.UserDataProvider;
import br.com.costa.miguel.keymaster.domain.UserDomain;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import br.com.costa.miguel.keymaster.infrastructure.mapper.UserJpaMapper;
import br.com.costa.miguel.keymaster.infrastructure.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserDataProviderImpl implements UserDataProvider {

    private final UserJpaRepository userJpaRepository;
    private final UserJpaMapper userJpaMapper;

    @Override
    public UserDomain save(UserDomain domain) {
        UserJpa jpa = userJpaMapper.toJpa(domain);
        jpa.setActive(true);
        jpa.setCreatedAt(LocalDateTime.now());
        return userJpaMapper.toDomain(userJpaRepository.save(jpa));
    }

    @Override
    public Optional<UserDomain> findById(UUID id) {
        return userJpaRepository.findById(id)
                .map(userJpaMapper::toDomain);
    }

    @Override
    public Optional<UserDomain> findByKeycloakId(String keycloakId) {
        return userJpaRepository.findByKeycloakId(keycloakId)
                .map(userJpaMapper::toDomain);
    }

    @Override
    public UserDomain updateStatus(UUID id, Boolean active) {
        UserJpa jpa = userJpaRepository.findById(id)
                .orElseThrow();
        jpa.setActive(active);
        jpa.setUpdatedAt(LocalDateTime.now());
        return userJpaMapper.toDomain(userJpaRepository.save(jpa));
    }
}
