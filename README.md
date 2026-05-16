# Keymaster

Middleware de autenticação e controle de acesso multi-tenant. Senta entre os projetos do desenvolvedor e o Keycloak, gerenciando validação de token, registro de usuários, vínculos tenant-usuário e atribuição de roles.

---

## Stack

| Tecnologia | Versão |
|---|---|
| Java | 25 |
| Spring Boot | 4.0.5 |
| PostgreSQL | via Docker |
| Keycloak | 26 (Docker) |
| MapStruct | 1.6.3 |
| Lombok | — |
| Flyway | — |
| Maven | — |

---

## Pré-requisitos

- Java 25
- Docker + Docker Compose
- IntelliJ IDEA (recomendado: com JPA Buddy)
- Maven 3.9+

---

## Subir o ambiente local

### 1. Banco de dados e Keycloak

```bash
cd docker-costa
docker compose -f docker-compose.seed.yml up -d
```

Isso sobe:
- **PostgreSQL** com os schemas `keymaster` e `keycloak`
- **Keycloak 26** com o realm `Miguel-Costa` importado automaticamente

### 2. Configuração de ambiente

Crie o arquivo `src/main/resources/application-local.properties` com as variáveis de ambiente:

```properties
DB_PORT=5432
DB_NAME=costa
DB_USER=costa
DB_PASSWORD=<sua_senha>

KC_PORT=8080
KC_NAME_REALM=Miguel-Costa
KC_CLIENT_ID=<client_id_do_keymaster>
KC_CLIENT_SECRET=<client_secret_do_keymaster>
```

> **Nunca commitar este arquivo.** Ele está no `.gitignore`.

### 3. Rodar a aplicação

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

A aplicação sobe em `http://localhost:8081` (verifique a porta configurada).

---

## Endpoints disponíveis

### Autenticação

| Método | Path | Auth | Descrição |
|---|---|---|---|
| `POST` | `/auth/validate` | Bearer Token + `X-Tenant-ID` | Valida token, auto-registra usuário e vínculo tenant na primeira chamada |

### Usuários

| Método | Path | Auth | Descrição |
|---|---|---|---|
| `POST` | `/users` | Bearer Token | Cria usuário com vínculo ao tenant |
| `GET` | `/users/{id}` | Bearer Token | Busca usuário por ID |
| `PATCH` | `/users/{id}/status` | Bearer Token | Ativa ou desativa usuário |

### Tenants

| Método | Path | Auth | Descrição |
|---|---|---|---|
| `POST` | `/tenants` | Bearer Token + `ROLE_admin` | Cria tenant |
| `GET` | `/tenants/{id}` | Bearer Token | Busca tenant por ID |
| `GET` | `/tenants` | Bearer Token | Lista todos os tenants ativos |
| `PATCH` | `/tenants/{id}/status` | Bearer Token + `ROLE_admin` | Ativa ou desativa tenant |

### Vínculos User-Tenant

| Método | Path | Auth | Descrição |
|---|---|---|---|
| `POST` | `/tenants/{tenantId}/users/{userId}/roles` | Bearer Token + `ROLE_admin` | Adiciona roles ao vínculo existente |
| `GET` | `/users/{id}/tenants` | Bearer Token | Lista todos os tenants de um usuário |
| `DELETE` | `/tenants/{tenantId}/users/{userId}` | Bearer Token + `ROLE_admin` | Remove vínculo user-tenant |

### Diagnóstico

| Método | Path | Auth | Descrição |
|---|---|---|---|
| `GET` | `/api/test` | Bearer Token | Confirma autenticação |
| `GET` | `/api/test/claims` | Bearer Token | Inspeciona claims do JWT |
| `GET` | `/api/test/roles` | Bearer Token | Lista roles extraídas pelo Spring |

> **Nota:** o `TestController` é temporário e será removido após validação completa do fluxo de autenticação.

---

## Arquitetura

O projeto segue uma adaptação pessoal de Clean Architecture com quatro camadas. As dependências só apontam para dentro:

```
entrypoints → application → domain
infrastructure → application → domain
```

**Fluxo obrigatório:**

```
Controller → DtoMapper → UseCase → DataProvider (interface) → DataProviderImpl → JpaMapper → Repository
```

**Estrutura de pacotes:**

```
br.com.costa.miguel.keymaster
├── entrypoints/rest/        → Controllers + DtoMappers
├── application/usecase/     → Use cases (@Component)
├── application/dataprovider/→ Interfaces DataProvider
├── infrastructure/
│   ├── dataprovider/        → DataProviderImpl
│   ├── mapper/              → JpaMappers
│   ├── repository/          → JpaRepository
│   ├── entity/              → JpaEntities + AuditableEntity + ConstantsDB
│   ├── exception/           → NotFoundException, AlreadyExistsException, ErrorMessages
│   └── config/              → SecurityConfig, GlobalExceptionHandler, etc.
└── domain/                  → DTOs puros (Domain, Request, Response, Filter)
```

Para os padrões completos, decisões de design e convenções de nomenclatura, consulte [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

---

## Banco de dados

- **PostgreSQL** com schema `keymaster`
- **Migrations gerenciadas pelo Flyway** — o Hibernate opera com `ddl-auto=none`
- Arquivos em `src/main/resources/db/migration/`, nomenclatura `V{NNN}__descricao.sql`

| Migration | Descrição |
|---|---|
| `V001` | Criação do schema |
| `V002` | Tabelas `users`, `tenants`, `user_tenants` |
| `V003` | Índices em `keycloak_id`, `name`, `client_id` |

**Modelo multi-tenant:** um único realm Keycloak. Tenants são pré-registrados no banco local. Vínculos user-tenant ficam na tabela `user_tenants` com role padrão `["user"]` no primeiro acesso. O contexto de tenant é passado via header `X-Tenant-ID`.

---

## Testes

```bash
./mvnw test
```

| Camada | Tipo | Tecnologia |
|---|---|---|
| Use cases | Unitário | JUnit + Mockito (sem anotação Spring) |
| Controllers | `@WebMvcTest` | MockMvc + `@MockitoBean` |
| Repositories | `@DataJpaTest` | H2 em memória |

> **Atenção:** `KeymasterApplicationTests` requer o banco no ar ou configuração de Testcontainers — ainda não implementado.

---

## Troubleshooting

### 401 em endpoint protegido
1. Header `Authorization: Bearer <token>` presente?
2. Token do realm correto? Verificar claim `iss` em [jwt.io](https://jwt.io)
3. `issuer-uri` no `application.properties` bate com o realm?
4. `GET /api/test/claims` — inspecionar claims do token

### 403 com token válido
1. `GET /api/test/roles` — ver roles que o Spring enxerga
2. Roles chegam como `ROLE_admin`? O converter deve prefixar com `ROLE_`
3. Verificar `SecurityConfig.keycloakJwtAuthenticationConverter()`

### Startup falha
1. `docker ps` — Postgres e Keycloak no ar?
2. `docker logs costa-keycloak | grep "Miguel-Costa"` — realm importado?
3. `application-local.properties` tem `KC_CLIENT_ID` e `KC_CLIENT_SECRET`?
4. Flyway com erro: verificar se schema `keymaster` existe no banco

---

## Documentação

| Arquivo | Conteúdo |
|---|---|
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Fonte da verdade: camadas, padrões DP-001 a DP-006, fluxos, convenções |
| [`docs/CHANGELOG.md`](docs/CHANGELOG.md) | Histórico de sprints e entregas |
| [`CLAUDE.md`](CLAUDE.md) | Instruções operacionais para IAs trabalhando no projeto |

---

## Sprints

| Sprint | Status | Escopo |
|---|---|---|
| Sprint 0 | ✅ Entregue | Fundação: arquitetura, Docker, SecurityConfig, Keycloak |
| Sprint 1 | ✅ Entregue | Validação de token (`POST /auth/validate`) |
| Sprint 2 | ✅ Entregue | Gestão de usuários multi-tenant |
| Sprint 3 | ✅ Entregue | CRUD de tenants |
| Sprint 4 | ✅ Entregue | Vínculos manuais user-tenant (assign/list/remove) |
| Sprint 5 | 🔜 Backlog | KeycloakClient real: validar e criar usuários via Admin API |
| Sprint 6 | 🔜 Backlog | Controle de uso: `access_logs`, quota, integração com `/auth/validate` |
