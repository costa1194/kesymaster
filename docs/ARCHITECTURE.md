# ARCHITECTURE.md — Padrão Miguel Costa

> Fonte da verdade para padrões técnicos, decisões de design e convenções do projeto.
> Consultar antes de gerar qualquer código. O `CLAUDE.md` referencia este documento.

---

## Visão geral

O Keymaster segue uma adaptação pessoal da **Clean Architecture**, organizada em quatro camadas.
A regra fundamental é: **as dependências só apontam para dentro** — camadas externas conhecem
as internas, nunca o contrário.

```
mais externo
┌─────────────────────────────────────────┐
│  entrypoints  (Controllers, endpoints)  │
│  ┌───────────────────────────────────┐  │
│  │  infrastructure  (JPA, Keycloak)  │  │
│  │  ┌─────────────────────────────┐  │  │
│  │  │  application  (Use cases,   │  │  │
│  │  │  DataProvider interfaces)   │  │  │
│  │  │  ┌───────────────────────┐  │  │  │
│  │  │  │  domain  (DTOs puros) │  │  │  │
│  │  │  └───────────────────────┘  │  │  │
│  │  └─────────────────────────────┘  │  │
│  └───────────────────────────────────┘  │
└─────────────────────────────────────────┘
mais interno
```

---

## Por que cada camada está no seu nível

| Camada           | Nível        | Motivo                                                                                 |
|------------------|--------------|----------------------------------------------------------------------------------------|
| `domain`         | mais interno | Nunca muda por causa de tecnologia. É o modelo do negócio.                             |
| `application`    | segundo      | Contém as regras de negócio. Muda quando o negócio muda, não quando a tecnologia muda. |
| `infrastructure` | terceiro     | Detalhe técnico — banco, Keycloak, configs. Serve a `application`, não o contrário.    |
| `entrypoints`    | mais externo | Forma de expor a API. Muda quando o contrato HTTP muda.                                |

**Critério prático:** se você trocar PostgreSQL por MongoDB, só `infrastructure` muda.
Se você trocar a regra de negócio, `application` muda e `infrastructure` se adapta.
`domain` e `application` nunca importam nada de `infrastructure` ou `entrypoints`.

---

## Inversão de dependência — quando e por quê

A inversão é necessária quando uma camada **mais interna** precisa de algo que só existe
numa camada **mais externa**.

```
UseCase → UserDataProvider (interface em application)
                ↑
    UserDataProviderImpl (infrastructure implementa)
```

`infrastructure` passa a depender de `application` — a seta foi invertida para dentro.
**O `UseCase` não precisa de interface** porque quem depende dele é o `Controller` (camada mais externa).

---

## Estrutura de pacotes

```
br.com.costa.miguel.keymaster
├── entrypoints/
│   └── rest/
│       ├── UserController.java
│       └── mapper/
│           └── UserDtoMapper.java
├── application/
│   ├── usecase/
│   │   └── CreateUserUseCase.java
│   └── dataprovider/
│       ├── UserDataProvider.java         (interface)
│       └── KeycloakUserProvider.java     (interface — ver DP-008)
├── infrastructure/
│   ├── dataprovider/
│   │   └── UserDataProviderImpl.java
│   ├── mapper/
│   │   └── UserJpaMapper.java
│   ├── repository/
│   │   ├── UserJpaRepository.java
│   │   └── UserJdbcRepository.java       (queries complexas)
│   ├── entity/
│   │   ├── UserJpa.java
│   │   ├── AuditableEntity.java
│   │   └── constants/
│   │       └── ConstantsDB.java
│   ├── exception/
│   │   ├── NotFoundException.java              (ver DP-002)
│   │   ├── AlreadyExistsException.java         (ver DP-002)
│   │   ├── UserDisabledException.java          (ver DP-002)
│   │   ├── KeycloakUnavailableException.java   (ver DP-002, DP-008)
│   │   └── ErrorMessages.java                  (ver DP-002)
│   ├── keycloak/
│   │   └── KeycloakClient.java                 (ver DP-008)
│   └── config/
│       ├── SecurityConfig.java
│       ├── KeycloakClientConfig.java
│       ├── KeycloakProperties.java
│       └── GlobalExceptionHandler.java
└── domain/
    ├── UserDomain.java             (@Builder — ver DP-007)
    ├── UserRequest.java            (record — ver DP-007)
    ├── UserResponse.java           (record — ver DP-007)
    ├── UserStatusRequest.java      (record — ver DP-007)
    ├── UserTenantDomain.java       (@Builder — ver DP-007)
    ├── UserTenantResponse.java     (record — ver DP-007)
    ├── UserTenantRolesRequest.java (record — ver DP-007)
    ├── TenantDomain.java           (@Builder — ver DP-007)
    ├── TenantRequest.java          (record — ver DP-007)
    ├── TenantResponse.java         (record — ver DP-007)
    ├── TenantStatusRequest.java    (record — ver DP-007)
    ├── TokenValidationDomain.java  (@Builder — ver DP-007)
    ├── TokenResponse.java          (record — ver DP-007)
    └── KeycloakUserDomain.java     (@Builder + @JsonIgnoreProperties — ver DP-007, DP-008)
```

---

## Camadas e responsabilidades

### entrypoints/

- Apenas `@RestController`, sem lógica de negócio
- Recebe `Request` / `Filter`, devolve `Response`
- Toda conversão passa pelo `DtoMapper` — ver **DP-004**
- Não conhece `JpaEntity` nem `DataProviderImpl`

### application/

- Use cases anotados com `@Component`, nunca `@Service`
- Use cases não têm interface — só `DataProvider` tem interface
- Recebem e devolvem apenas `Domain` DTOs
- Injeção via construtor (`@RequiredArgsConstructor`)

### infrastructure/

- `DataProviderImpl` implementa interface de `application/dataprovider/`
- Toda conversão `Domain ↔ JpaEntity` via `JpaMapper` — nunca conversão manual
- `JpaRepository` para CRUD simples; `JdbcRepository` para 2+ joins ou paginação dinâmica
- `JpaEntity` nunca sai da camada `infrastructure`
- Campos de auditoria em `AuditableEntity` (`@MappedSuperclass`)
- Exceções seguem **DP-002**

### domain/

- DTOs puros: sem `@Component`, sem lógica, sem imports de `infrastructure` ou `entrypoints`
- `@link` no Javadoc para a `JpaEntity` é **permitido e encorajado**
- `import` de `infrastructure` no código Java é **proibido**

---

## Fluxo completo (exemplo: criar usuário)

```
HTTP POST /users  {body: UserRequest}
  │
  ▼
UserController
  │  userDtoMapper.toDomain(request)                        [DP-001, DP-004]
  ▼
CreateUserUseCase.execute(UserDomain)
  │  tenantDataProvider.findById(...)  → NotFoundException   [DP-002]
  │  userDataProvider.findByKeycloakId(...) → AlreadyExistsException [DP-002]
  │  userDataProvider.save(domain)
  │  userTenantDataProvider.save(userId, tenantId, ["user"])
  ▼
UserDataProviderImpl
  │  userJpaMapper.toJpa(domain)                            [DP-001]
  │  userJpaRepository.save(jpa)
  │  userJpaMapper.toDomain(savedJpa)                       [DP-001]
  ▼
UseCase devolve UserDomain
  │  userDtoMapper.toResponse(domain)                       [DP-001, DP-004]
  ▼
HTTP 201  {body: UserResponse}
```

---

## Infraestrutura de dados

- **Banco:** PostgreSQL, schema `keymaster`
- **Migrations:** Flyway — `resources/db/migration/`, nomenclatura `V{NNN}__descricao.sql`
- **JPA:** `ddl-auto=none` — banco gerenciado exclusivamente pelo Flyway
- **Keycloak:** banco separado (`keycloak`), gerenciado pelo próprio Keycloak

---

## Convenções de nomenclatura

| Componente                 | Sufixo             | Exemplo                                                    |
|----------------------------|--------------------|------------------------------------------------------------|
| Controller                 | `Controller`       | `UserController`                                           |
| Use case                   | `UseCase`          | `CreateUserUseCase`                                        |
| DataProvider interface     | `DataProvider`     | `UserDataProvider`                                         |
| DataProvider implementação | `DataProviderImpl` | `UserDataProviderImpl`                                     |
| Mapper entrypoint          | `DtoMapper`        | `UserDtoMapper`                                            |
| Mapper infra               | `JpaMapper`        | `UserJpaMapper`                                            |
| JPA Entity                 | `Jpa`              | `UserJpa`                                                  |
| JPA Repository             | `JpaRepository`    | `UserJpaRepository`                                        |
| JDBC Repository            | `JdbcRepository`   | `UserJdbcRepository`                                       |
| Domain DTO                 | `Domain`           | `UserDomain`                                               |
| Request DTO                | `Request`          | `UserRequest`                                              |
| Response DTO               | `Response`         | `UserResponse`                                             |
| Filter DTO                 | `Filter`           | `UserFilter`                                               |
| Exceções                   | —                  | `NotFoundException`, `AlreadyExistsException` (ver DP-002) |

---

## Dependências principais (pom.xml)

| Dependência                                                 | Motivo                                              |
|-------------------------------------------------------------|-----------------------------------------------------|
| `spring-boot-starter-webmvc`                                | REST controllers                                    |
| `spring-boot-starter-oauth2-resource-server`                | Validação de JWT recebido                           |
| `spring-boot-starter-security-oauth2-client`                | client_credentials para Keycloak Admin API          |
| `spring-boot-starter-webflux`                               | WebClient para chamadas HTTP ao Keycloak            |
| `spring-boot-starter-data-jpa`                              | JPA + Hibernate                                     |
| `spring-boot-starter-flyway` + `flyway-database-postgresql` | Migrations                                          |
| `postgresql`                                                | Driver PostgreSQL                                   |
| `mapstruct` + `mapstruct-processor`                         | Geração de mappers em compile time                  |
| `lombok`                                                    | Redução de boilerplate                              |
| `spring-boot-starter-test`                                  | JUnit + Mockito + MockMvc                           |
| `spring-boot-starter-webmvc-test`                           | `@WebMvcTest` no Spring Boot 4 (ver DP-003, DP-005)            |
| `spring-boot-starter-data-jpa-test`                         | `@DataJpaTest`, `TestEntityManager`, `@AutoConfigureTestDatabase` no SB4 (ver DP-005) |
| `spring-security-test`                                      | `jwt()` mock para testes de controller                         |
| `h2` (test)                                                 | Banco em memória para `@DataJpaTest`                           |
| `spring-boot-testcontainers`                                | Suporte a `@Testcontainers` no Spring Boot 4                   |
| `testcontainers:postgresql` + `testcontainers:junit-jupiter`| Container PostgreSQL real para `@SpringBootTest`               |

---

## ══════════════════════════════════════════════════

## DECISÕES DE PADRÃO (DP)

## ══════════════════════════════════════════════════

> Ao surgir um padrão novo, adicionar uma entrada aqui.
> Formato: `[DP-NNN] Título`, contexto, decisão, exemplos.
> O `CLAUDE.md` não duplica estas decisões — apenas lista os IDs relevantes.

---

### [DP-001] Mappers — abstract class, nomenclatura e regras de ignore

**Decisão:** todos os mappers MapStruct são `abstract class`, nunca `interface`.

**Motivo:** permite `@AfterMapping` e `@Autowired` quando necessário, sem custo extra.

**Anotação obrigatória em todos os mappers:**

```java
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
```

**Nomenclatura de métodos:**

| Mapper      | Método                       | Direção                                                |
|-------------|------------------------------|--------------------------------------------------------|
| `DtoMapper` | `toDomain(request)`          | Request → Domain                                       |
| `DtoMapper` | `toResponse(domain)`         | Domain → Response                                      |
| `JpaMapper` | `toJpa(domain)`              | Domain → JpaEntity                                     |
| `JpaMapper` | `toDomain(jpa)`              | JpaEntity → Domain                                     |
| `JpaMapper` | `partialUpdate(domain, jpa)` | PATCH — **opcional**, só quando existir endpoint PATCH |

**Campos sem correspondência devem ser ignorados explicitamente** para evitar warnings:

```java
// Exemplo: UserJpaMapper
@Mapping(target = "tenants", ignore = true)   // populado separadamente pelo DataProvider
@Mapping(target = "tenantId", ignore = true)  // campo de transporte, não existe no banco
public abstract UserDomain toDomain(UserJpa jpa);

@Mapping(target = "userTenants", ignore = true) // relacionamento gerenciado pelo DataProvider
public abstract UserJpa toJpa(UserDomain domain);
```

**`uses` só é necessário** quando o MapStruct precisa converter um tipo aninhado automaticamente.
Se o campo aninhado for populado manualmente pelo DataProvider, `uses` não é necessário.

**Configuração IntelliJ JPA Buddy:**
`Settings → JPA Buddy → Mapper → MapStruct` → Mapper type: `Abstract Class`

---

### [DP-002] Exceções — classes genéricas + ErrorMessages

**Decisão:** não criar uma classe de exceção por entidade. Usar duas classes genéricas
com mensagens centralizadas em `ErrorMessages`.

**Motivação:** `UserNotFoundException`, `TenantNotFoundException` etc. têm estrutura idêntica.
Criar uma classe por entidade gera código repetido sem valor.

**Classes disponíveis em `infrastructure/exception/`:**

```java
// Para recursos não encontrados → HTTP 404
throw new NotFoundException(ErrorMessages.USER_NOT_FOUND_BY_ID, id);
throw new

NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_NAME, name);

// Para duplicatas → HTTP 409
throw new

AlreadyExistsException(ErrorMessages.USER_ALREADY_EXISTS, keycloakId);
```

**Ao adicionar nova mensagem**, registrar apenas em `ErrorMessages.java`:

```java
public static final String RECURSO_NOT_FOUND = "Recurso não encontrado: %s";
```

**Mapeamento HTTP no `GlobalExceptionHandler`:**

| Exceção                           | Status |
|-----------------------------------|--------|
| `JwtException`                    | 401    |
| `NotFoundException`               | 404    |
| `AlreadyExistsException`          | 409    |
| `UserDisabledException`           | 403    |
| `KeycloakUnavailableException`    | 502    |
| `AuthorizationDeniedException`    | 403    |
| `MethodArgumentNotValidException` | 400    |
| `MissingRequestHeaderException`   | 400    |
| `Exception` (fallback)            | 500    |

---

### [DP-003] Testes — tipo por camada e nomenclatura

**Decisão:** cada camada tem seu tipo de teste. Nunca usar `@SpringBootTest` onde `@WebMvcTest` basta.

| Camada        | Tipo              | Anotação                          |
|---------------|-------------------|-----------------------------------|
| Use case      | Unitário          | nenhuma — JUnit + Mockito         |
| Controller    | `@WebMvcTest`     | `spring-boot-starter-webmvc-test` |
| Repository    | `@DataJpaTest`    | H2 em memória                     |
| Fluxo crítico | `@SpringBootTest` | moderação                         |

**Regra `@WebMvcTest`:** todos os beans injetados no controller precisam de `@MockitoBean`
— use cases **e** mappers.

**Nomenclatura:** `deve[Resultado]Quando[Condição]`, `@DisplayName` em português, estrutura AAA.

---

### [DP-004] Conversão — controller nunca converte manualmente

**Decisão:** o controller delega toda conversão ao `DtoMapper`. Sem builder, setters ou
construtores manuais no controller.

```java
// ❌ proibido no controller
return ResponseEntity.ok(TokenResponse.builder().

username(domain.getUsername()).

build());

// ✅ correto
        return ResponseEntity.

ok(tokenDtoMapper.toResponse(domain));
```

---

### [DP-005] Spring Boot 4 — mudanças de API

| Mudança                       | Spring Boot 3                               | Spring Boot 4                              |
|-------------------------------|---------------------------------------------|--------------------------------------------|
| Mock em testes                | `@MockBean`                                 | `@MockitoBean`                             |
| Pacote `@WebMvcTest`          | `o.s.b.test.autoconfigure.web.servlet`      | `o.s.b.webmvc.test.autoconfigure`          |
| Starter teste MVC             | não separado                                | `spring-boot-starter-webmvc-test`          |
| Pacote `@DataJpaTest`         | `o.s.b.test.autoconfigure.orm.jpa`          | `o.s.b.data.jpa.test.autoconfigure`        |
| Pacote `TestEntityManager`    | `o.s.b.test.autoconfigure.orm.jpa`          | `o.s.b.jpa.test.autoconfigure`             |
| Pacote `@AutoConfigureTestDatabase` | `o.s.b.test.autoconfigure.jdbc`       | `o.s.b.jdbc.test.autoconfigure`            |
| Starter teste JPA             | não separado                                | `spring-boot-starter-data-jpa-test`        |

---

### [DP-006] Logging em controllers — padrão obrigatório

**Decisão:** todo método de endpoint deve ter `log.info` como primeira instrução, usando `@Slf4j` do Lombok.

**Formato obrigatório:**

```
"MÉTODO para {descrição da função} - atributo=valor, atributo=valor"
```

**Exemplos:**

```java
log.info("POST para criar usuário - username={}, email={}", request.getUsername(), request.getEmail());
log.info("GET para buscar tenant - id={}", id);
log.info("PATCH para atualizar status do usuário - id={}, active={}", id, request.getActive());
log.info("DELETE para remover usuário do tenant - tenantId={}, userId={}", tenantId, userId);
log.info("POST para validar token - tenantName={}", tenantName);
```

**Regras:**

- Usar `@Slf4j` (Lombok) na classe — nunca declarar `Logger` manualmente
- Nunca logar dados sensíveis: tokens, senhas, secrets
- Sempre usar placeholders `{}` — nunca concatenação de string
- A descrição deve ser em português e descrever a função do endpoint
- Endpoints sem atributos relevantes usam apenas a descrição: `log.info("GET para listar tenants ativos")`

---

### [DP-007] Domain DTOs — Records para Request/Response, @Builder para Domain

**Decisão:** tipos de entrada e saída HTTP (`*Request`, `*Response`) são Java Records. Tipos
internos processados pelos use cases (`*Domain`) são classes Lombok com `@Builder`.

**Motivação:**

- Records são imutáveis por definição — adequados para dados que entram ou saem da API e não
  devem ser alterados após criados. Eliminam getters/setters/construtores desnecessários.
- Domain objects precisam ser construídos incrementalmente nos use cases (ex.: definir `id` após
  persistência, adicionar `tenants` em etapa separada). `@Builder` e `@Data` habilitam essa
  mutabilidade controlada.
- `KeycloakUserDomain` é exceção: usa `@Builder` pois é desserializado do Keycloak Admin API
  e anotado com `@JsonIgnoreProperties(ignoreUnknown = true)`.

**Exemplos reais:**

```java
// Record — entrada HTTP (imutável, sem Lombok)
public record UserRequest(
        @NotBlank String keycloakId,
        @NotBlank String username,
        @Email @NotBlank String email,
        @NotNull UUID tenantId
) {}

// Record — saída HTTP (imutável, sem Lombok)
public record UserResponse(
        UUID id,
        String username,
        String email,
        String keycloakId,
        Boolean active,
        List<UserTenantDomain> tenants
) {}

// Class com @Builder — processamento interno nos use cases (mutável)
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDomain {
    private UUID id;
    private String username;
    private String email;
    private String keycloakId;
    private Boolean active;
    private List<UserTenantDomain> tenants;
    private UUID tenantId; // campo de transporte — não persistido
}
```

**Regras:**

- `*Request` e `*Response` → sempre `record`, sem Lombok
- `*Domain` → sempre `class` com `@Data @Builder @AllArgsConstructor @NoArgsConstructor`
- Anotações de validação Bean Validation (`@NotBlank`, `@Email`, `@NotNull`) vão no record de Request
- Records de Request PATCH (ex.: `UserStatusRequest`, `TenantStatusRequest`) seguem a mesma regra
- Nunca usar `record` para Domain objects — o `@Builder` pattern gerado pelo Lombok não é compatível

---

### [DP-008] KeycloakClient — integração com Admin API

**Decisão:** a integração com o Keycloak Admin API segue o mesmo padrão de inversão de dependência
dos demais DataProviders: interface em `application/dataprovider/`, implementação em
`infrastructure/keycloak/`.

**Componentes:**

| Componente              | Localização                                    | Responsabilidade                                       |
|-------------------------|------------------------------------------------|--------------------------------------------------------|
| `KeycloakUserProvider`  | `application/dataprovider/KeycloakUserProvider.java` | Interface — contrato que o use case conhece      |
| `KeycloakClient`        | `infrastructure/keycloak/KeycloakClient.java`  | Implementação — faz chamadas HTTP ao Admin API         |
| `KeycloakProperties`    | `infrastructure/config/KeycloakProperties.java`| Configuração: realm, client-id, client-secret          |
| `KeycloakClientConfig`  | `infrastructure/config/KeycloakClientConfig.java` | Configura `WebClient` com `client_credentials`      |

**Fluxo de autenticação:**

O `WebClient` configurado em `KeycloakClientConfig` usa o grant type `client_credentials`
(via `spring-boot-starter-security-oauth2-client`) para obter e renovar automaticamente
o token de acesso ao Keycloak Admin API. O use case não precisa gerenciar tokens.

**Fluxo de uma chamada:**

```
UseCase
  │  keycloakUserProvider.findByKeycloakId(id)   ← interface em application/
  ▼
KeycloakClient
  │  GET /admin/realms/{realm}/users/{id}
  │  via WebClient (token gerenciado automaticamente)
  ▼
  ├─ 200 OK        → Optional.of(KeycloakUserDomain)
  ├─ 404 Not Found → Optional.empty()
  └─ 5xx           → KeycloakUnavailableException → HTTP 502
```

**Tratamento de erros:**

| Situação                  | Comportamento                                           | HTTP resultante |
|---------------------------|---------------------------------------------------------|-----------------|
| Usuário não existe (404)  | `WebClientResponseException.NotFound` → `Optional.empty()` | depende do use case |
| Keycloak indisponível (5xx) | `KeycloakUnavailableException`                        | 502 Bad Gateway |
| Outro erro HTTP           | `RuntimeException` com status code                      | 500             |

**Interface `KeycloakUserProvider`:**

```java
public interface KeycloakUserProvider {

    Optional<KeycloakUserDomain> findByKeycloakId(String keycloakId);

    // método default — não exige implementação adicional
    default boolean existsByKeycloakId(String keycloakId) {
        return findByKeycloakId(keycloakId).isPresent();
    }
}
```

**Regras:**

- O use case injeta `KeycloakUserProvider` (interface) — nunca `KeycloakClient` diretamente
- `KeycloakUnavailableException` é lançada para erros 5xx; erros 4xx que não sejam 404 geram `RuntimeException`
- `KeycloakUserDomain` usa `@JsonIgnoreProperties(ignoreUnknown = true)` para tolerar campos extras retornados pelo Keycloak
- Não logar o token de acesso obtido pelo `client_credentials` em nenhum nível de log

---

*Última atualização: Conversão de Request/Response para Records (DP-007) + integração KeycloakClient (DP-008)*
