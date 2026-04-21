package br.com.costa.miguel.keymaster.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDateTime;
import java.util.List;

import static br.com.costa.miguel.keymaster.infrastructure.entity.constants.ConstantsDB.SCHEMA;
import static br.com.costa.miguel.keymaster.infrastructure.entity.constants.ConstantsDB.TAB_USER_TENANT;

@Getter
@Setter
@Entity
@Table(name = TAB_USER_TENANT, schema = SCHEMA)
public class UserTenantJpa {

    @EmbeddedId
    private UserTenantJpaId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpa user;

    @MapsId("tenantId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantJpa tenant;

    @Column(name = "roles")
    private List<String> roles;

    @ColumnDefault("now()")
    @Column(name = "granted_at", nullable = false)
    private LocalDateTime grantedAt;


}