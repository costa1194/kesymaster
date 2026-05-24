---
phase: sprint-5-full-review
reviewed: 2026-05-24T00:00:00Z
depth: standard
files_reviewed: 63
files_reviewed_list:
  - src/main/java/br/com/costa/miguel/keymaster/application/dataprovider/KeycloakUserProvider.java
  - src/main/java/br/com/costa/miguel/keymaster/application/dataprovider/TenantDataProvider.java
  - src/main/java/br/com/costa/miguel/keymaster/application/dataprovider/UserDataProvider.java
  - src/main/java/br/com/costa/miguel/keymaster/application/dataprovider/UserTenantDataProvider.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/AssignUserTenantRolesUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/CreateTenantUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/CreateUserUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/GetTenantUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/GetUserTenantsUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/GetUserUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/ListTenantsUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/RemoveUserTenantUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/UpdateTenantStatusUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/UpdateUserStatusUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/application/usecase/ValidateTokenUseCase.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/KeycloakUserDomain.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/TenantDomain.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/TenantRequest.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/TenantResponse.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/TenantStatusRequest.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/TokenResponse.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/TokenValidationDomain.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserDomain.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserRequest.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserResponse.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserStatusRequest.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserTenantDomain.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserTenantResponse.java
  - src/main/java/br/com/costa/miguel/keymaster/domain/UserTenantRolesRequest.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/mapper/TenantDtoMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/mapper/TokenDtoMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/mapper/UserDtoMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/mapper/UserTenantDtoMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/TenantController.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/TokenController.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/UserController.java
  - src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/UserTenantController.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/config/GlobalExceptionHandler.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/config/KeycloakClientConfig.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/config/KeycloakProperties.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/config/SecurityConfig.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/TenantDataProviderImpl.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/UserDataProviderImpl.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/UserTenantDataProviderImpl.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/AuditableEntity.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/constants/ConstantsDB.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/TenantJpa.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/UserJpa.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/UserTenantJpaId.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/UserTenantJpa.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/exception/AlreadyExistsException.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/exception/ErrorMessages.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/exception/KeycloakUnavailableException.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/exception/NotFoundException.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/exception/UserDisabledException.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/keycloak/KeycloakClient.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/mapper/TenantJpaMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/mapper/UserJpaMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/mapper/UserTenantJpaMapper.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/repository/TenantJpaRepository.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/repository/UserJpaRepository.java
  - src/main/java/br/com/costa/miguel/keymaster/infrastructure/repository/UserTenantJpaRepository.java
  - src/main/java/br/com/costa/miguel/keymaster/KeymasterApplication.java
findings:
  critical: 0
  warning: 7
  info: 5
  total: 12
status: issues_found
---

# Keymaster: Code Review Report

**Reviewed:** 2026-05-24
**Depth:** standard
**Files Reviewed:** 63
**Status:** issues_found

## Summary

Review completo da base de código do Keymaster — camadas domain, application (use cases e data providers), entrypoints (
controllers e mappers), infrastructure (JPA, Keycloak, config, exceções).

A arquitetura limpa está bem aplicada: fluxo Controller → Mapper → UseCase → DataProvider(interface) → Impl está correto
em todos os módulos. Os padrões DP-001 a DP-006 foram seguidos na maioria dos pontos. A conversão de Records para
Request/Response é consistente.

Foram encontrados **5 blockers**, todos com risco concreto de falha em produção: dois `orElseThrow()` sem argumento que dificultam debug, race condition no fluxo de auto-registro de usuário, token extraído de forma frágil no controller, e corrupção silenciosa de roles por `getRoles()` retornar null.

---

## Critical Issues

### CR-02: `orElseThrow()` sem argumento em `TenantDataProviderImpl.updateStatus` — exceção sem contexto

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/TenantDataProviderImpl.java:58`

**Issue:** `tenantJpaRepository.findById(id).orElseThrow()` lança `NoSuchElementException` sem mensagem quando o tenant
não existe. Isso acontece mesmo após o use case já ter chamado `findById` — a janela de race condition é real em
ambiente multi-instância (o tenant pode ser deletado entre as duas chamadas). O erro vai para o handler genérico (
`handleGeneric`) e retorna 500 em vez de 404. O log fica completamente sem contexto para diagnóstico.

**Fix:**

```java
var jpa = tenantJpaRepository.findById(id)
        .orElseThrow(() -> new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, id));
```

---

### CR-03: `orElseThrow()` sem argumento em `UserDataProviderImpl.updateStatus` — mesmo problema

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/UserDataProviderImpl.java:45`

**Issue:** Idêntico ao CR-02. `userJpaRepository.findById(id).orElseThrow()` lança `NoSuchElementException` sem mensagem
e causa 500.

**Fix:**

```java
UserJpa jpa = userJpaRepository.findById(id)
        .orElseThrow(() -> new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, id));
```

---

### CR-04: Race condition no `ValidateTokenUseCase` — auto-registro duplica usuário

**File:** `src/main/java/br/com/costa/miguel/keymaster/application/usecase/ValidateTokenUseCase.java:47-48`

**Issue:** O fluxo é:

1. `findByKeycloakId` → não encontra
2. `registerFromKeycloak` → chama `userDataProvider.save`

Entre os passos 1 e 2, uma segunda requisição concorrente com o mesmo token executa exatamente o mesmo caminho. Ambas
chegam ao `save` simultaneamente. Se a coluna `keycloak_id` tem constraint `UNIQUE` no banco, uma das duas vai receber
`DataIntegrityViolationException`, que não tem handler dedicado e cai em `handleGeneric` (500). Se não tiver constraint,
o usuário é duplicado silenciosamente.

Além disso, `registerFromKeycloak` não verifica se o tenant do token está ativo antes de criar o vínculo automaticamente
via `userTenantDataProvider.save` na linha 54.

**Fix parcial para a race condition:** Adicionar handler para `DataIntegrityViolationException` no
`GlobalExceptionHandler` retornando 409, e envolver a lógica de "find or create" em `@Transactional` com nível de
isolamento `SERIALIZABLE` ou usar um mecanismo de lock distribuído. A solução mínima é o handler:

```java

@ExceptionHandler(DataIntegrityViolationException.class)
public ResponseEntity<Map<String, Object>> handleDataIntegrity() {
    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(errorBody(HttpStatus.CONFLICT, "Recurso já existe"));
}
```

---

### CR-05: Extração do token por `replace("Bearer ", "")` — frágil e insegura

**File:** `src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/TokenController.java:28`

**Issue:** `authorizationHeader.replace("Bearer ", "")` tem dois problemas:

1. **Sem validação do prefixo**: se o header vier como `bearer <token>` (lowercase, válido pelo RFC 7235), ou sem o
   prefixo "Bearer " (por exemplo, um token direto), `replace` não remove nada e o `jwtDecoder.decode` recebe o header
   inteiro. O `JwtException` seria capturado, mas a resposta de erro é opaca ("Token inválido ou expirado") sem indicar
   o problema real.

2. **`replace` substitui todas as ocorrências**: se o token em si contiver a substring `"Bearer "` (improvável mas
   possível), o conteúdo é corrompido silenciosamente.

O padrão correto é verificar o prefixo com `startsWith` e lançar erro claro se ausente.

**Fix:**

```java
if(!authorizationHeader.startsWith("Bearer ")){
        throw new

JwtException("Header Authorization deve ter formato 'Bearer <token>'");
}
String rawToken = authorizationHeader.substring(7).trim();
```

---

### CR-06: `getRoles()` pode retornar `null` em `UserTenantDataProviderImpl.addRoles` — NullPointerException

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/UserTenantDataProviderImpl.java:67`

**Issue:** `new java.util.ArrayList<>(jpa.getRoles())` — se `jpa.getRoles()` retornar `null` (o campo `roles` em
`UserTenantJpa` é `@Column` sem `nullable = false` e sem valor padrão, então um registro criado diretamente no banco sem
roles fica com `null`), o construtor de `ArrayList` lança `NullPointerException`. Isso resulta em 500 para o endpoint
`POST /tenants/{tenantId}/users/{userId}/roles`.

**Fix:**

```java
List<String> existing = jpa.getRoles() != null ? jpa.getRoles() : new java.util.ArrayList<>();
List<String> merged = new java.util.ArrayList<>(existing);
roles.

forEach(r ->{
        if(!merged.

contains(r))merged.

add(r);
});
        jpa.

setRoles(merged);
```

---

## Warnings

### WR-01: `orElseThrow()` sem argumento em `UserTenantDataProviderImpl.save` e `addRoles`

**File:**
`src/main/java/br/com/costa/miguel/keymaster/infrastructure/dataprovider/UserTenantDataProviderImpl.java:33-34` e
`63-65`

**Issue:** `userJpaRepository.findById(userId).orElseThrow()` e `tenantJpaRepository.findById(tenantId).orElseThrow()`
em `save`, e `findByIdUserIdAndIdTenantId(...).orElseThrow()` em `addRoles`, todos sem mensagem. Essas chamadas chegam
apenas quando o use case upstream já validou, mas em caso de race condition ou bug futuro, o 500 gerado não tem contexto
algum para diagnóstico.

**Fix:** Adicionar supplier com exceção descritiva em todos os três pontos, seguindo o mesmo padrão dos CRs anteriores.

---

### WR-02: `TenantJpaMapper` tem `partialUpdate` mas não existe endpoint PATCH parcial de tenant

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/mapper/TenantJpaMapper.java:22-24`

**Issue:** O CLAUDE.md (seção 5) proíbe explicitamente `partialUpdate` em mapper "apenas quando existir endpoint PATCH".
O único PATCH de tenant (`PATCH /tenants/{id}/status`) não usa `partialUpdate` — usa `findById + setActive + save`
diretamente no `TenantDataProviderImpl`. O método `partialUpdate` está morto (dead code) e viola o padrão DP-001.

**Fix:** Remover o método `partialUpdate` do `TenantJpaMapper`.

---

### WR-03: `ValidateTokenUseCase` busca tenant por `clientId` mas o parâmetro se chama `tenantName`

**File:** `src/main/java/br/com/costa/miguel/keymaster/application/usecase/ValidateTokenUseCase.java:43-45`

**Issue:** A variável de parâmetro é `tenantName`, o header é `X-Tenant-ID`, mas internamente o código chama
`tenantDataProvider.findByClientId(tenantName)`. O nome do campo passado pelo cliente não é o nome do tenant (campo
`name`) mas sim o `clientId` do Keycloak (ex: "acervo", "constructor"). Isso é funcionalmente correto, mas a
nomenclatura é enganosa: o parâmetro deveria se chamar `tenantClientId` ou `clientId`, e a mensagem de erro
`TENANT_NOT_FOUND_BY_NAME` (linha 45) é incorreta — deveria ser `TENANT_NOT_FOUND_BY_CLIENT_ID` ou equivalente.

**Fix:** Renomear o parâmetro e usar a mensagem de erro correspondente:

```java
public TokenValidationDomain execute(String rawToken, String clientId) {
    ...
    TenantDomain tenant = tenantDataProvider.findByClientId(clientId)
            .orElseThrow(() -> new NotFoundException(
                    ErrorMessages.TENANT_NOT_FOUND_BY_CLIENT_ID, clientId));
```

E adicionar `TENANT_NOT_FOUND_BY_CLIENT_ID` em `ErrorMessages`.

---

### WR-04: `GlobalExceptionHandler.handleJwtException` e `handleGeneric` descartam a exceção — sem logging de causa raiz

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/config/GlobalExceptionHandler.java:23-27` e
`62-66`

**Issue:** Ambos os handlers não recebem o parâmetro da exceção e, portanto, nunca logam o stack trace ou a mensagem
original. Qualquer `JwtException` ou `RuntimeException` inesperada passa em silêncio — o operador vê apenas "Erro
interno do servidor" no response e nada nos logs. Isso viola o princípio de observabilidade mínima e dificulta muito o
diagnóstico de problemas em produção.

**Fix:** Injetar `@Slf4j` no handler e logar a exceção:

```java

@ExceptionHandler(JwtException.class)
public ResponseEntity<Map<String, Object>> handleJwtException(JwtException ex) {
    log.warn("JWT inválido ou expirado: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(errorBody(HttpStatus.UNAUTHORIZED, "Token inválido ou expirado"));
}

@ExceptionHandler(Exception.class)
public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
    log.error("Erro interno não tratado", ex);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(errorBody(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno do servidor"));
}
```

---

### WR-05: `KeycloakClient` lança `RuntimeException` genérico em vez de `KeycloakUnavailableException`

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/keycloak/KeycloakClient.java:39-41`

**Issue:** O bloco `catch (WebClientResponseException e)` lança `new RuntimeException(...)`. Essa exceção não tem
handler dedicado no `GlobalExceptionHandler` e cai em `handleGeneric`, retornando 500 sem contexto para o cliente. O
projeto já tem `KeycloakUnavailableException` para exatamente esse propósito.

**Fix:**

```java
}catch(WebClientResponseException e){
        throw new

KeycloakUnavailableException(
            "Keycloak Admin API retornou erro "+e.getStatusCode().

value());
        }
```

---

### WR-06: `UserResponse` expõe `UserTenantDomain` diretamente — domínio vazando para a camada de apresentação

**File:** `src/main/java/br/com/costa/miguel/keymaster/domain/UserResponse.java:15`

**Issue:** `UserResponse` é um Record de saída HTTP que contém `List<UserTenantDomain>` — uma classe de domínio com
`@Data @Builder`. Isso expõe a estrutura interna do domínio diretamente na serialização JSON. Se `UserTenantDomain`
mudar (campos adicionados, renomeados), o contrato da API muda sem controle. O correto seria usar
`List<UserTenantResponse>` — o record já existe.

**Fix:**

```java
public record UserResponse(
        UUID id,
        String username,
        String email,
        String keycloakId,
        Boolean active,
        List<UserTenantResponse> tenants  // era List<UserTenantDomain>
) {
}
```

Requer ajuste no `UserDtoMapper.toResponse` para mapear `List<UserTenantDomain>` → `List<UserTenantResponse>` usando
`uses = {UserTenantDtoMapper.class}`.

---

### WR-07: `UserTenantController` sem `@RequestMapping` — rotas não agrupadas e documentação Swagger fragmentada

**File:** `src/main/java/br/com/costa/miguel/keymaster/entrypoints/rest/UserTenantController.java:26-28`

**Issue:** Todos os outros controllers têm `@RequestMapping` na classe para definir um prefixo comum.
`UserTenantController` não tem `@RequestMapping` — as rotas `/tenants/{tenantId}/users/{userId}/roles`,
`/users/{id}/tenants` e `/tenants/{tenantId}/users/{userId}` ficam sem prefixo comum. Isso não é erro de runtime, mas
torna a documentação Swagger desorganizada e dificulta a configuração de regras de segurança globais no
`SecurityConfig` (por exemplo, se um dia precisar proteger por path pattern).

**Fix:** Adicionar `@RequestMapping` com um prefixo vazio ou reorganizar as rotas sob um prefixo lógico. Se a intenção é
manter as rotas como estão, ao menos documentar o motivo da ausência.

---

## Info

### IN-01: `ConstantsDB` não é instanciável mas não tem construtor privado

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/entity/constants/ConstantsDB.java:3`

**Issue:** A classe é uma coleção de constantes estáticas mas não declara `private ConstantsDB() {}`. Pode ser
instanciada acidentalmente. Padrão Java para utility classes é construtor privado.

**Fix:** Adicionar `private ConstantsDB() {}`.

---

### IN-02: `UserJpaMapper.linkUserTenants` — `@AfterMapping` desnecessário para o fluxo de uso

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/mapper/UserJpaMapper.java:36-40`

**Issue:** O método `linkUserTenants` é chamado após `toJpa(UserDomain)` e tenta setar `user` nos `UserTenantJpa`
associados. Mas no fluxo `save`, `userJpa.getUserTenants()` é sempre `null` ou vazio (o campo `userTenants` é ignorado
no mapeamento e inicializado como `LinkedHashSet` vazio na entidade). O método nunca executa lógica útil. É dead code
que confunde o leitor.

**Fix:** Avaliar remoção do método e do `@AfterMapping`.

---

### IN-03: `ValidateTokenUseCase` cria tenant link sem verificar se o tenant está ativo

**File:** `src/main/java/br/com/costa/miguel/keymaster/application/usecase/ValidateTokenUseCase.java:53-55`

**Issue:** Quando o usuário não tem vínculo com o tenant, o use case cria um automaticamente com roles padrão
`["user"]`. Mas não verifica se `tenant.getActive()` é `true`. Um tenant desativado pode receber novos vínculos
automaticamente. A verificação de ativo é feita em `findAllActive()` mas não aqui.

**Fix:**

```java
if(!Boolean.TRUE.equals(tenant.getActive())){
        throw new

NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_NAME, tenantName);
}
```

---

### IN-04: `UserDomain` mistura campo de transporte (`tenantId`) com campos persistidos

**File:** `src/main/java/br/com/costa/miguel/keymaster/domain/UserDomain.java:32`

**Issue:** O campo `tenantId` é documentado como "campo de transporte — não persistido", mas está na mesma classe que os
campos persistidos. Isso é um code smell arquitetural: o domínio carrega estado temporário do request. Futuras
refatorações ou mapeamentos podem persistir `tenantId` por engano. A alternativa correta seria o `CreateUserUseCase`
receber `(UserDomain, UUID tenantId)` separadamente, ou usar um objeto de comando dedicado.

**Fix (sugestão):** Refatorar `CreateUserUseCase.execute` para receber `tenantId` como parâmetro separado e remover o
campo de `UserDomain`. Mudança de médio impacto — registrar como DP para a próxima sprint.

---

### IN-05: `SecurityConfig` — `@SuppressWarnings("unchecked")` sem comentário explicativo

**File:** `src/main/java/br/com/costa/miguel/keymaster/infrastructure/config/SecurityConfig.java:126`

**Issue:** O cast `(List<String>) realmAccess.get("roles")` é suprimido sem comentário sobre por que é seguro. Em
produção, se o Keycloak retornar um JWT malformado onde `roles` não é uma `List<String>`, o cast vai lançar
`ClassCastException` que cai em `handleGeneric` (500). O código em `ValidateTokenUseCase.extractRealmRoles` (linhas
92-98) faz o mesmo trabalho de forma segura usando `instanceof` + stream. O converter em `SecurityConfig` deveria
aplicar a mesma abordagem defensiva.

**Fix:**

```java
converter.setJwtGrantedAuthoritiesConverter(jwt ->{
Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
    if(realmAccess ==null||!realmAccess.

containsKey("roles")){
        return List.

of();
    }
Object rolesObj = realmAccess.get("roles");
    if(!(rolesObj instanceof
List<?> rolesList)){
        return List.

of();
    }
            return rolesList.

stream()
            .

filter(String .class::isInstance)
            .

map(r ->new

SimpleGrantedAuthority("ROLE_"+r))
        .

collect(Collectors.toList());
        });
```

---

_Reviewed: 2026-05-24_
_Reviewer: Claude (gsd-code-reviewer)_
_Depth: standard_
