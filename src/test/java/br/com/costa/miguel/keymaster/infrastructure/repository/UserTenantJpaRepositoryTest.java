package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpa;
import br.com.costa.miguel.keymaster.infrastructure.entity.UserTenantJpaId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:usertenantrepotest;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;INIT=CREATE SCHEMA IF NOT EXISTS keymaster",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserTenantJpaRepositoryTest {

    @Autowired
    private UserTenantJpaRepository repository;

    @Autowired
    private TestEntityManager em;

    private UserJpa user;
    private TenantJpa tenant;

    @BeforeEach
    void setUp() {
        UserJpa u = new UserJpa();
        u.setUsername("miguel");
        u.setEmail("miguel@test.com");
        u.setKeycloakId("kc-ut-001");
        u.setActive(true);
        u.setCreatedAt(LocalDateTime.now());
        user = em.persistAndFlush(u);

        TenantJpa t = new TenantJpa();
        t.setName("acervo");
        t.setClientId("acervo-client");
        t.setActive(true);
        t.setCreatedAt(LocalDateTime.now());
        tenant = em.persistAndFlush(t);
    }

    private UserTenantJpa buildLink(UserJpa u, TenantJpa t, List<String> roles) {
        UserTenantJpa link = new UserTenantJpa();
        link.setId(new UserTenantJpaId(u.getId(), t.getId()));
        link.setUser(u);
        link.setTenant(t);
        link.setRoles(roles);
        link.setGrantedAt(LocalDateTime.now());
        return link;
    }

    @Test
    @DisplayName("findByIdUserIdAndIdTenantId — deve retornar vínculo com tenant carregado (JOIN FETCH)")
    void deveRetornarVinculoComTenantCarregado() {
        em.persistAndFlush(buildLink(user, tenant, List.of("user")));
        em.clear();

        Optional<UserTenantJpa> result = repository.findByIdUserIdAndIdTenantId(user.getId(), tenant.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getTenant()).isNotNull();
        assertThat(result.get().getTenant().getName()).isEqualTo("acervo");
        assertThat(result.get().getRoles()).containsExactly("user");
    }

    @Test
    @DisplayName("findByIdUserIdAndIdTenantId — deve retornar vazio quando vínculo não existe")
    void deveRetornarVazioQuandoVinculoNaoExiste() {
        Optional<UserTenantJpa> result = repository.findByIdUserIdAndIdTenantId(user.getId(), tenant.getId());

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findAllByIdUserId — deve retornar todos os vínculos com tenant carregado")
    void deveRetornarTodosVinculosDoUsuario() {
        TenantJpa outro = new TenantJpa();
        outro.setName("financeiro");
        outro.setClientId("financeiro-client");
        outro.setActive(true);
        outro.setCreatedAt(LocalDateTime.now());
        outro = em.persistAndFlush(outro);

        em.persistAndFlush(buildLink(user, tenant, List.of("user")));
        em.persistAndFlush(buildLink(user, outro, List.of("admin")));
        em.clear();

        List<UserTenantJpa> result = repository.findAllByIdUserId(user.getId());

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(ut -> ut.getTenant() != null);
    }

    @Test
    @DisplayName("deleteByIdUserIdAndIdTenantId — deve remover o vínculo")
    void deveRemoverVinculo() {
        em.persistAndFlush(buildLink(user, tenant, List.of("user")));

        repository.deleteByIdUserIdAndIdTenantId(user.getId(), tenant.getId());
        em.flush();

        Optional<UserTenantJpa> result = repository.findByIdUserIdAndIdTenantId(user.getId(), tenant.getId());
        assertThat(result).isEmpty();
    }
}
