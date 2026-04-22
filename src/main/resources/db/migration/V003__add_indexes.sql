-- V003__add_indexes.sql
-- Índices para queries executadas com frequência pelo Keymaster

-- Busca de usuário pelo keycloakId (auto-registro e validação de token)
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_keycloak_id
    ON keymaster.users (keycloak_id);

-- Busca de tenant pelo nome (header X-Tenant-ID)
CREATE UNIQUE INDEX IF NOT EXISTS idx_tenants_name
    ON keymaster.tenants (name);

-- Busca de tenant pelo client_id do Keycloak
CREATE UNIQUE INDEX IF NOT EXISTS idx_tenants_client_id
    ON keymaster.tenants (client_id);
