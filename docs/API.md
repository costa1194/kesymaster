<!-- generated-by: gsd-doc-writer -->
# API REST — Keymaster

Referência completa dos endpoints HTTP expostos pelo Keymaster.

<!-- VERIFY: URL base em produção -->
**URL base (local):** `http://localhost:8080`

---

## Sumário

- [Autenticação](#autenticação)
- [Formato de erro padrão](#formato-de-erro-padrão)
- [Grupo: Validação de Token](#grupo-validação-de-token)
- [Grupo: Usuários](#grupo-usuários)
- [Grupo: Tenants](#grupo-tenants)
- [Grupo: Vínculos Usuário-Tenant](#grupo-vínculos-usuário-tenant)

---

## Autenticação

Todos os endpoints (exceto `POST /auth/validate`) exigem um token JWT emitido pelo Keycloak no
header `Authorization`.

### Como obter o token

O Keymaster não emite tokens — isso é responsabilidade do Keycloak. Obtenha um token via
Resource Owner Password Credentials ou Authorization Code Flow diretamente no Keycloak:

```bash
# Exemplo com client_credentials (service-to-service)
curl -X POST http://localhost:<KC_PORT>/realms/Miguel-Costa/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials" \
  -d "client_id=<seu-client-id>" \
  -d "client_secret=<seu-client-secret>"
```

### Como enviar o token nas requisições

```http
Authorization: Bearer <token>
```

### Controle de acesso por role

| Endpoint | Role necessária |
|---|---|
| `POST /tenants` | `ROLE_admin` |
| `PATCH /tenants/{id}/status` | `ROLE_admin` |
| `POST /tenants/{tenantId}/users/{userId}/roles` | `ROLE_admin` |
| `DELETE /tenants/{tenantId}/users/{userId}` | `ROLE_admin` |
| Demais endpoints | Qualquer token válido |

As roles são lidas do claim `realm_access.roles` do JWT e prefixadas com `ROLE_` pelo conversor
de autenticação do Spring Security.

---

## Formato de erro padrão

Todos os erros retornam o mesmo envelope JSON:

```json
{
  "timestamp": "2026-05-24T10:00:00.000",
  "status": 404,
  "error": "Not Found",
  "message": "Tenant não encontrado: 3fa85f64-5717-4562-b3fc-2c963f66afa6"
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `timestamp` | `string` | Data e hora do erro (ISO-8601 local) |
| `status` | `integer` | Código HTTP numérico |
| `error` | `string` | Descrição curta do status HTTP |
| `message` | `string` | Mensagem descritiva do erro |

### Tabela de códigos de status

| Status | Situação |
|---|---|
| `400 Bad Request` | Corpo de requisição inválido (validação Bean Validation) ou header obrigatório ausente |
| `401 Unauthorized` | Token JWT ausente, inválido ou expirado |
| `403 Forbidden` | Token válido, mas sem a role necessária; ou usuário desativado no Keycloak |
| `404 Not Found` | Recurso (usuário, tenant ou vínculo) não encontrado |
| `409 Conflict` | Tentativa de criar recurso já existente (keycloakId ou clientId duplicado) |
| `502 Bad Gateway` | Keycloak Admin API indisponível |
| `500 Internal Server Error` | Erro interno inesperado |

---

## Grupo: Validação de Token

### POST /auth/validate

Valida um token JWT e retorna os dados do usuário junto com suas roles globais e as roles
específicas do tenant informado.

**Autenticação:** Bearer Token no header `Authorization`

**Headers obrigatórios:**

| Header | Descrição |
|---|---|
| `Authorization` | `Bearer <token>` |
| `X-Tenant-ID` | Nome do tenant a ser consultado (ex: `acervo`) |

**Request body:** nenhum

**Response — 200 OK:**

```json
{
  "subject": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "username": "joao.silva",
  "email": "joao.silva@exemplo.com",
  "realmRoles": ["user", "offline_access"],
  "tenantRoles": ["editor", "viewer"],
  "tenantId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "tenantName": "acervo",
  "valid": true,
  "tenantLinked": true
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `subject` | `string` (UUID) | `sub` do JWT — identificador do usuário no Keycloak |
| `username` | `string` | Nome de usuário preferido |
| `email` | `string` | E-mail do usuário |
| `realmRoles` | `string[]` | Roles globais do realm Keycloak |
| `tenantRoles` | `string[]` | Roles do usuário no tenant informado via `X-Tenant-ID` |
| `tenantId` | `string` (UUID) | ID interno do tenant no Keymaster |
| `tenantName` | `string` | Nome do tenant |
| `valid` | `boolean` | `true` se o token é válido |
| `tenantLinked` | `boolean` | `true` se o usuário está vinculado ao tenant informado |

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Token válido, dados retornados |
| `400 Bad Request` | Header `Authorization` ou `X-Tenant-ID` ausente |
| `401 Unauthorized` | Token inválido ou expirado |
| `404 Not Found` | Tenant não encontrado com o nome informado |
| `502 Bad Gateway` | Keycloak Admin API indisponível |

**Exemplo completo:**

```bash
curl -X POST http://localhost:8080/auth/validate \
  -H "Authorization: Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -H "X-Tenant-ID: acervo"
```

---

## Grupo: Usuários

### POST /users

Registra no Keymaster um usuário já existente no Keycloak, vinculando-o ao tenant informado
com a role padrão `["user"]`.

**Autenticação:** Bearer Token

**Request body:**

```json
{
  "keycloakId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "username": "joao.silva",
  "email": "joao.silva@exemplo.com",
  "tenantId": "3fa85f64-5717-4562-b3fc-2c963f66afa6"
}
```

| Campo | Tipo | Obrigatório | Validação |
|---|---|---|---|
| `keycloakId` | `string` | Sim | Não pode ser vazio |
| `username` | `string` | Sim | Não pode ser vazio |
| `email` | `string` | Sim | Formato de e-mail válido; não pode ser vazio |
| `tenantId` | `string` (UUID) | Sim | Não pode ser nulo |

**Response — 201 Created:**

```json
{
  "id": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "username": "joao.silva",
  "email": "joao.silva@exemplo.com",
  "keycloakId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "active": true,
  "tenants": [
    {
      "userId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      "tenantId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
      "tenantName": "acervo",
      "roles": ["user"],
      "grantedAt": "2026-05-24T10:00:00"
    }
  ]
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `string` (UUID) | Identificador interno do usuário no Keymaster |
| `username` | `string` | Nome de usuário |
| `email` | `string` | E-mail |
| `keycloakId` | `string` | Identificador do usuário no Keycloak |
| `active` | `boolean` | Status do usuário |
| `tenants` | `objeto[]` | Lista de vínculos com tenants (ver `UserTenantDomain`) |
| `tenants[].userId` | `string` (UUID) | ID do usuário |
| `tenants[].tenantId` | `string` (UUID) | ID do tenant |
| `tenants[].tenantName` | `string` | Nome do tenant |
| `tenants[].roles` | `string[]` | Roles do usuário no tenant |
| `tenants[].grantedAt` | `string` (ISO-8601) | Data/hora de concessão do vínculo |

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `201 Created` | Usuário criado com sucesso |
| `400 Bad Request` | Campos obrigatórios ausentes ou e-mail inválido |
| `401 Unauthorized` | Token ausente ou inválido |
| `404 Not Found` | Tenant informado não encontrado |
| `409 Conflict` | Usuário já cadastrado com o `keycloakId` informado |

---

### GET /users/{id}

Retorna os dados de um usuário pelo ID interno do Keymaster.

**Autenticação:** Bearer Token

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `id` | UUID | ID interno do usuário no Keymaster |

**Request body:** nenhum

**Response — 200 OK:**

```json
{
  "id": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "username": "joao.silva",
  "email": "joao.silva@exemplo.com",
  "keycloakId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "active": true,
  "tenants": [
    {
      "userId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
      "tenantId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
      "tenantName": "acervo",
      "roles": ["user", "editor"],
      "grantedAt": "2026-05-24T10:00:00"
    }
  ]
}
```

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Usuário encontrado |
| `401 Unauthorized` | Token ausente ou inválido |
| `404 Not Found` | Usuário não encontrado com o ID informado |

---

### PATCH /users/{id}/status

Ativa ou desativa um usuário no Keymaster.

**Autenticação:** Bearer Token

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `id` | UUID | ID interno do usuário no Keymaster |

**Request body:**

```json
{
  "active": false
}
```

| Campo | Tipo | Obrigatório | Validação |
|---|---|---|---|
| `active` | `boolean` | Sim | Não pode ser nulo |

**Response — 200 OK:** mesmo formato de `UserResponse` descrito em `GET /users/{id}`.

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Status atualizado com sucesso |
| `400 Bad Request` | Campo `active` ausente ou nulo |
| `401 Unauthorized` | Token ausente ou inválido |
| `404 Not Found` | Usuário não encontrado |

---

## Grupo: Tenants

### POST /tenants

Cria um novo tenant. **Requer role `admin`.**

**Autenticação:** Bearer Token com `ROLE_admin`

**Request body:**

```json
{
  "name": "acervo",
  "clientId": "acervo-client"
}
```

| Campo | Tipo | Obrigatório | Validação |
|---|---|---|---|
| `name` | `string` | Sim | Não pode ser vazio |
| `clientId` | `string` | Sim | Não pode ser vazio; representa o client ID no Keycloak |

**Response — 201 Created:**

```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "name": "acervo",
  "clientId": "acervo-client",
  "active": true
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `id` | `string` (UUID) | Identificador interno do tenant |
| `name` | `string` | Nome do tenant |
| `clientId` | `string` | Client ID correspondente no Keycloak |
| `active` | `boolean` | Status do tenant |

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `201 Created` | Tenant criado com sucesso |
| `400 Bad Request` | Campos obrigatórios ausentes |
| `401 Unauthorized` | Token ausente ou inválido |
| `403 Forbidden` | Token válido, mas sem role `admin` |
| `409 Conflict` | Já existe tenant com o mesmo `name` ou `clientId` |

---

### GET /tenants/{id}

Retorna os dados de um tenant pelo ID interno.

**Autenticação:** Bearer Token

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `id` | UUID | ID interno do tenant |

**Request body:** nenhum

**Response — 200 OK:**

```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "name": "acervo",
  "clientId": "acervo-client",
  "active": true
}
```

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Tenant encontrado |
| `401 Unauthorized` | Token ausente ou inválido |
| `404 Not Found` | Tenant não encontrado com o ID informado |

---

### GET /tenants

Lista todos os tenants ativos.

**Autenticação:** Bearer Token

**Request body:** nenhum

**Response — 200 OK:** array de `TenantResponse`

```json
[
  {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "name": "acervo",
    "clientId": "acervo-client",
    "active": true
  },
  {
    "id": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
    "name": "constructor",
    "clientId": "constructor-client",
    "active": true
  }
]
```

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Lista retornada (pode ser vazia `[]`) |
| `401 Unauthorized` | Token ausente ou inválido |

---

### PATCH /tenants/{id}/status

Ativa ou desativa um tenant. **Requer role `admin`.**

**Autenticação:** Bearer Token com `ROLE_admin`

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `id` | UUID | ID interno do tenant |

**Request body:**

```json
{
  "active": false
}
```

| Campo | Tipo | Obrigatório | Validação |
|---|---|---|---|
| `active` | `boolean` | Sim | Não pode ser nulo |

**Response — 200 OK:** mesmo formato de `TenantResponse` descrito em `GET /tenants/{id}`.

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Status atualizado com sucesso |
| `400 Bad Request` | Campo `active` ausente ou nulo |
| `401 Unauthorized` | Token ausente ou inválido |
| `403 Forbidden` | Token válido, mas sem role `admin` |
| `404 Not Found` | Tenant não encontrado |

---

## Grupo: Vínculos Usuário-Tenant

### POST /tenants/{tenantId}/users/{userId}/roles

Atribui (ou substitui) as roles de um usuário em um tenant. Cria o vínculo caso ainda não exista.
**Requer role `admin`.**

**Autenticação:** Bearer Token com `ROLE_admin`

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `tenantId` | UUID | ID interno do tenant |
| `userId` | UUID | ID interno do usuário no Keymaster |

**Request body:**

```json
{
  "roles": ["editor", "viewer"]
}
```

| Campo | Tipo | Obrigatório | Validação |
|---|---|---|---|
| `roles` | `string[]` | Sim | Lista não pode ser vazia |

**Response — 200 OK:**

```json
{
  "userId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "tenantId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "tenantName": "acervo",
  "roles": ["editor", "viewer"],
  "grantedAt": "2026-05-24T10:00:00"
}
```

| Campo | Tipo | Descrição |
|---|---|---|
| `userId` | `string` (UUID) | ID do usuário |
| `tenantId` | `string` (UUID) | ID do tenant |
| `tenantName` | `string` | Nome do tenant |
| `roles` | `string[]` | Roles atribuídas ao usuário neste tenant |
| `grantedAt` | `string` (ISO-8601) | Data/hora de concessão ou última atualização |

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Roles atribuídas com sucesso |
| `400 Bad Request` | Lista de `roles` ausente ou vazia |
| `401 Unauthorized` | Token ausente ou inválido |
| `403 Forbidden` | Token válido, mas sem role `admin` |
| `404 Not Found` | Usuário ou tenant não encontrado |

---

### GET /users/{id}/tenants

Lista todos os tenants aos quais o usuário está vinculado, junto com suas roles em cada um.

**Autenticação:** Bearer Token

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `id` | UUID | ID interno do usuário no Keymaster |

**Request body:** nenhum

**Response — 200 OK:** array de `UserTenantResponse`

```json
[
  {
    "userId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
    "tenantId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "tenantName": "acervo",
    "roles": ["user", "editor"],
    "grantedAt": "2026-05-24T10:00:00"
  },
  {
    "userId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
    "tenantId": "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
    "tenantName": "constructor",
    "roles": ["user"],
    "grantedAt": "2026-05-20T08:30:00"
  }
]
```

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `200 OK` | Lista retornada (pode ser vazia `[]`) |
| `401 Unauthorized` | Token ausente ou inválido |
| `404 Not Found` | Usuário não encontrado |

---

### DELETE /tenants/{tenantId}/users/{userId}

Remove o vínculo de um usuário com um tenant. **Requer role `admin`.**

**Autenticação:** Bearer Token com `ROLE_admin`

**Parâmetros de path:**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `tenantId` | UUID | ID interno do tenant |
| `userId` | UUID | ID interno do usuário no Keymaster |

**Request body:** nenhum

**Response — 204 No Content:** corpo vazio

**Códigos de status possíveis:**

| Status | Situação |
|---|---|
| `204 No Content` | Vínculo removido com sucesso |
| `401 Unauthorized` | Token ausente ou inválido |
| `403 Forbidden` | Token válido, mas sem role `admin` |
| `404 Not Found` | Vínculo não encontrado para o usuário e tenant informados |

---

## Referência rápida de endpoints

| Método | Path | Descrição | Auth |
|---|---|---|---|
| `POST` | `/auth/validate` | Valida token e retorna dados do usuário no tenant | Bearer Token |
| `POST` | `/users` | Registra usuário (já existente no Keycloak) | Bearer Token |
| `GET` | `/users/{id}` | Busca usuário por ID | Bearer Token |
| `PATCH` | `/users/{id}/status` | Ativa ou desativa usuário | Bearer Token |
| `POST` | `/tenants` | Cria tenant | `ROLE_admin` |
| `GET` | `/tenants/{id}` | Busca tenant por ID | Bearer Token |
| `GET` | `/tenants` | Lista tenants ativos | Bearer Token |
| `PATCH` | `/tenants/{id}/status` | Ativa ou desativa tenant | `ROLE_admin` |
| `POST` | `/tenants/{tenantId}/users/{userId}/roles` | Atribui roles ao usuário no tenant | `ROLE_admin` |
| `GET` | `/users/{id}/tenants` | Lista tenants do usuário | Bearer Token |
| `DELETE` | `/tenants/{tenantId}/users/{userId}` | Remove vínculo usuário-tenant | `ROLE_admin` |
