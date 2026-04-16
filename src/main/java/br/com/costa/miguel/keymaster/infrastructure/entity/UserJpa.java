package br.com.costa.miguel.keymaster.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static br.com.costa.miguel.keymaster.infrastructure.entity.constants.ConstantsDB.SCHEMA;
import static br.com.costa.miguel.keymaster.infrastructure.entity.constants.ConstantsDB.TAB_USER;

@Getter
@Setter
@Entity
@Table(name = TAB_USER, schema = SCHEMA)
public class UserJpa extends AuditableEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "username", nullable = false, length = 100)
    private String username;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "keycloak_id", nullable = false)
    private String keycloakId;

    @OneToMany(mappedBy = "user")
    private Set<UserTenantJpa> userTenants = new LinkedHashSet<>();


}