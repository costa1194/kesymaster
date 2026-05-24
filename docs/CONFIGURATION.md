<!-- generated-by: gsd-doc-writer -->
# Configuração — Keymaster

Este documento descreve toda a configuração necessária para executar o Keymaster em diferentes ambientes.

---

## Perfis Spring

O Keymaster usa dois perfis Spring Boot:

| Perfil | Ativação | Finalidade |
|--------|----------|------------|
| `local` | Padrão (`spring.profiles.active=local` em `application.properties`) | Desenvolvimento local com Postgres e Keycloak rodando via Docker |
| `test`  | Automático nos testes com `@ActiveProfiles("test")` | Testes automatizados — substitui `issuer-uri` por `jwk-set-uri` para evitar OIDC discovery; Postgres real via Testcontainers (`@DynamicPropertySource`) |

O `application.properties` (sem sufixo) contém as propriedades comuns a todos os perfis.
O `application-local.properties` (não commitado — ver abaixo) fornece os valores concretos das variáveis de ambiente para desenvolvimento local.
O `application-test.properties` (em `src/test/resources/`) fornece placeholders e sobrescreve a configuração de segurança JWT para os testes.

---

## Variáveis de ambiente

Todas as variáveis são lidas pelo `application.properties` via interpolação `${VARIAVEL}`.
Elas devem ser definidas no `application-local.properties` para desenvolvimento local ou injetadas como variáveis de ambiente reais em produção/CI.

### PostgreSQL

| Variável | Obrigatória | Exemplo (local) | Descrição |
|----------|-------------|-----------------|-----------|
| `DB_PORT` | Sim | `55432` | Porta do PostgreSQL (mapeada pelo Docker no ambiente local) |
| `DB_NAME` | Sim | `costa` | Nome do banco de dados |
| `DB_USER` | Sim | `costa` | Usuário do banco de dados |
| `DB_PASSWORD` | Sim | `costa` | Senha do banco de dados |

A URL JDBC resultante é: `jdbc:postgresql://localhost:${DB_PORT}/${DB_NAME}`

### Keycloak

| Variável | Obrigatória | Exemplo (local) | Descrição |
|----------|-------------|-----------------|-----------|
| `KC_PORT` | Sim | `58080` | Porta HTTP do Keycloak (mapeada pelo Docker no ambiente local) |
| `KC_NAME_REALM` | Sim | `Miguel-Costa` | Nome do realm do Keycloak que o Keymaster gerencia |
| `KC_CLIENT_ID` | Sim | `keymaster` | Client ID do service account usado para chamar a Keycloak Admin API |
| `KC_CLIENT_SECRET` | Sim | `keymaster-secret` | Client secret correspondente ao `KC_CLIENT_ID` |

### Projeto

| Variável | Obrigatória | Exemplo (local) | Descrição |
|----------|-------------|-----------------|-----------|
| `PROJECT_NAME` | Não | `keymaster` | Nome do projeto — não utilizado internamente pelo Spring, presente apenas para referência |

---

## Configuração do banco de dados

**Driver:** `org.postgresql.Driver`

**Schema:** `keymaster`

O Keymaster usa o schema dedicado `keymaster` dentro do banco de dados. Esse schema é criado pela primeira migration do Flyway (`V001__create_scheme.sql`) com `CREATE SCHEMA IF NOT EXISTS keymaster`.

**Flyway:**

```properties
spring.flyway.enabled=true
spring.flyway.schemas=keymaster
spring.flyway.default-schema=keymaster
spring.flyway.locations=classpath:db/migration
```

As migrations ficam em `src/main/resources/db/migration/` e seguem o padrão `V{número}__{descricao}.sql`.

**Hibernate:**

```properties
spring.jpa.hibernate.ddl-auto=none
spring.jpa.properties.hibernate.default_schema=keymaster
spring.jpa.open-in-view=false
spring.jpa.properties.hibernate.jdbc.time_zone=UTC
spring.jpa.properties.hibernate.jdbc.batch_size=100
```

`ddl-auto=none` é obrigatório — o schema **nunca** é gerenciado pelo Hibernate, apenas pelo Flyway. Tentar usar `create` ou `update` corrompe o histórico de migrations.

---

## Configuração do Keycloak

O Keymaster tem dois papéis simultâneos em relação ao Keycloak:

### 1. Resource Server (valida tokens recebidos)

O Keymaster valida cada JWT recebido nas requisições usando a chave pública do Keycloak:

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:${KC_PORT}/realms/Miguel-Costa
```

O Spring busca automaticamente a JWKS URI a partir do `issuer-uri` via OIDC discovery (`.well-known/openid-configuration`). Não é necessário configurar a chave pública manualmente.

**Converter de roles:** As roles do Keycloak chegam no JWT dentro do claim `realm_access.roles`:

```json
{
  "realm_access": {
    "roles": ["admin", "user", "offline_access"]
  }
}
```

O `SecurityConfig.keycloakJwtAuthenticationConverter()` lê esse claim manualmente (não via `setAuthoritiesClaimName`, pois o ponto na string não navega no JSON aninhado no Spring Security 6.x+) e prefixia cada role com `ROLE_`, produzindo `ROLE_admin`, `ROLE_user`, etc.

### 2. OAuth2 Client (chama a Keycloak Admin API)

Para criar usuários, roles e configurar o Keycloak, o Keymaster se autentica usando o fluxo `client_credentials`:

```properties
spring.security.oauth2.client.registration.keycloak-admin.authorization-grant-type=client_credentials
spring.security.oauth2.client.registration.keycloak-admin.client-id=${KC_CLIENT_ID}
spring.security.oauth2.client.registration.keycloak-admin.client-secret=${KC_CLIENT_SECRET}
spring.security.oauth2.client.registration.keycloak-admin.scope=openid

spring.security.oauth2.client.provider.keycloak-admin.token-uri=\
  http://localhost:${KC_PORT}/realms/${KC_NAME_REALM}/protocol/openid-connect/token
```

O `WebClient` configurado em `KeycloakClientConfig` injeta o token automaticamente em cada chamada à Admin API e renova o token quando ele expira.

### Propriedades customizadas (`KeycloakProperties`)

A classe `KeycloakProperties` (prefixo `keymaster.keycloak`) centraliza a configuração de acesso ao Keycloak:

```properties
keymaster.keycloak.base-url=http://localhost:${KC_PORT}
keymaster.keycloak.realm=${KC_NAME_REALM}
keymaster.keycloak.admin-base-url=http://localhost:${KC_PORT}
```

| Propriedade | Campo em `KeycloakProperties` | Descrição |
|-------------|-------------------------------|-----------|
| `keymaster.keycloak.base-url` | `baseUrl` | URL base do Keycloak |
| `keymaster.keycloak.realm` | `realm` | Nome do realm gerenciado |
| `keymaster.keycloak.admin-base-url` | `adminBaseUrl` | URL base da Admin API (pode diferir em produção para redes internas) |

O método `getAdminRealmUrl()` monta: `{adminBaseUrl}/admin/realms/{realm}`

---

## Segurança — endpoints públicos vs. protegidos

Configurado em `SecurityConfig`:

| Padrão de path | Acesso | Observação |
|----------------|--------|------------|
| `/actuator/health` | Público | Health check para Kubernetes / load balancer |
| `/actuator/info` | Público | Informações da aplicação |
| `/v3/api-docs/**` | Público | Spec JSON do Swagger |
| `/swagger-ui/**` | Público | Interface do Swagger |
| `/swagger-ui.html` | Público | Redirect do Swagger |
| `/admin/**` | `ROLE_admin` | Reservado para administradores do sistema |
| Qualquer outro path | Autenticado | JWT válido obrigatório — roles verificadas por `@PreAuthorize` nos controllers |

**CSRF:** Desabilitado — APIs REST stateless com JWT no header `Authorization` não precisam de proteção CSRF.

**Sessão:** `STATELESS` — o servidor nunca cria `HttpSession`. Cada requisição é autenticada de forma independente pelo JWT.

---

## Template: `application-local.properties`

Este arquivo **não deve ser commitado** (não está no `.gitignore` padrão do projeto — adicione-o manualmente se necessário). Crie-o em `src/main/resources/application-local.properties` com os valores do seu ambiente local:

```properties
# ===============================
# KEYCLOAK
# ===============================
KC_NAME_REALM=Miguel-Costa
KC_PORT=58080
KC_CLIENT_ID=keymaster
KC_CLIENT_SECRET=keymaster-secret

# ===============================
# POSTGRES
# ===============================
DB_PORT=55432
DB_NAME=costa
DB_USER=costa
DB_PASSWORD=costa

# ===============================
# PROJETO
# ===============================
PROJECT_NAME=keymaster
```

> **Atenção:** Nunca logue os valores de `KC_CLIENT_SECRET` ou `DB_PASSWORD` em nenhum nível de log. Consulte a seção de logging em `CLAUDE.md` (DP-006).

---

## Configuração de testes (`application-test.properties`)

Localizado em `src/test/resources/application-test.properties`. Fornece valores de placeholder para resolver as interpolações `${...}` do `application.properties` sem exigir um Keycloak ou Postgres real:

```properties
# PostgreSQL — override completo via @DynamicPropertySource no KeymasterApplicationTests
DB_PORT=5432
DB_NAME=testdb
DB_USER=sa
DB_PASSWORD=

# Keycloak — jwk-set-uri evita OIDC discovery no startup
KC_PORT=9999
KC_NAME_REALM=test
KC_CLIENT_ID=test-client
KC_CLIENT_SECRET=test-secret

spring.security.oauth2.resourceserver.jwt.jwk-set-uri=\
  http://localhost:${KC_PORT}/realms/${KC_NAME_REALM}/protocol/openid-connect/certs
```

A propriedade `jwk-set-uri` substitui o `issuer-uri` nos testes: quando presente, o Spring usa diretamente a JWKS URI sem fazer OIDC discovery, evitando falha de conexão ao Keycloak no startup dos testes.

O Postgres real nos testes de integração (`@SpringBootTest`) é provisionado via Testcontainers com `@DynamicPropertySource`, que sobrescreve `spring.datasource.url`, `spring.datasource.username` e `spring.datasource.password` dinamicamente.
