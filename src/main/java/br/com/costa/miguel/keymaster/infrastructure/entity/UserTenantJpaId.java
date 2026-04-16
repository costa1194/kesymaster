package br.com.costa.miguel.keymaster.infrastructure.entity;

import jakarta.persistence.Embeddable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class UserTenantJpaId implements Serializable {


    private static final long serialVersionUID = 8140533599873698302L;
}