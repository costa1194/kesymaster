# CLAUDE.md — Keymaster

> Instruções operacionais para IAs trabalhando neste projeto.
> **Padrões técnicos estão em `docs/ARCHITECTURE.md` — seção DECISÕES DE PADRÃO (DP).**
> Histórico de entregas em `docs/CHANGELOG.md`.

---

## 1. Contexto do projeto

O **Keymaster** é um intermediário entre os projetos do desenvolvedor e o Keycloak.
Gerencia autenticação, permissões, grupos de usuários, registro de clientes e controle
de tempo de uso multi-tenant.

**Stack:** Java 25 · Spring Boot 4 · PostgreSQL + Flyway · Keycloak 26 · MapStruct 1.6.3 · Lombok · Maven

**Perfis:** `local` (desenvolvimento), `test` (testes automatizados)

**IDE:** IntelliJ IDEA com JPA Buddy

---

## 2. Arquitetura — resumo operacional

Quatro camadas. Dependências só apontam para dentro:

```
entrypoints → application → domain
infrastructure → application → domain
```

`domain` e `application` nunca importam nada de `infrastructure` ou `entrypoints`.

**Fluxo obrigatório:**

```
Controller → DtoMapper → UseCase → DataProvider(interface) → DataProviderImpl → JpaMapper → Repository
```

**Pacotes:**

```
entrypoints/rest/             → Controllers + DtoMappers
application/usecase/          → Use cases (@Component)
application/dataprovider/     → Interfaces DataProvider
infrastructure/dataprovider/  → DataProviderImpl
infrastructure/mapper/        → JpaMappers
infrastructure/repository/    → JpaRepository / JdbcRepository
infrastructure/entity/        → JpaEntities + AuditableEntity + ConstantsDB
infrastructure/exception/     → NotFoundException, AlreadyExistsException, ErrorMessages
infrastructure/keycloak/      → KeycloakClient
infrastructure/config/        → SecurityConfig, GlobalExceptionHandler, etc.
domain/                       → DTOs puros (Domain, Request, Response, Filter)
```

---

## 3. Padrões obrigatórios

> Detalhes completos em `docs/ARCHITECTURE.md` — seção DECISÕES DE PADRÃO.

- **[DP-001]** Mappers: sempre `abstract class`, `toJpa`/`toDomain`/`toResponse`,
  campos sem correspondência ignorados com `@Mapping(target=, ignore=true)`
- **[DP-002]** Exceções: usar `NotFoundException` e `AlreadyExistsException` com mensagens de `ErrorMessages`
- **[DP-003]** Testes: unitário para use case, `@WebMvcTest` para controller, `@DataJpaTest` para repositório
- **[DP-004]** Controller nunca converte manualmente — sempre delegar ao `DtoMapper`
- **[DP-005]** Spring Boot 4: `@MockitoBean` (não `@MockBean`), pacotes novos de `@WebMvcTest` e `@DataJpaTest`
- **[DP-006]** Logging: `@Slf4j` em todo controller, `log.info` como primeira linha de cada endpoint no formato
  `"MÉTODO para {descrição} - atributo=valor"`

---

## 4. Debug — como investigar problemas

### Startup falha

1. `docker ps` — Postgres e Keycloak no ar?
2. `docker logs costa-keycloak | grep "Miguel-Costa"` — realm importado?
3. `application-local.properties` tem `KC_CLIENT_ID` e `KC_CLIENT_SECRET`?
4. Flyway com erro: verificar se schema `keymaster` existe no banco

### 401 em endpoint protegido

1. Header presente? `Authorization: Bearer <token>`
2. Token do realm correto? Verificar claim `iss` em jwt.io
3. `issuer-uri` no `application.properties` bate com o realm?
4. `GET /api/test/claims` — inspecionar claims do token

### 403 com token válido

1. `GET /api/test/roles` — ver roles que o Spring enxerga
2. Roles chegam como `ROLE_admin`? O converter deve prefixar com `ROLE_`
3. Verificar `SecurityConfig.keycloakJwtAuthenticationConverter()` — claim `realm_access.roles`

### Mapper não compila

1. `ReportingPolicy.WARN` — qual campo sem mapeamento? Adicionar `@Mapping(ignore=true)` ou mapear
2. Lombok antes do mapstruct-processor no `annotationProcessorPaths`?
3. Campo com nome diferente? `@Mapping(source=, target=)`
4. `mvn clean compile`

### JPA / Flyway com erro

1. `ddl-auto=none` — banco nunca criado pelo Hibernate, só pelo Flyway
2. Migration com erro: tabela `flyway_schema_history` no banco
3. Schema não existe: `init-databases.sql` criou o schema `keymaster`?

---

## 5. O que nunca fazer

> Erros já corrigidos — não repetir.

- `@MockBean` nos testes — removido no Spring Boot 4, usar `@MockitoBean` **(DP-005)**
- Import `o.s.b.test.autoconfigure.web.servlet.WebMvcTest` — pacote do SB3 **(DP-005)**
- Import `o.s.b.test.autoconfigure.orm.jpa.DataJpaTest` — pacote do SB3 **(DP-005)**
- Import `o.s.b.test.autoconfigure.orm.jpa.TestEntityManager` — pacote do SB3 **(DP-005)**
- Import `o.s.b.test.autoconfigure.jdbc.AutoConfigureTestDatabase` — pacote do SB3 **(DP-005)**
- Esquecer `@MockitoBean` no mapper do controller — é injetado, precisa ser mockado **(DP-003)**
- Builder manual no controller para montar Response **(DP-004)**
- `toEntity` no JpaMapper — método correto é `toJpa` **(DP-001)**
- Criar `UserNotFoundException`, `TenantNotFoundException` etc. — usar `NotFoundException` **(DP-002)**
- Campo sem `@Mapping(ignore=true)` quando não tem correspondência — gera warning **(DP-001)**
- `@Mapper` sem `componentModel = "spring"` — mapper não é injetável **(DP-001)**
- `Mappers.getMapper(INSTANCE)` — usar Spring DI **(DP-001)**
- `partialUpdate` em todo mapper — apenas quando existir endpoint PATCH **(DP-001)**
- Import de `infrastructure` dentro de `domain` — `@link` no Javadoc é permitido
- `GenerationType.AUTO` em `@Id` — usar `UUID`
- `UserTenantJpaId` sem campos `userId` e `tenantId`
- `command: start-dev` sem `--import-realm` no Docker
- Volume Keycloak em `/opt/keycloak/data/import/` — usar `/opt/keycloak/import/`
- `log.info` com concatenação de string — usar `{}` **(DP-006)**
- Logar token, senha ou secret em qualquer nível — dados sensíveis nunca vão para o log **(DP-006)**
- Endpoint sem `log.info` como primeira instrução **(DP-006)**
- Controller sem `@Slf4j` quando tiver endpoints **(DP-006)**
- `AuthorizationDeniedException` sem handler no `GlobalExceptionHandler` — no Spring Boot 4 essa exceção não é capturada
  pelo filtro de segurança e vira 500; adicionar handler explícito retornando 403 **(DP-005)**
- `JwtGrantedAuthoritiesConverter.setAuthoritiesClaimName("realm_access.roles")` — o ponto na string **não navega** no
  JSON aninhado no Spring Security 6.x+; usar lambda que acessa `jwt.getClaimAsMap("realm_access")` manualmente **(
  DP-005)**
- `getReferenceById` em `DataProviderImpl` quando o mapper acessa campos do objeto relacionado — retorna proxy lazy que
  explode com `LazyInitializationException` fora da sessão; usar `findById` ou `JOIN FETCH` na query do repositório
- `findByIdUserIdAndIdTenantId` e `findAllByIdUserId` sem `JOIN FETCH ut.tenant` — o mapper acessa `tenant.name`, que é
  lazy por padrão; a query precisa de `@Query("SELECT ut FROM UserTenantJpa ut JOIN FETCH ut.tenant WHERE ...")`

---

## 6. Como registrar um padrão novo

Quando uma decisão de padrão for tomada na sessão:

1. Adicionar entrada `[DP-NNN]` na seção **DECISÕES DE PADRÃO** do `docs/ARCHITECTURE.md`
2. Adicionar o ID na lista da seção 3 deste arquivo com uma linha de resumo
3. Se for um erro recorrente, adicionar na seção 5 com referência ao DP
4. Atualizar `docs/CHANGELOG.md` ao fechar a sprint

---

## 7. Fluxo de trabalho nas sessões

1. Desenvolvedor envia o zip do projeto atualizado
2. IA lê todos os arquivos antes de qualquer ação
3. IA reporta estado: correto, ajustes necessários, violações de DP
4. **IA apresenta plano de execução detalhado (arquivos, mudanças, ordem) e aguarda confirmação antes de qualquer
   modificação**
5. Trabalho em arquivos individuais ou zip — nunca só no chat
6. Padrões novos → `docs/ARCHITECTURE.md` (DP) + seção 3 deste arquivo
7. Ao fechar sprint → atualizar `docs/CHANGELOG.md`

---

*Última atualização: Transversal — pacotes @DataJpaTest do Spring Boot 4 documentados na seção 5*