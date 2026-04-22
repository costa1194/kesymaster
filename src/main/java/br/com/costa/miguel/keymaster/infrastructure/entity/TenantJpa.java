package br.com.costa.miguel.keymaster.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.UUID;

import static br.com.costa.miguel.keymaster.infrastructure.entity.constants.ConstantsDB.SCHEMA;
import static br.com.costa.miguel.keymaster.infrastructure.entity.constants.ConstantsDB.TAB_TENANT;

@Getter
@Setter
@Entity
@Table(name = TAB_TENANT, schema = SCHEMA)
public class TenantJpa extends AuditableEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "client_id", nullable = false)
    private String clientId;

}