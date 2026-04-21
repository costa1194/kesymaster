# CLAUDE.md — Keymaster

> Instruções para IAs trabalhando neste projeto.
> Para padrões técnicos detalhados, consultar `docs/ARCHITECTURE.md`.
> Para histórico de entregas, consultar `docs/CHANGELOG.md`.

---

## 1. Contexto do projeto

O **Keymaster** é um intermediário entre os projetos do desenvolvedor e o Keycloak.
Gerencia autenticação, permissões, grupos de usuários, registro de clientes e controle
de tempo de uso. Outros sistemas validam login e permissões chamando o Keymaster.

**Stack:**

- Java 25 + Spring Boot 4
- PostgreSQL (schema `keymaster`) + Flyway
- Keycloak 26 (realm `Miguel-Costa`)
- MapStruct 1.6.3 + Lombok
- Maven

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

**Fluxo obrigatório de uma requisição:**

```
Controller → DtoMapper → UseCase → DataProvider(interface) → DataProviderImpl → JpaMapper → Repository
```

**Pacotes:**

```
entrypoints/rest/            → Controllers + DtoMappers
application/usecase/         → Use cases (@Component)
application/dataprovider/    → Interfaces DataProvider
infrastructure/dataprovider/  → DataProviderImpl
infrastructure/mapper/        → JpaMappers
infrastructure/repository/    → JpaRepository / JdbcRepository
infrastructure/entity/        → JpaEntities + AuditableEntity
infrastructure/keycloak/      → KeycloakClient
infrastructure/config/        → SecurityConfig, GlobalExceptionHandler, etc.
domain/                       → DTOs puros (Domain, Request, Response, Filter)
```

---

## 3. Padrões obrigatórios

### Mappers — regras gerais

- **Sempre `abstract class`**, nunca `interface`
- Anotação obrigatória em todos os mappers:
  ```java
  @Mapper(
      unmappedTargetPolicy = ReportingPolicy.WARN,
      componentModel = MappingConstants.ComponentModel.SPRING
  )
  ```

### DtoMapper (entrypoints/rest/mapper/)

Gerar apenas os métodos que o controller do recurso realmente usa:

```java
public abstract class UserDtoMapper {

    // Request → Domain: usado em POST e PUT
    public abstract UserDomain toDomain(UserRequest request);

    // Domain → Response: usado em todos os endpoints que retornam dados
    public abstract UserResponse toResponse(UserDomain domain);
}
```

Não gerar `toJpa`, `toEntity` ou qualquer método que acesse infraestrutura.

### JpaMapper (infrastructure/mapper/)

```java
public abstract class UserJpaMapper {

    // Domain → JpaEntity: usado no DataProviderImpl para persistência
    public abstract UserJpa toJpa(UserDomain domain);

    // JpaEntity → Domain: usado no DataProviderImpl após leitura do banco
    public abstract UserDomain toDomain(UserJpa jpa);

    // OPCIONAL — gerar apenas quando existir endpoint PATCH para o recurso
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    public abstract UserJpa partialUpdate(UserDomain domain, @MappingTarget UserJpa jpa);
}
```

### Controllers

- Nunca converter manualmente com builder, setters ou construtores
- Toda conversão passa pelo `DtoMapper` injetado via construtor
- Nunca acessar `JpaEntity` ou `Repository` diretamente

```java
// ❌ proibido
return ResponseEntity.ok(UserResponse.builder().

username(domain.getUsername()).

build());

// ✅ correto
        return ResponseEntity.

ok(userDtoMapper.toResponse(domain));
```

### Domain

- Sem anotações de framework
- `import` de `infrastructure` ou `entrypoints` no código é proibido
- `@link` no Javadoc para a `JpaEntity` é permitido:
  ```java
  /** DTO for {@link br.com.costa.miguel.keymaster.infrastructure.entity.UserJpa} */
  ```

### Use cases

- Sempre `@Component`, nunca `@Service`
- Nunca criar interface para use case
- Recebem e devolvem apenas `Domain` DTOs
- Injeção sempre via construtor (`@RequiredArgsConstructor`)

### JpaEntity

- `GenerationType.UUID` em todos os `@Id`
- Sempre estender `AuditableEntity`
- Nomes de tabela e schema sempre via constantes de `ConstantsDB`
- Nunca sai da camada `infrastructure`

### Nomenclatura

| Componente             | Sufixo             | Exemplo                |
|------------------------|--------------------|------------------------|
| Controller             | `Controller`       | `UserController`       |
| Use case               | `UseCase`          | `CreateUserUseCase`    |
| DataProvider interface | `DataProvider`     | `UserDataProvider`     |
| DataProvider impl      | `DataProviderImpl` | `UserDataProviderImpl` |
| Mapper entrypoint      | `DtoMapper`        | `UserDtoMapper`        |
| Mapper infra           | `JpaMapper`        | `UserJpaMapper`        |
| JPA Entity             | `Jpa`              | `UserJpa`              |
| JPA Repository         | `JpaRepository`    | `UserJpaRepository`    |
| JDBC Repository        | `JdbcRepository`   | `UserJdbcRepository`   |
| Domain DTO             | `Domain`           | `UserDomain`           |
| Request DTO            | `Request`          | `UserRequest`          |
| Response DTO           | `Response`         | `UserResponse`         |
| Filter DTO             | `Filter`           | `UserFilter`           |

---

## 4. Padrões de teste

### Qual tipo usar em cada situação

| O que testar                             | Tipo        | Anotação                       |
|------------------------------------------|-------------|--------------------------------|
| Lógica do use case                       | Unitário    | nenhuma — JUnit + Mockito puro |
| Endpoint HTTP, status code, serialização | Controller  | `@WebMvcTest`                  |
| Query JPA/JDBC, migration                | Repositório | `@DataJpaTest`                 |
| Fluxo crítico ponta a ponta              | Integração  | `@SpringBootTest`              |

### Unitário (use cases)

- Sem contexto Spring — apenas `@ExtendWith(MockitoExtension.class)`
- Mockar dependências com `@Mock`, injetar com `@InjectMocks`
- Testar: caminho feliz, casos de borda, exceções esperadas
- Nunca mockar a classe sendo testada

```java

@ExtendWith(MockitoExtension.class)
class CreateUserUseCaseTest {

    @Mock
    private UserDataProvider userDataProvider;

    @InjectMocks
    private CreateUserUseCase createUserUseCase;
}
```

### Controller (`@WebMvcTest`)

- Sempre importar `SecurityConfig`: `@Import(SecurityConfig.class)`
- Sempre autenticar com `jwt()` mock — nunca depender do Keycloak no ar
- Testar: 200/201 caminho feliz, 401 sem token, 403 sem role, 400 dados inválidos

**Imports obrigatórios no Spring Boot 4 — pacotes mudaram:**

```java
// @WebMvcTest — pacote novo no Spring Boot 4

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

// @MockBean foi REMOVIDO no Spring Boot 4 — usar @MockitoBean
import org.springframework.test.context.bean.override.mockito.MockitoBean;
```

```java

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean  // Spring Boot 4 — NÃO usar @MockBean (foi removido)
    private CreateUserUseCase createUserUseCase;

    @MockitoBean  // mappers injetados no controller também precisam ser mockados
    private UserDtoMapper userDtoMapper;

    @Test
    void deveCriarUsuario() throws Exception {
        mockMvc.perform(post("/users")
                        .with(jwt().jwt(j -> j
                                .subject("user-id")
                                .claim("realm_access", Map.of("roles", List.of("admin")))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""{"username": "joao", "email": "joao@teste.com"}"""))
                .andExpect(status().isCreated());
    }
}
```

### Repositório (`@DataJpaTest`)

- Usar H2 em memória — não precisa do PostgreSQL no ar
- Flyway roda automaticamente — as migrations são testadas junto
- Testar: save, find, queries customizadas, constraints de unicidade

```java

@DataJpaTest
class UserJpaRepositoryTest {

    @Autowired
    private UserJpaRepository repository;
}
```

### Integração (`@SpringBootTest`)

- Usar com moderação — são lentos
- Reservar para fluxos críticos que envolvem múltiplas camadas reais
- Exige infraestrutura no ar (Postgres + Keycloak) ou Testcontainers

### Nomenclatura de testes

- Método: `deve[Resultado]Quando[Condição]`
- Sempre usar `@DisplayName` com descrição em português
- Estrutura AAA: Arrange → Act → Assert, separados por linha em branco

```java

@Test
@DisplayName("execute — deve lançar exceção quando usuário já existe")
void deveLancarExcecaoQuandoUsuarioJaExiste() {
    // Arrange
    when(userDataProvider.findByEmail("joao@teste.com"))
            .thenReturn(Optional.of(new UserDomain()));

    // Act & Assert
    assertThatThrownBy(() -> createUserUseCase.execute(domain))
            .isInstanceOf(UserAlreadyExistsException.class);
}
```

---

## 5. Debug — como investigar problemas

### Startup falha

1. Verificar se Postgres e Keycloak estão no ar: `docker ps`
2. Verificar se o realm foi importado: `docker logs costa-keycloak | grep "Miguel-Costa"`
3. Verificar variáveis: `application-local.properties` tem `KC_CLIENT_ID` e `KC_CLIENT_SECRET`?
4. Flyway com erro: verificar se schema `keymaster` existe no banco

### 401 em endpoint protegido

1. O token está sendo enviado? Header: `Authorization: Bearer <token>`
2. O token é do realm correto? Verificar claim `iss` em jwt.io
3. O `issuer-uri` no `application.properties` bate com o realm do token?
4. Usar `GET /api/test/claims` para inspecionar os claims do token recebido

### 403 com token válido

1. Usar `GET /api/test/roles` para ver as roles que o Spring está enxergando
2. As roles chegam como `ROLE_admin`? O converter deve prefixar com `ROLE_`
3. Verificar `SecurityConfig.keycloakJwtAuthenticationConverter()` — claim deve ser `realm_access.roles`
4. O usuário tem a role no Keycloak? Verificar no console: `http://localhost:58080`

### Mapper não compila

1. `ReportingPolicy.WARN` — verificar warnings no build: qual campo não está mapeado?
2. Lombok antes do mapstruct-processor no `annotationProcessorPaths`?
3. Campo com nome diferente? Adicionar `@Mapping(source=, target=)`
4. Limpar e recompilar: `mvn clean compile`

### JPA / Flyway com erro

1. `ddl-auto=none` — banco nunca criado pelo Hibernate, só pelo Flyway
2. Migration com erro: verificar tabela `flyway_schema_history` no banco
3. Coluna não encontrada: a migration rodou? Arquivo está em `db/migration/`?
4. Schema não existe: `init-databases.sql` criou o schema `keymaster`?

---

## 6. O que nunca fazer

Estes erros já aconteceram e foram corrigidos. Não repetir:

- `main` sem `public` no `KeymasterApplication` — Spring Boot não sobe
- `@Mapper` sem `componentModel = "spring"` — mapper não é injetável
- `GenerationType.AUTO` em `@Id` — usar sempre `UUID`
- `UserTenantJpaId` sem campos `userId` e `tenantId` — JPA não consegue montar a PK
- `@MapsId` sem referenciar o campo correto do `@EmbeddedId`
- Builder manual no controller para montar Response — sempre usar DtoMapper
- Import de `infrastructure` dentro de `domain` — `@link` no Javadoc é permitido, import no código não
- `Mappers.getMapper(INSTANCE)` no mapper — usar Spring DI com `componentModel = "spring"`
- `toEntity` no JpaMapper — o método correto é `toJpa`
- `command: start-dev` sem `--import-realm` no Docker — realm não é importado
- Volume do Keycloak em `/opt/keycloak/data/import/` — usar `/opt/keycloak/import/`
- `mapstruct-processor` ausente no `annotationProcessorPaths` — mappers não são gerados
- `partialUpdate` gerado por padrão em todos os mappers — criar apenas quando existir endpoint `PATCH`
- `@MockBean` nos testes — foi **removido** no Spring Boot 4, usar `@MockitoBean`
- `import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` — pacote do Spring Boot 3, não existe no 4
- `import org.springframework.boot.test.mock.mockito.MockBean` — pacote removido no Spring Boot 4
- Esquecer de mockar o `DtoMapper` no `@WebMvcTest` — o mapper é injetado no controller e precisa de `@MockitoBean`

---

## 7. Fluxo de trabalho nas sessões

1. Desenvolvedor envia o zip do projeto atualizado
2. IA lê todos os arquivos antes de qualquer ação
3. IA reporta o estado atual: o que está correto, o que precisa ajustar
4. Trabalho é feito em arquivos individuais ou zip — nunca só no chat
5. Ao final de cada sprint, atualizar `docs/CHANGELOG.md`
6. Dúvidas conceituais são respondidas antes de gerar código
7. Padrões novos decididos na sessão são registrados no `ARCHITECTURE.md` e neste arquivo

---

*Última atualização: Sprint 1 — Spring Boot 4: @MockBean→@MockitoBean, WebMvcTest pacote novo*