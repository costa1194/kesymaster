package br.com.costa.miguel.keymaster.infrastructure.repository;

import br.com.costa.miguel.keymaster.infrastructure.entity.TenantJpa;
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
        "spring.datasource.url=jdbc:h2:mem:tenantrepotest;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;INIT=CREATE SCHEMA IF NOT EXISTS keymaster",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TenantJpaRepositoryTest {

    @Autowired
    private TenantJpaRepository repository;

    @Autowired
    private TestEntityManager em;

    private TenantJpa buildTenant(String name, String clientId, boolean active) {
        TenantJpa tenant = new TenantJpa();
        tenant.setName(name);
        tenant.setClientId(clientId);
        tenant.setActive(active);
        tenant.setCreatedAt(LocalDateTime.now());
        return tenant;
    }

    @Test
    @DisplayName("findByName — deve retornar tenant quando existe")
    void deveRetornarTenantPorName() {
        em.persistAndFlush(buildTenant("acervo", "acervo-client", true));

        Optional<TenantJpa> result = repository.findByName("acervo");

        assertThat(result).isPresent();
        assertThat(result.get().getClientId()).isEqualTo("acervo-client");
    }

    @Test
    @DisplayName("findByClientId — deve retornar tenant quando existe")
    void deveRetornarTenantPorClientId() {
        em.persistAndFlush(buildTenant("financeiro", "financeiro-client", true));

        Optional<TenantJpa> result = repository.findByClientId("financeiro-client");

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("financeiro");
    }

    @Test
    @DisplayName("findAllByActiveTrue — deve retornar apenas tenants ativos")
    void deveRetornarApenasTenantsAtivos() {
        em.persistAndFlush(buildTenant("ativo-1", "client-ativo-1", true));
        em.persistAndFlush(buildTenant("ativo-2", "client-ativo-2", true));
        em.persistAndFlush(buildTenant("inativo-1", "client-inativo-1", false));

        List<TenantJpa> result = repository.findAllByActiveTrue();

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(TenantJpa::getActive);
    }
}
