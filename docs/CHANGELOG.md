# CHANGELOG.md — Keymaster

> Registro de entregas por sprint. Formato: o que foi feito, o que ficou pendente.
> Para detalhes de arquitetura e padrões, consultar `ARCHITECTURE.md`.

---

## Sprint 0 — Fundação da Arquitetura

**Entregue:**
- Estrutura de pacotes definida (`entrypoints`, `application`, `infrastructure`, `domain`)
- `SecurityConfig` — resource server JWT + converter de roles do Keycloak
- `KeycloakClientConfig` — WebClient com `client_credentials` para Admin API
- `KeycloakProperties` — `@ConfigurationProperties` centralizado
- `GlobalExceptionHandler` — tratamento de `JwtException`, `MissingRequestHeaderException`
- `TestController` — endpoints de diagnóstico (`/api/test`, `/claims`, `/roles`)
- `ARCHITECTURE.md` — padrão do projeto documentado
- Docker corrigido: `--import-realm` + path do volume fora de `/data`
- Realm JSON corrigido para Keycloak 26

**Correções aplicadas:**
- `main` sem `public` no `KeymasterApplication`
- `UserTenantJpaId` estava vazia — adicionados campos `userId` e `tenantId`
- `TenantJpa` usava `GenerationType.AUTO` — corrigido para `UUID`
- `UserJpaMapper` sem `componentModel = "spring"` — corrigido
- `application-local.properties` sem `KC_CLIENT_ID` e `KC_CLIENT_SECRET`
- Classes `domain/entity/User` e `UserTenant` importavam infra — removido, renomeadas para `UserDomain` e `UserTenantDomain`

**Pendente:**
- Remover `TestController` ao final da Sprint 2 após validação completa

---

## Sprint 1 — Validação de Token

**Entregue:**
- `ValidateTokenUseCase` — extrai claims do JWT, trata ausência de `realm_access.roles`
- `TokenController` — endpoint `POST /auth/validate`
- `TokenDtoMapper` — conversão `TokenValidationDomain → TokenResponse`
- `TokenValidationDomain`, `TokenResponse` — DTOs de processo e resposta
- `ValidateTokenUseCaseTest` — 5 casos unitários (Mockito, sem Spring)
- `TestControllerTest` — 4 casos `@WebMvcTest`
- `TokenControllerTest` — 4 casos `@WebMvcTest`

**Pendente:**
- Nenhum

---

## Sprint 2 — Gestão de Usuários *(próxima)*

**Escopo planejado:**
- `CreateUserUseCase`, `GetUserUseCase`, `DeactivateUserUseCase`
- `UserDataProvider` (interface) + `UserDataProviderImpl`
- `UserController` — `POST /users`, `GET /users/{id}`, `PATCH /users/{id}/status`
- `UserDtoMapper` — `Request ↔ Domain`, `Domain → Response`
- Sincronização com Keycloak via `KeycloakClient`
- Testes: unitário nos use cases, `@DataJpaTest` no data provider, `@WebMvcTest` no controller
