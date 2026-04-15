-- V002__create_tb_user_and_tenant.sql
CREATE TABLE keymaster.users (
                       id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       username    VARCHAR(100) NOT NULL UNIQUE,
                       email       VARCHAR(255) NOT NULL UNIQUE,
                       keycloak_id VARCHAR(255) NOT NULL UNIQUE,
                       active      BOOLEAN NOT NULL DEFAULT true,
                       created_at  TIMESTAMP NOT NULL DEFAULT now(),
                       updated_at  TIMESTAMP
);

CREATE TABLE keymaster.tenants (
                         id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         name         VARCHAR(100) NOT NULL UNIQUE,
                         client_id    VARCHAR(255) NOT NULL UNIQUE, -- client_id do Keycloak
                         active       BOOLEAN NOT NULL DEFAULT true,
                         created_at   TIMESTAMP NOT NULL DEFAULT now(),
                         updated_at   TIMESTAMP
);

CREATE TABLE keymaster.user_tenants (
                              user_id    UUID NOT NULL REFERENCES keymaster.users(id),
                              tenant_id  UUID NOT NULL REFERENCES keymaster.tenants(id),
                              roles      TEXT[],                          -- roles do usuário nesse tenant
                              granted_at TIMESTAMP NOT NULL DEFAULT now(),
                              PRIMARY KEY (user_id, tenant_id)
);