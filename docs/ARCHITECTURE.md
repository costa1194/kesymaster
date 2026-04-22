# ARCHITECTURE.md — Padrão Miguel Costa

> Documento de referência para desenvolvedores e IAs. Define a estrutura, nomenclatura e
> responsabilidades de cada camada do projeto Keymaster.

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

## Por que `infrastructure` não é a "base"

Na Clean Arch, "infraestrutura" significa **detalhe de implementação** — banco de dados,
APIs externas, frameworks. Esses detalhes ficam na camada externa porque são os que mais mudam
e os que menos devem influenciar as regras do negócio.

O banco serve a aplicação. A aplicação não serve o banco.

---

## Inversão de dependência — quando e por quê

A inversão é necessária quando uma camada **mais interna** precisa de algo que só existe
numa camada **mais externa**.

**Exemplo:** o `CreateUserUseCase` (application) precisa salvar no banco (infrastructure).
A seta natural `application → infrastructure` é proibida. A solução é criar uma interface
dentro de `application` e fazer `infrastructure` apontar para ela:

```
UseCase → UserDataProvider (interface em application)
                ↑
    UserDataProviderImpl (infrastructure implementa)
```

`infrastructure` passa a depender de `application` — a seta foi invertida para dentro.

**O `UseCase` não precisa de interface** porque quem depende dele é o `Controller`
(camada mais externa). A seta `entrypoints → application` já aponta para dentro.

---

## Estrutura de pacotes

```
br.com.costa.miguel.keymaster
├── entrypoints/
│   └── rest/
│       ├── UserController.java
│       └── mapper/
│           └── UserDtoMapper.java        (MapStruct — abstract class)
├── application/
│   ├── usecase/
│   │   └── CreateUserUseCase.java
│   └── dataprovider/
│       └── UserDataProvider.java         (interface)
├── infrastructure/
│   ├── dataprovider/
│   │   └── UserDataProviderImpl.java     (implements UserDataProvider)
│   ├── mapper/
│   │   └── UserJpaMapper.java            (MapStruct — abstract class)
│   ├── repository/
│   │   ├── UserJpaRepository.java        (extends JpaRepository)
│   │   └── UserJdbcRepository.java       (queries complexas)
│   ├── entity/
│   │   ├── UserJpa.java                  (@Entity)
│   │   ├── AuditableEntity.java          (@MappedSuperclass)
│   │   └── constants/
│   │       └── ConstantsDB.java
│   ├── keycloak/
│   │   └── KeycloakClient.java
│   └── config/
│       ├── SecurityConfig.java
│       ├── KeycloakClientConfig.java
│       ├── KeycloakProperties.java
│       └── GlobalExceptionHandler.java
└── domain/
    ├── UserDomain.java
    ├── UserRequest.java
    ├── UserResponse.java
    └── UserFilter.java
```

---

## Camadas e responsabilidades

### entrypoints/

Ponto de entrada do sistema. Recebe dados externos e os converte para o formato interno
antes de chamar os use cases.

**Regras:**

- Contém apenas `@RestController`, nenhuma lógica de negócio.
- Recebe `Request` / `Filter`, devolve `Response`.
- Toda conversão passa pelo `DtoMapper` — o controller nunca converte manualmente.
- Não conhece `JpaEntity` nem `DataProviderImpl`.

---

### application/

Contém os **use cases** (regras de negócio) e as **interfaces dos data providers**.

**Use cases:**

- Anotados com `@Component`. O sufixo `UseCase` comunica a responsabilidade.
- Recebem e devolvem `Domain` DTOs.
- Dependem apenas da interface `DataProvider`, nunca da implementação concreta.
- Um use case = uma ação de negócio.
- Não têm interface — só `DataProvider` tem interface.

**Interfaces DataProvider:**

- Ficam em `application/dataprovider/`.
- Definem o contrato que a infraestrutura deve cumprir.
- Injetadas nos use cases via construtor.

---

### infrastructure/

Implementações concretas de tudo que acessa recursos externos.

**DataProviderImpl:**

- Implementa a interface de `application/dataprovider/`.
- Converte `Domain → JpaEntity` e `JpaEntity → Domain` via `JpaMapper`.
- Nunca expõe `JpaEntity` para fora da camada.

**Repositories:**

- `JpaRepository` — CRUD simples e queries por method name.
- `JdbcRepository` — queries com 2+ joins, paginação, filtros dinâmicos.

**JpaEntity:**

- Espelho exato do banco. Sem lógica de negócio. Nunca sai da camada `infrastructure`.
- Campos de auditoria em `AuditableEntity` (`@MappedSuperclass`).

---

### domain/

DTOs puros — apenas dados, sem comportamento, sem anotações de framework.

| Classe         | Uso                                                                     |
|----------------|-------------------------------------------------------------------------|
| `UserDomain`   | DTO de processo. Transitado entre controller, use case e data provider. |
| `UserRequest`  | Entrada HTTP. Pode ter Bean Validation (`@NotNull` etc.).               |
| `UserResponse` | Saída HTTP.                                                             |
| `UserFilter`   | Parâmetros de filtro para listagens.                                    |

**Regra de import:**

- `import` de tipos de `infrastructure` ou `entrypoints` no código Java é proibido.
- `@link` no Javadoc apontando para a `JpaEntity` é permitido e encorajado.

```java
/**
 * DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa}
 */
public class UserDomain { ...
}
```

---

## Regras de conversão — obrigatórias

**1. Controller nunca converte manualmente.**
Toda conversão passa pelo `DtoMapper` injetado via construtor.

```java
// ❌ proibido
return ResponseEntity.ok(UserResponse.builder()
        .

username(domain.getUsername()).

build());

// ✅ correto
        return ResponseEntity.

ok(userDtoMapper.toResponse(domain));
```

**2. DataProviderImpl nunca converte manualmente.**
Toda conversão `Domain ↔ JpaEntity` passa pelo `JpaMapper`.

**3. Cada conversão tem um mapper dedicado.**

| Conversão            | Método               | Mapper      | Localização                |
|----------------------|----------------------|-------------|----------------------------|
| `Request → Domain`   | `toDomain(request)`  | `DtoMapper` | `entrypoints/rest/mapper/` |
| `Domain → Response`  | `toResponse(domain)` | `DtoMapper` | `entrypoints/rest/mapper/` |
| `Domain → JpaEntity` | `toJpa(domain)`      | `JpaMapper` | `infrastructure/mapper/`   |
| `JpaEntity → Domain` | `toDomain(jpa)`      | `JpaMapper` | `infrastructure/mapper/`   |

---

## Mappers (MapStruct)

**Padrão obrigatório — sempre `abstract class`:**

### DtoMapper (entrypoints)

Métodos gerados conforme os endpoints que o controller expõe.
Não há métodos obrigatórios fixos — adicionar apenas os necessários:

```java

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserDtoMapper {

    // converte entrada HTTP → domínio interno
    public abstract UserDomain toDomain(UserRequest request);

    // converte domínio interno → saída HTTP
    public abstract UserResponse toResponse(UserDomain domain);
}
```

### JpaMapper (infrastructure)

```java

@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class UserJpaMapper {

    // converte domínio → entidade JPA para persistência
    public abstract UserJpa toJpa(UserDomain domain);

    // converte entidade JPA → domínio para uso nos use cases
    public abstract UserDomain toDomain(UserJpa jpa);

    // OPCIONAL — adicionar apenas quando o recurso tiver endpoint PATCH.
    // Atualiza apenas os campos não-nulos do domain na entidade existente.
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    public abstract UserJpa partialUpdate(UserDomain domain, @MappingTarget UserJpa jpa);
}
```

**Decisões de design:**

| Decisão                             | Motivo                                                   |
|-------------------------------------|----------------------------------------------------------|
| `abstract class`                    | Permite `@AfterMapping` e `@Autowired` quando necessário |
| `ReportingPolicy.WARN`              | Avisa no compilador sobre campos não mapeados            |
| `toJpa` / `toDomain` / `toResponse` | Nomes explícitos sobre o tipo de saída                   |
| `partialUpdate` opcional            | Só cria quando existir endpoint `PATCH` para o recurso   |

**Campos com nomes diferentes exigem `@Mapping` explícito:**

```java

@Mapping(source = "id.tenantId", target = "tenantId")
@Mapping(source = "tenant.name", target = "tenantName")
public abstract UserTenantDomain toDomain(UserTenantJpa jpa);
```

**Configuração do JPA Buddy:**
`Settings → JPA Buddy → Mapper → MapStruct` → Mapper type: `Abstract Class`

---

## Fluxo completo (exemplo: criar usuário)

```
HTTP POST /users  {body: UserRequest}
  │
  ▼
UserController
  │  userDtoMapper.toDomain(request)
  ▼
CreateUserUseCase.execute(UserDomain)
  │  userDataProvider.save(domain)
  ▼
UserDataProviderImpl
  │  userJpaMapper.toJpa(domain)
  │  userJpaRepository.save(jpa)
  │  keycloakClient.createUser(domain)
  │  userJpaMapper.toDomain(savedJpa)
  ▼
UseCase devolve UserDomain
  │  userDtoMapper.toResponse(domain)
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

## Testes — quando usar cada tipo

| Tipo                | Anotação                  | O que testa                  | Quando usar                           |
|---------------------|---------------------------|------------------------------|---------------------------------------|
| **Unitário**        | nenhuma (JUnit + Mockito) | Lógica isolada do use case   | Use cases com regras de negócio       |
| **@DataJpaTest**    | `@DataJpaTest`            | Repository + JpaEntity       | Queries JPA/JDBC, migrations          |
| **@WebMvcTest**     | `@WebMvcTest`             | Controller + HTTP + Security | Endpoints, status codes, serialização |
| **@SpringBootTest** | `@SpringBootTest`         | Fluxo completo               | Fluxos críticos, smoke tests          |

**Regras:**

- Use cases → unitário com Mockito, sem Spring.
- Controllers → `@WebMvcTest` + `@MockitoBean` nos use cases e mappers + `jwt()` mock.
- Data providers → `@DataJpaTest` com H2.
- End-to-end → `@SpringBootTest` com moderação.

**Imports obrigatórios no Spring Boot 4:**

```java
// pacote novo — não usar o import do Spring Boot 3

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

// @MockBean foi removido no Spring Boot 4
import org.springframework.test.context.bean.override.mockito.MockitoBean;
```

**Mock de JWT + MockitoBean:**

```java

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @MockitoBean  // use case
    private CreateUserUseCase createUserUseCase;

    @MockitoBean  // mapper injetado no controller — também precisa ser mockado
    private UserDtoMapper userDtoMapper;

    mockMvc.perform(

    post("/endpoint")
        .

    with(jwt().

    jwt(j ->j
            .subject("user-id")
            .

    claim("realm_access",Map.of("roles", List.of("admin"))))))
}
```

---

## Convenções de nomenclatura

| Componente                 | Sufixo             | Exemplo                |
|----------------------------|--------------------|------------------------|
| Controller                 | `Controller`       | `UserController`       |
| Use case                   | `UseCase`          | `CreateUserUseCase`    |
| DataProvider interface     | `DataProvider`     | `UserDataProvider`     |
| DataProvider implementação | `DataProviderImpl` | `UserDataProviderImpl` |
| Mapper entrypoint          | `DtoMapper`        | `UserDtoMapper`        |
| Mapper infra               | `JpaMapper`        | `UserJpaMapper`        |
| JPA Entity                 | `Jpa`              | `UserJpa`              |
| JPA Repository             | `JpaRepository`    | `UserJpaRepository`    |
| JDBC Repository            | `JdbcRepository`   | `UserJdbcRepository`   |
| Domain DTO                 | `Domain`           | `UserDomain`           |
| Request DTO                | `Request`          | `UserRequest`          |
| Response DTO               | `Response`         | `UserResponse`         |
| Filter DTO                 | `Filter`           | `UserFilter`           |

---

## Dependências principais (pom.xml)

| Dependência                                                 | Motivo                                     |
|-------------------------------------------------------------|--------------------------------------------|
| `spring-boot-starter-webmvc`                                | REST controllers                           |
| `spring-boot-starter-oauth2-resource-server`                | Validação de JWT recebido                  |
| `spring-boot-starter-security-oauth2-client`                | client_credentials para Keycloak Admin API |
| `spring-boot-starter-webflux`                               | WebClient para chamadas HTTP ao Keycloak   |
| `spring-boot-starter-data-jpa`                              | JPA + Hibernate                            |
| `spring-boot-starter-flyway` + `flyway-database-postgresql` | Migrations                                 |
| `postgresql`                                                | Driver PostgreSQL                          |
| `mapstruct` + `mapstruct-processor`                         | Geração de mappers em compile time         |
| `lombok`                                                    | Redução de boilerplate                     |
| `spring-boot-starter-test`                                  | JUnit + Mockito + MockMvc                  |
| `spring-security-test`                                      | `jwt()` mock para testes de controller     |
| `h2` (test)                                                 | Banco em memória para `@DataJpaTest`       |

---

*Última atualização: Sprint 1 — Spring Boot 4: @MockBean→@MockitoBean, WebMvcTest pacote novo*