# ARCHITECTURE.md — Padrão Miguel Costa

> Documento de referência para desenvolvedores e IAs. Define a estrutura, nomenclatura e
> responsabilidades de cada camada do projeto Keymaster.

---

## Visão geral

O Keymaster segue uma adaptação pessoal da **Clean Architecture**, organizada em quatro camadas
com dependências sempre apontando para dentro (domain ← infrastructure ← application ← entrypoints).

```
br.com.costa.miguel.keymaster
├── entrypoints/          ← HTTP, eventos, schedulers (o mundo de fora entra aqui)
│   └── rest/
│       ├── UserController.java
│       └── mapper/
│           └── UserDtoMapper.java        (MapStruct)
├── application/          ← Use cases e portas de saída (interfaces)
│   ├── usecase/
│   │   └── CreateUserUseCase.java
│   └── dataprovider/
│       └── UserDataProvider.java         (interface)
├── infrastructure/       ← Implementações concretas (banco, Keycloak, etc.)
│   ├── dataprovider/
│   │   ├── UserDataProviderImpl.java     (implements UserDataProvider)
│   │   └── mapper/
│   │       └── UserJpaMapper.java        (MapStruct)
│   ├── repository/
│   │   ├── UserJpaRepository.java        (extends JpaRepository)
│   │   └── UserJdbcRepository.java       (queries complexas)
│   ├── entity/
│   │   └── UserJpaEntity.java            (@Entity)
│   │── keycloak/
│   │   └── KeycloakClient.java
│   │
│   └── config/
└── domain/               ← DTOs de processo e regras puras (sem @Component)
    ├── UserDomain.java
    ├── UserRequest.java
    ├── UserResponse.java
    └── UserFilter.java
```

---

## Camadas e responsabilidades

### entrypoints/

Ponto de entrada do sistema. Recebe dados externos (HTTP, eventos, etc.) e os converte para o
formato interno de trabalho antes de chamar os use cases.

**Regras:**
- Contém apenas `@RestController`, nenhuma lógica de negócio.
- Recebe `Request` / `Filter`, devolve `Response`.
- Converte `Request → Domain` e `Domain → Response` usando o `DtoMapper` (MapStruct).
- Não conhece `JpaEntity` nem `DataProviderImpl`.

**Exemplo de responsabilidade:**
```
POST /users
  → recebe UserRequest
  → converte para UserDomain via UserDtoMapper
  → chama CreateUserUseCase.execute(UserDomain)
  → converte resultado para UserResponse
  → retorna 201
```

---

### application/

Contém os **use cases** (regras de negócio) e as **interfaces dos data providers** (portas de saída).

**Use cases:**
- São classes simples, sem anotações de framework (não são `@Service`, não são `@Component` por convenção de nomenclatura — usar `@Component` ou `@Service` é aceitável tecnicamente, mas o nome `UseCase` já comunica a responsabilidade).
- Recebem e devolvem `Domain` DTOs.
- Dependem apenas da interface `DataProvider`, nunca da implementação concreta.
- Um use case = uma ação de negócio (ex.: `CreateUserUseCase`, `DeactivateUserUseCase`).

**Interfaces DataProvider:**
- Ficam em `application/dataprovider/`.
- Definem o contrato que a infraestrutura deve cumprir.
- São injetadas nos use cases via construtor.

---

### infrastructure/

Implementações concretas de tudo que acessa recursos externos.

**DataProviderImpl:**
- Implementa a interface definida em `application/dataprovider/`.
- Converte `Domain → JpaEntity` e `JpaEntity → Domain` usando o `JpaMapper` (MapStruct).
- Chama os repositórios necessários.
- Nunca expõe `JpaEntity` para fora da camada.

**Repositories:**
- `JpaRepository` — CRUD padrão e queries simples via method name.
- `JdbcRepository` — queries complexas com joins, paginação, filtros dinâmicos. Mais leve e
  mais legível do que JPQL/Criteria quando a query é complexa.

> **Regra de escolha do repositório:** se a query precisar de 2+ joins, paginação com filtros
> dinâmicos ou projeções parciais, use `JdbcRepository`. Para CRUD simples, use `JpaRepository`.

**JpaEntity:**
- Contém apenas `@Entity`, mapeamentos JPA, e campos espelhando exatamente o banco.
- Sem lógica de negócio.
- Nunca sai da camada `infrastructure`.

---

### domain/

DTOs puros — apenas dados, sem comportamento e sem anotações de framework.

| Classe | Uso |
|---|---|
| `UserDomain` | DTO de processo. Transitado entre controller, use case e data provider. |
| `UserRequest` | Dados recebidos do cliente HTTP. Pode ter `@NotNull` / Bean Validation. |
| `UserResponse` | Dados devolvidos ao cliente HTTP. |
| `UserFilter` | Parâmetros de filtro para listagens paginadas. |

---

## Mappers (MapStruct)

Dois tipos de mapper no projeto:

| Mapper | Localização | Conversão |
|---|---|---|
| `DtoMapper` | `entrypoints/rest/mapper/` | `Request ↔ Domain`, `Domain → Response` |
| `JpaMapper` | `infrastructure/dataprovider/mapper/` | `Domain ↔ JpaEntity` |

**Convenção:**
- São `interface` com `@Mapper(componentModel = "spring")`.
- Campos com nomes iguais são mapeados automaticamente.
- Campos diferentes precisam de `@Mapping(source = "...", target = "...")`.
- Nunca colocar lógica de negócio dentro do mapper — apenas mapeamento de campos.

---

## Fluxo completo (exemplo: criar usuário)

```
HTTP POST /users  {body: UserRequest}
  │
  ▼
UserController
  │  converte Request → Domain via UserDtoMapper
  ▼
CreateUserUseCase.execute(UserDomain)
  │  chama interface UserDataProvider
  ▼
UserDataProviderImpl
  │  converte Domain → UserJpaEntity via UserJpaMapper
  │  persiste via UserJpaRepository
  │  cria usuário no Keycloak via KeycloakClient
  │  converte resultado → Domain
  ▼
UseCase devolve UserDomain ao Controller
  │  converte Domain → Response via UserDtoMapper
  ▼
HTTP 201  {body: UserResponse}
```

---

## Infraestrutura de dados

- **Banco:** PostgreSQL, schema `keymaster`
- **Migrations:** Flyway, arquivos em `resources/db/migration/`, nomenclatura `V{NNN}__descricao.sql`
- **JPA:** Hibernate com `ddl-auto=none` (banco gerenciado somente pelo Flyway)
- **Schema Keycloak:** banco separado (`keycloak`), gerenciado pelo próprio Keycloak

---

## Testes — quando usar cada tipo

| Tipo | Anotação Spring Boot | O que testa | Quando usar |
|---|---|---|---|
| **Unit** | nenhuma (JUnit puro) | Lógica isolada do use case | Use cases com regras de negócio |
| **@DataJpaTest** | `@DataJpaTest` | Repository + JpaEntity contra banco real (H2 ou PG via Testcontainers) | Queries JPA/JDBC, migrations |
| **@WebMvcTest** | `@WebMvcTest` | Controller + mapeamento HTTP + validação | Endpoints, status codes, serialização |
| **@SpringBootTest** | `@SpringBootTest` | Fluxo completo end-to-end | Fluxos críticos, smoke tests |

> **Regra prática:** use cases têm testes unitários. Controllers têm `@WebMvcTest` com
> `@MockBean` nos use cases. Data providers têm `@DataJpaTest`. Fluxos ponta a ponta
> usam `@SpringBootTest` com moderação (são lentos).

---

## Convenções de nomenclatura

| Componente | Sufixo | Exemplo |
|---|---|---|
| Controller | `Controller` | `UserController` |
| Use case | `UseCase` | `CreateUserUseCase` |
| DataProvider interface | `DataProvider` | `UserDataProvider` |
| DataProvider implementação | `DataProviderImpl` | `UserDataProviderImpl` |
| Mapper entrypoint | `DtoMapper` | `UserDtoMapper` |
| Mapper infra | `JpaMapper` | `UserJpaMapper` |
| JPA Entity | `JpaEntity` | `UserJpaEntity` |
| JPA Repository | `JpaRepository` | `UserJpaRepository` |
| JDBC Repository | `JdbcRepository` | `UserJdbcRepository` |
| Domain DTO | `Domain` | `UserDomain` |
| Request DTO | `Request` | `UserRequest` |
| Response DTO | `Response` | `UserResponse` |
| Filter DTO | `Filter` | `UserFilter` |

---

## Dependências do pom.xml (resumo)

| Dependência | Motivo |
|---|---|
| `spring-boot-starter-webmvc` | REST controllers |
| `spring-boot-starter-data-jpa` | JPA + Hibernate |
| `spring-boot-starter-security-oauth2-client` | Integração Keycloak (JWT resource server) |
| `spring-boot-starter-flyway` + `flyway-database-postgresql` | Migrations |
| `postgresql` | Driver PostgreSQL |
| `lombok` | Redução de boilerplate (getters, builders) |
| `h2` (test) | Banco em memória para testes unitários rápidos |
| MapStruct | **A adicionar:** `mapstruct` + `mapstruct-processor` |

---

*Última atualização: Sprint 0 — Fundação da Arquitetura*
