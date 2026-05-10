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

## Sprint 4 — Vínculo Manual User-Tenant *(próxima)*

**Escopo planejado:**

- `POST /tenants/{tenantId}/users/{userId}/roles` — atribuir roles específicas
- `GET /users/{id}/tenants` — listar tenants de um usuário com suas roles
- `DELETE /tenants/{tenantId}/users/{userId}` — remover vínculo
- Use cases, DataProvider e testes correspondentes

---

## Backlog

- **Sprint 5 — KeycloakClient real:** validar `keycloakId` no Keycloak antes do auto-registro, criar usuário no Keycloak
  via `POST /users`
- **Sprint 6 — Controle de uso:** tabela `access_logs`, `ValidateUsageQuotaUseCase`, integração com `/auth/validate`
- **Transversal:** remover `TestController`, `@DataJpaTest` nos repositories, Testcontainers para
  `KeymasterApplicationTests`