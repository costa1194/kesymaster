<!-- generated-by: gsd-doc-writer -->
# Guia de Desenvolvimento — Keymaster

> Este guia cobre a estrutura do projeto, padrões obrigatórios e o passo a passo para adicionar novos recursos.
> Para decisões de padrão detalhadas, consulte `docs/ARCHITECTURE.md`.

---

## Visão geral da arquitetura

O Keymaster segue uma adaptação da **Clean Architecture** organizada em quatro camadas. A regra fundamental é que as dependências só apontam para dentro: camadas externas conhecem as internas, nunca o contrário.

```
entrypoints → application → domain
infrastructure → application → domain
```

`domain` e `application` nunca importam nada de `infrastructure` ou `entrypoints`.

| Camada           | Responsabilidade                                                          |
|------------------|---------------------------------------------------------------------------|
| `domain`         | DTOs puros — nunca muda por causa de tecnologia                           |
| `application`    | Regras de negócio — use cases e interfaces DataProvider                   |
| `infrastructure` | Detalhes técnicos — JPA, Flyway, Keycloak, configurações                  |
| `entrypoints`    | Exposição HTTP — Controllers e DtoMappers                                 |

Para o diagrama de camadas completo e a justificativa de cada decisão, consulte `docs/ARCHITECTURE.md`.

---

## Fluxo de dados

Todo request HTTP percorre o seguinte caminho obrigatório:

```
HTTP Request
    │
    ▼
Controller                  ← recebe Request/Filter, devolve Response
    │  dtoMapper.toDomain(request)
    ▼
UseCase.execute(domain)     ← regra de negócio, lança NotFoundException / AlreadyExistsException
    │  dataProvider.save(domain)   (interface em application/)
    ▼
DataProviderImpl            ← implementação em infrastructure/
    │  jpaMapper.toJpa(domain)
    │  repository.save(jpa)
    │  jpaMapper.toDomain(savedJpa)
    ▼
UseCase devolve Domain
    │  dtoMapper.toResponse(domain)
    ▼
HTTP Response
```

Exemplo real do `UserController`:

```java
@PostMapping
public ResponseEntity<UserResponse> create(@RequestBody @Valid UserRequest request) {
    log.info("POST para criar usuário - username={}, email={}", request.username(), request.email());
    return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(userDtoMapper.toResponse(
                    createUserUseCase.execute(
                            userDtoMapper.toDomain(request))));
}
```

---

## Como adicionar um novo recurso

Siga **exatamente esta ordem**. Cada camada depende apenas das camadas mais internas já existentes.

### 1. Domain DTOs

Crie os DTOs em `domain/`. Nomenclatura e tipo de classe são obrigatórios:

**Request** — sempre `record` (imutável, validação Bean Validation):

```java
// domain/ProdutoRequest.java
public record ProdutoRequest(

        @NotBlank(message = "nome é obrigatório")
        String nome,

        @NotNull(message = "preco é obrigatório")
        BigDecimal preco

) {}
```

**Response** — sempre `record`:

```java
// domain/ProdutoResponse.java
public record ProdutoResponse(
        UUID id,
        String nome,
        BigDecimal preco,
        Boolean active
) {}
```

**Domain** — sempre `class` com `@Data @Builder @AllArgsConstructor @NoArgsConstructor` (Lombok):

```java
// domain/ProdutoDomain.java
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProdutoDomain {
    private UUID id;
    private String nome;
    private BigDecimal preco;
    private Boolean active;
}
```

### 2. Interface DataProvider

Crie a interface em `application/dataprovider/`. O use case depende dessa interface, não da implementação:

```java
// application/dataprovider/ProdutoDataProvider.java
public interface ProdutoDataProvider {

    ProdutoDomain save(ProdutoDomain domain);

    Optional<ProdutoDomain> findById(UUID id);
}
```

### 3. Use Case

Crie o use case em `application/usecase/`. Anote com `@Component`, nunca `@Service`. Use `@RequiredArgsConstructor` para injeção via construtor:

```java
// application/usecase/CreateProdutoUseCase.java
@Component
@RequiredArgsConstructor
public class CreateProdutoUseCase {

    private final ProdutoDataProvider produtoDataProvider;

    public ProdutoDomain execute(ProdutoDomain domain) {
        produtoDataProvider.findByNome(domain.getNome())
                .ifPresent(_ -> {
                    throw new AlreadyExistsException(ErrorMessages.PRODUTO_ALREADY_EXISTS, domain.getNome());
                });
        return produtoDataProvider.save(domain);
    }
}
```

### 4. Infrastructure: JpaEntity, JpaMapper, Repository, DataProviderImpl

Crie os quatro arquivos em `infrastructure/`. A ordem dentro da camada é: entidade → mapper → repositório → impl.

**JpaEntity** — herda de `AuditableEntity` (possui `active`, `createdAt`, `updatedAt`). Use `UUID` com `DEFAULT gen_random_uuid()` — nunca `GenerationType.AUTO`:

```java
// infrastructure/entity/ProdutoJpa.java
@Entity
@Table(name = "produtos")
@Getter
@Setter
public class ProdutoJpa extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String nome;

    @Column(nullable = false)
    private BigDecimal preco;
}
```

**JpaMapper** — sempre `abstract class` com `@Mapper(unmappedTargetPolicy = ReportingPolicy.WARN, componentModel = MappingConstants.ComponentModel.SPRING)`. Métodos: `toJpa` e `toDomain`. Campos sem correspondência recebem `@Mapping(target = "...", ignore = true)`:

```java
// infrastructure/mapper/ProdutoJpaMapper.java
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class ProdutoJpaMapper {

    public abstract ProdutoJpa toJpa(ProdutoDomain domain);

    public abstract ProdutoDomain toDomain(ProdutoJpa jpa);
}
```

**Repository** — `JpaRepository` para CRUD simples; `JdbcRepository` para 2+ joins ou paginação dinâmica:

```java
// infrastructure/repository/ProdutoJpaRepository.java
public interface ProdutoJpaRepository extends JpaRepository<ProdutoJpa, UUID> {

    Optional<ProdutoJpa> findByNome(String nome);
}
```

**DataProviderImpl** — implementa a interface de `application/dataprovider/`. Use `findById` (nunca `getReferenceById`) quando o mapper acessar campos do objeto:

```java
// infrastructure/dataprovider/ProdutoDataProviderImpl.java
@Component
@RequiredArgsConstructor
public class ProdutoDataProviderImpl implements ProdutoDataProvider {

    private final ProdutoJpaRepository produtoJpaRepository;
    private final ProdutoJpaMapper produtoJpaMapper;

    @Override
    public ProdutoDomain save(ProdutoDomain domain) {
        ProdutoJpa jpa = produtoJpaMapper.toJpa(domain);
        jpa.setActive(true);
        jpa.setCreatedAt(LocalDateTime.now());
        return produtoJpaMapper.toDomain(produtoJpaRepository.save(jpa));
    }

    @Override
    public Optional<ProdutoDomain> findById(UUID id) {
        return produtoJpaRepository.findById(id)
                .map(produtoJpaMapper::toDomain);
    }
}
```

### 5. DtoMapper e Controller

Crie em `entrypoints/rest/mapper/` e `entrypoints/rest/`.

**DtoMapper** — mesmo padrão `abstract class`. Métodos: `toDomain(request)` e `toResponse(domain)`:

```java
// entrypoints/rest/mapper/ProdutoDtoMapper.java
@Mapper(
        unmappedTargetPolicy = ReportingPolicy.WARN,
        componentModel = MappingConstants.ComponentModel.SPRING
)
public abstract class ProdutoDtoMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    public abstract ProdutoDomain toDomain(ProdutoRequest request);

    public abstract ProdutoResponse toResponse(ProdutoDomain domain);
}
```

**Controller** — `@Slf4j` obrigatório. Primeira instrução de cada endpoint: `log.info`. Toda conversão via `DtoMapper`, nunca manual:

```java
// entrypoints/rest/ProdutoController.java
@Slf4j
@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProdutoController {

    private final CreateProdutoUseCase createProdutoUseCase;
    private final ProdutoDtoMapper produtoDtoMapper;

    @PostMapping
    public ResponseEntity<ProdutoResponse> create(@RequestBody @Valid ProdutoRequest request) {
        log.info("POST para criar produto - nome={}", request.nome());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(produtoDtoMapper.toResponse(
                        createProdutoUseCase.execute(
                                produtoDtoMapper.toDomain(request))));
    }
}
```

### 6. Migration Flyway (se nova tabela)

Crie o arquivo em `src/main/resources/db/migration/` com a nomenclatura `V{NNN}__descricao.sql`. O número é sequencial em relação ao último arquivo existente:

```
src/main/resources/db/migration/
├── V001__create_scheme.sql
├── V002__create_tb_user_and_tenant.sql
├── V003__add_indexes.sql
└── V004__create_tb_produtos.sql      ← próxima migration
```

Exemplo de migration:

```sql
-- V004__create_tb_produtos.sql
CREATE TABLE keymaster.produtos (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome       VARCHAR(255) NOT NULL UNIQUE,
    preco      NUMERIC(10, 2) NOT NULL,
    active     BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP
);
```

Regras Flyway:
- O banco é gerenciado **exclusivamente** pelo Flyway — `ddl-auto=none`, nunca alterar o DDL pelo Hibernate
- Migrations já aplicadas **nunca** são modificadas — crie uma nova migration para correções
- O schema `keymaster` deve existir antes da primeira migration (criado pela `V001`)

---

## Padrões obrigatórios

Os detalhes completos estão em `docs/ARCHITECTURE.md` (seção DECISÕES DE PADRÃO). Resumo dos pontos críticos:

### DTOs de domínio

| Tipo     | Classe Java | Anotações Lombok                                      |
|----------|-------------|-------------------------------------------------------|
| Request  | `record`    | nenhuma — record é imutável por definição             |
| Response | `record`    | nenhuma                                               |
| Domain   | `class`     | `@Data @Builder @AllArgsConstructor @NoArgsConstructor` |

### Mappers (DP-001)

- Sempre `abstract class`, nunca `interface`
- `componentModel = MappingConstants.ComponentModel.SPRING` — obrigatório para injeção Spring
- `unmappedTargetPolicy = ReportingPolicy.WARN` — obrigatório para rastrear campos ignorados
- Campos sem correspondência: sempre `@Mapping(target = "campo", ignore = true)` — nunca deixar implicito
- Nunca usar `Mappers.getMapper(INSTANCE)` — usar injeção de dependência
- `partialUpdate` apenas quando existir endpoint PATCH

### Exceções (DP-002)

Nunca criar exceções por entidade (`UserNotFoundException`, `TenantNotFoundException`, etc.). Usar as classes genéricas:

```java
// Recurso não encontrado → HTTP 404
throw new NotFoundException(ErrorMessages.TENANT_NOT_FOUND_BY_ID, id);

// Duplicata → HTTP 409
throw new AlreadyExistsException(ErrorMessages.USER_ALREADY_EXISTS, keycloakId);
```

Novas mensagens de erro: adicionar apenas em `ErrorMessages.java`.

### Logging em controllers (DP-006)

- Anotar a classe com `@Slf4j` (Lombok) — nunca declarar `Logger` manualmente
- Primeira instrução de cada endpoint: `log.info` no formato `"MÉTODO para {descrição} - atributo=valor"`
- Placeholders `{}` — nunca concatenação de string
- Nunca logar dados sensíveis: tokens, senhas, secrets

```java
log.info("POST para criar usuário - username={}, email={}", request.username(), request.email());
log.info("GET para buscar usuário - id={}", id);
log.info("PATCH para atualizar status do usuário - id={}, active={}", id, request.active());
```

### Spring Boot 4 (DP-005)

| Situação                  | Errado (SB3)    | Correto (SB4)       |
|---------------------------|-----------------|---------------------|
| Mock em testes            | `@MockBean`     | `@MockitoBean`      |
| Pacote `@WebMvcTest`      | `o.s.b.test.autoconfigure.web.servlet` | `o.s.b.webmvc.test.autoconfigure` |
| Pacote `@DataJpaTest`     | `o.s.b.test.autoconfigure.orm.jpa` | `o.s.b.data.jpa.test.autoconfigure` |
| Pacote `TestEntityManager` | `o.s.b.test.autoconfigure.orm.jpa` | `o.s.b.jpa.test.autoconfigure` |

---

## Convenções de nomenclatura

| Componente                  | Sufixo             | Exemplo                  | Pacote                              |
|-----------------------------|--------------------|--------------------------|-------------------------------------|
| Controller                  | `Controller`       | `UserController`         | `entrypoints/rest/`                 |
| Mapper entrypoint           | `DtoMapper`        | `UserDtoMapper`          | `entrypoints/rest/mapper/`          |
| Use case                    | `UseCase`          | `CreateUserUseCase`      | `application/usecase/`              |
| DataProvider interface      | `DataProvider`     | `UserDataProvider`       | `application/dataprovider/`         |
| DataProvider implementação  | `DataProviderImpl` | `UserDataProviderImpl`   | `infrastructure/dataprovider/`      |
| Mapper infraestrutura       | `JpaMapper`        | `UserJpaMapper`          | `infrastructure/mapper/`            |
| JPA Entity                  | `Jpa`              | `UserJpa`                | `infrastructure/entity/`            |
| JPA Repository              | `JpaRepository`    | `UserJpaRepository`      | `infrastructure/repository/`        |
| JDBC Repository             | `JdbcRepository`   | `UserJdbcRepository`     | `infrastructure/repository/`        |
| Domain DTO                  | `Domain`           | `UserDomain`             | `domain/`                           |
| Request DTO                 | `Request`          | `UserRequest`            | `domain/`                           |
| Response DTO                | `Response`         | `UserResponse`           | `domain/`                           |
| Filter DTO                  | `Filter`           | `UserFilter`             | `domain/`                           |

---

## IDE: IntelliJ IDEA

### JPA Buddy

O projeto usa o plugin **JPA Buddy** para auxiliar na geração de entities e migrations. Para que os mappers MapStruct sejam gerados como `abstract class` (padrão do projeto — DP-001):

`Settings → JPA Buddy → Mapper → MapStruct` → **Mapper type: Abstract Class**

### Processadores de anotação

Lombok e MapStruct são processadores de anotação configurados no `pom.xml`. A ordem é crítica: **Lombok primeiro, MapStruct depois** — o MapStruct lê os getters e setters que o Lombok gerou em tempo de compilação.

```xml
<annotationProcessorPaths>
    <path>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
    </path>
    <path>
        <groupId>org.mapstruct</groupId>
        <artifactId>mapstruct-processor</artifactId>
        <version>${mapstruct.version}</version>
    </path>
</annotationProcessorPaths>
```

Se um mapper não compilar, execute `mvn clean compile` e verifique se o warning do `ReportingPolicy.WARN` indica qual campo está sem mapeamento.

### Build

O projeto usa Maven. Comandos mais usados no desenvolvimento:

| Comando                  | Descrição                                          |
|--------------------------|----------------------------------------------------|
| `mvn clean compile`      | Recompila — necessário após mudança em mapper      |
| `mvn test`               | Executa todos os testes                            |
| `mvn test -pl . -Dtest=CreateUserUseCaseTest` | Executa um teste específico     |
| `mvn spring-boot:run`    | Sobe a aplicação (requer perfil `local` ativo)     |
| `mvn clean package`      | Gera o JAR final                                   |

> O projeto roda com Java 25. O terminal local usa Java 21 — execute pelo IntelliJ IDEA para garantir o JDK correto.

---

## Configuração do ambiente local

O perfil `local` é ativado por padrão em `application.properties`. As variáveis de ambiente são definidas em `application-local.properties`:

| Variável          | Valor padrão (local)  | Descrição                     |
|-------------------|-----------------------|-------------------------------|
| `KC_NAME_REALM`   | `Miguel-Costa`        | Nome do realm no Keycloak     |
| `KC_PORT`         | `58080`               | Porta do Keycloak             |
| `KC_CLIENT_ID`    | `keymaster`           | Client ID para Admin API      |
| `KC_CLIENT_SECRET`| `keymaster-secret`    | Secret do client              |
| `DB_PORT`         | `55432`               | Porta do PostgreSQL           |
| `DB_NAME`         | `costa`               | Nome do banco                 |
| `DB_USER`         | `costa`               | Usuário do banco              |
| `DB_PASSWORD`     | `costa`               | Senha do banco                |

Os serviços de infraestrutura (PostgreSQL e Keycloak) devem estar no ar antes de iniciar a aplicação. Para diagnóstico de startup, consulte a seção de debug no `CLAUDE.md`.

---

*Para detalhes de cada decisão de padrão, consulte `docs/ARCHITECTURE.md` — seção DECISÕES DE PADRÃO.*
