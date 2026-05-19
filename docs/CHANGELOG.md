# CHANGELOG.md — Keymaster

> Registro de entregas por sprint. Formato: o que foi feito, o que ficou pendente.
> Para detalhes de arquitetura e padrões, consultar `docs/ARCHITECTURE.md`.

---

## Sprint 0 — Fundação da Arquitetura

**Entregue:**

- Estrutura de pacotes definida (`entrypoints`, `application`, `infrastructure`, `domain`)
- `SecurityConfig` — resource server JWT + converter de roles do Keycloak
- `KeycloakClientConfig` — WebClient com `client_credentials` para Admin API
- `KeycloakProperties` — `@ConfigurationProperties` centralizado
- `GlobalExceptionHandler` — tratamento de `JwtException`, `MissingRequestHeaderException`
- `TestController` — endpoints de diagnóstico (`/api/test`, `/claims`, `/roles`)
- `ARCHITECTURE.md` e `CLAUDE.md` — padrão do projeto documentado com seção DP
- Docker corrigido: `--import-realm` + path do volume fora de `/data`
- Realm JSON corrigido para Keycloak 26

**Correções aplicadas:**

- `UserTenantJpaId` estava vazia — adicionados campos `userId` e `tenantId`
- `TenantJpa` usava `GenerationType.AUTO` — corrigido para `UUID`
- `UserJpaMapper` sem `componentModel = "spring"` — corrigido
- `application-local.properties` sem `KC_CLIENT_ID` e `KC_CLIENT_SECRET`
- Classes `domain/entity/User` e `UserTenant` importavam infra — renomeadas para `UserDomain` e `UserTenantDomain`

**Pendente:**

- Remover `TestController` após validação completa do fluxo de autenticação

---

## Sprint 1 — Validação de Token

**Entregue:**

- `ValidateTokenUseCase` — extrai claims do JWT, trata ausência de `realm_access.roles`
- `TokenController` — endpoint `POST /auth/validate`
- `TokenDtoMapper` — `TokenValidationDomain → TokenResponse`
- `TokenValidationDomain`, `TokenResponse` — DTOs de processo e resposta
- `ValidateTokenUseCaseTest` — 5 cenários unitários (Mockito, sem Spring)
- `TestControllerTest`, `TokenControllerTest` — testes `@WebMvcTest`

**Correções identificadas (Spring Boot 4):**

- `@MockBean` removido — substituído por `@MockitoBean` (DP-005)
- `@WebMvcTest` mudou de pacote — `o.s.b.webmvc.test.autoconfigure` (DP-005)
- `spring-boot-starter-webmvc-test` adicionado ao `pom.xml`
- Package dos testes corrigido para espelhar o pacote da classe testada

---

## Sprint 2 — Gestão de Usuários Multi-Tenant

**Entregue:**

- `UserDataProvider`, `TenantDataProvider`, `UserTenantDataProvider` — interfaces de saída
- `UserDataProviderImpl`, `TenantDataProviderImpl`, `UserTenantDataProviderImpl` — implementações
- `CreateUserUseCase` — cria usuário + vínculo com tenant (role padrão `["user"]`)
- `GetUserUseCase` — busca por ID com tenants populados
- `UpdateUserStatusUseCase` — ativa/desativa usuário
- `ValidateTokenUseCase` evoluído — recebe `X-Tenant-ID`, auto-registro no primeiro acesso, cria vínculo automático
- `UserController` — `POST /users`, `GET /users/{id}`, `PATCH /users/{id}/status`
- `TokenController` evoluído — adiciona header `X-Tenant-ID`
- `UserDtoMapper`, `TokenDtoMapper` evoluído, `UserTenantJpaMapper` — mappers
- `UserJpaMapper` — `@Mapping(ignore=true)` em `tenants` e `tenantId` (DP-001)
- `TokenValidationDomain`, `TokenResponse` evoluídos — `realmRoles`, `tenantRoles`, `tenantId`, `tenantLinked`
- `NotFoundException`, `AlreadyExistsException`, `ErrorMessages` — exceções genéricas (DP-002)
- `GlobalExceptionHandler` evoluído — handlers 404, 409, 400 Bean Validation
- `V003__add_indexes.sql` — índices em `keycloak_id`, `name`, `client_id`
- Testes: `CreateUserUseCaseTest`, `ValidateTokenUseCaseTest`, `UserControllerTest`, `TokenControllerTest`

**Decisões registradas:**

- DP-001: mappers — `abstract class`, nomenclatura `toJpa`/`toDomain`/`toResponse`, `@Mapping(ignore=true)` explícito
- DP-002: exceções genéricas com `ErrorMessages`
- DP-003: testes por camada
- DP-004: controller nunca converte manualmente
- DP-005: mudanças de API do Spring Boot 4

**Pendente:**

- `@DataJpaTest` nos repositories — nenhum teste de repositório escrito ainda
- `KeymasterApplicationTests` precisa de profile `test` ou Testcontainers

---

## Sprint 3 — Gestão de Tenants

**Entregue:**

- `CreateTenantUseCase` — valida unicidade de `name` e `clientId`, cria ativo
- `GetTenantUseCase` — busca por ID
- `ListTenantsUseCase` — lista todos os tenants ativos
- `UpdateTenantStatusUseCase` — ativa/desativa tenant
- `TenantDataProvider` evoluído — `save`, `findByClientId`, `findAllActive`, `updateStatus`
- `TenantDataProviderImpl` — implementa todos os métodos
- `TenantJpaRepository` — `findByClientId`, `findAllByActiveTrue`
- `TenantController` — `POST /tenants` (`ROLE_admin`), `GET /tenants/{id}`, `GET /tenants`,
  `PATCH /tenants/{id}/status` (`ROLE_admin`)
- `TenantDtoMapper` — `toDomain(request)`, `toResponse(domain)`
- `TenantRequest`, `TenantResponse`, `TenantStatusRequest` — DTOs
- `ErrorMessages` — mensagens de tenant duplicado adicionadas
- Testes: `CreateTenantUseCaseTest` (4 cenários), `TenantControllerTest` (9 cenários, cobre 401/403/404/409)

---

## Sprint 4 — Vínculo Manual User-Tenant

**Entregue:**

- `AssignUserTenantRolesUseCase` — valida tenant, usuário e existência do vínculo; adiciona roles sem duplicatas
- `GetUserTenantsUseCase` — valida usuário e retorna todos os vínculos com tenants e roles
- `RemoveUserTenantUseCase` — valida tenant, usuário e vínculo antes de remover
- `UserTenantController` — três endpoints:
    - `POST /tenants/{tenantId}/users/{userId}/roles` (`ROLE_admin`)
    - `GET /users/{id}/tenants` (autenticado)
    - `DELETE /tenants/{tenantId}/users/{userId}` (`ROLE_admin`, retorna `204`)
- `UserTenantDtoMapper` — `toResponse(domain)` — `abstract class`, `componentModel = SPRING`
- `UserTenantResponse` — DTO de saída com `userId`, `tenantId`, `tenantName`, `roles`, `grantedAt`
- `UserTenantRolesRequest` — DTO de entrada com `roles` (`@NotEmpty`)
- `UserTenantDataProvider` evoluído — `addRoles(userId, tenantId, roles)`, `deleteByUserIdAndTenantId`
- `UserTenantDataProviderImpl` — `addRoles` deduplica roles em memória antes de persistir; `delete` delega ao
  repositório
- `UserTenantJpaRepository` — `deleteByIdUserIdAndIdTenantId`
- `UserTenantJpaMapper` evoluído — mapeia `id.userId → userId` além de `tenantId` e `tenantName`
- `UserTenantDomain` evoluído — campo `userId` adicionado
- `TenantDomain` — `@Builder(toBuilder = true)` para suportar `.toBuilder()` nos testes
- `ErrorMessages.USER_TENANT_LINK_NOT_FOUND` adicionado
- Testes: `AssignUserTenantRolesUseCaseTest` (5 cenários), `GetUserTenantsUseCaseTest` (3 cenários),
  `RemoveUserTenantUseCaseTest` (4 cenários), `UserTenantControllerTest` (11 cenários, cobre 401/403/404/204)
- `docs/POSTMAN-ENDPOINTS.md` — documentação completa dos endpoints para Postman

---

---

## Sprint 4 — Correções de Runtime (testes pós-entrega)

**Bugs encontrados e corrigidos durante testes no Postman:**

- **`SecurityConfig` — converter de roles reescrito:**
  `JwtGrantedAuthoritiesConverter.setAuthoritiesClaimName("realm_access.roles")` não navega em claims aninhados no
  Spring Security 6.x+ — substituído por lambda que acessa `jwt.getClaimAsMap("realm_access")` diretamente e mapeia para
  `SimpleGrantedAuthority("ROLE_" + role)`
- **`GlobalExceptionHandler` — handler para `AuthorizationDeniedException`:** no Spring Boot 4 essa exceção não é
  interceptada pelo filtro de segurança e chegava no handler genérico como 500; adicionado handler explícito retornando
  403
- **`ValidateTokenUseCase` linha 39 — `findByName` → `findByClientId`:** o header `X-Tenant-ID` carrega o `clientId`,
  não o `name`; a busca estava usando o método errado
- **`UserTenantJpaRepository` — `JOIN FETCH` nas queries:** `findByIdUserIdAndIdTenantId` e `findAllByIdUserId` não
  carregavam o relacionamento `tenant` (lazy por padrão); o mapper acessa `tenant.name`, causando
  `LazyInitializationException` fora da sessão JPA; corrigido com
  `@Query("SELECT ut FROM UserTenantJpa ut JOIN FETCH ut.tenant WHERE ...")`

---

## Sprint 5 — KeycloakClient Real

**Entregue:**

- `KeycloakUserDomain` — DTO em `domain/` com campos da Admin API: `id`, `username`, `email`, `enabled`, `firstName`,
  `lastName`; `@JsonIgnoreProperties(ignoreUnknown=true)` para deserialização segura
- `KeycloakUserProvider` — interface em `application/dataprovider/` com `findByKeycloakId` e `existsByKeycloakId`
- `KeycloakClient` — implementação em `infrastructure/keycloak/`; chama
  `GET /admin/realms/{realm}/users/{id}` via `keycloakAdminWebClient`; 404 → `Optional.empty()`,
  5xx → `KeycloakUnavailableException`, outros 4xx → `RuntimeException`
- `KeycloakUnavailableException` — nova exceção para Keycloak indisponível → 502
- `UserDisabledException` — nova exceção para usuário desativado no Keycloak → 403
- `ErrorMessages` — 3 novas mensagens: `KEYCLOAK_USER_NOT_FOUND`, `KEYCLOAK_USER_DISABLED`, `KEYCLOAK_UNAVAILABLE`
- `GlobalExceptionHandler` — 2 novos handlers: `UserDisabledException` → 403, `KeycloakUnavailableException` → 502
- `ValidateTokenUseCase` evoluído — no path de auto-registro: valida existência e `enabled=true` no Keycloak antes de
  persistir; chamada ao Keycloak **não ocorre** quando usuário já existe no banco
- `CreateUserUseCase` evoluído — valida `existsByKeycloakId` no Keycloak antes de persistir; lança `NotFoundException`
  se o `keycloakId` não existe
- Testes: `KeycloakClientTest` (3 cenários: encontrado, 404, 5xx — usa `ExchangeFunction` mockado sem dependências
  novas), `ValidateTokenUseCaseTest` evoluído (+3 cenários: keycloakId inválido, desativado, sem chamada ao Keycloak
  quando usuário existe no banco), `CreateUserUseCaseTest` evoluído (+1 cenário: keycloakId inexistente no Keycloak)

---

## Transversal — Limpeza e Cobertura de Testes

**Entregue:**

- `TestController` e `TestControllerTest` removidos — endpoints de diagnóstico da Sprint 0 cumpriam seu papel; nenhuma
  mudança na `SecurityConfig` necessária (path `/api/test/**` não tinha regra específica)
- `@DataJpaTest` nos três repositórios — H2 em `MODE=PostgreSQL` com `INIT=CREATE SCHEMA IF NOT EXISTS keymaster` e
  `@AutoConfigureTestDatabase(replace = NONE)`:
  - `UserJpaRepositoryTest` — `findByKeycloakId` (encontrado, não encontrado)
  - `TenantJpaRepositoryTest` — `findByName`, `findByClientId`, `findAllByActiveTrue`
  - `UserTenantJpaRepositoryTest` — `findByIdUserIdAndIdTenantId` verifica JOIN FETCH, `findAllByIdUserId`,
    `deleteByIdUserIdAndIdTenantId`
- `KeymasterApplicationTests` evoluído com Testcontainers PostgreSQL (`postgres:16`) + `@ActiveProfiles("test")`
- `src/test/resources/application-test.properties` — valores mock para Keycloak; usa `jwk-set-uri` em vez de
  `issuer-uri` para evitar OIDC discovery na inicialização do contexto de teste
- `pom.xml` — 3 dependências Testcontainers adicionadas (gerenciadas pelo BOM do Spring Boot 4):
  `spring-boot-testcontainers`, `testcontainers:postgresql`, `testcontainers:junit-jupiter`

---

## Backlog

- **Sprint 6 — Controle de uso:** tabela `access_logs`, `ValidateUsageQuotaUseCase`, integração com `/auth/validate`