package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:userrepotest;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;INIT=CREATE SCHEMA IF NOT EXISTS keymaster",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserJpaRepositoryTest {

    @Autowired
    private UserJpaRepository repository;

    @Autowired
    private TestEntityManager em;

    private UserJpa buildUser(String keycloakId) {
        UserJpa user = new UserJpa();
        user.setUsername("user_" + keycloakId);
        user.setEmail(keycloakId + "@test.com");
        user.setKeycloakId(keycloakId);
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    @Test
    @DisplayName("findByKeycloakId — deve retornar usuário quando existe")
    void deveRetornarUsuarioQuandoExiste() {
        UserJpa saved = em.persistFlushFind(buildUser("kc-abc-001"));

        Optional<UserJpa> result = repository.findByKeycloakId("kc-abc-001");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getKeycloakId()).isEqualTo("kc-abc-001");
    }

    @Test
    @DisplayName("findByKeycloakId — deve retornar vazio quando não existe")
    void deveRetornarVazioQuandoNaoExiste() {
        Optional<UserJpa> result = repository.findByKeycloakId("kc-inexistente");

        assertThat(result).isEmpty();
    }
}
