<!-- generated-by: gsd-doc-writer -->
# Testes — Keymaster

Guia de referência para rodar, entender e escrever testes no projeto Keymaster.

---

## Como rodar os testes

### Suíte completa

```bash
mvn test
```

### Por camada (filtro por pacote/classe)

```bash
# Apenas use cases
mvn test -Dtest="*UseCaseTest"

# Apenas controllers
mvn test -Dtest="*ControllerTest"

# Apenas repositórios
mvn test -Dtest="*RepositoryTest"

# Apenas cliente Keycloak
mvn test -Dtest="KeycloakClientTest"

# Apenas teste de contexto (Testcontainers)
mvn test -Dtest="KeymasterApplicationTests"
```

### Classe ou método específico

```bash
# Classe inteira
mvn test -Dtest="CreateUserUseCaseTest"

# Método específico
mvn test -Dtest="CreateUserUseCaseTest#deveCriarUsuarioEVinculoQuandoDadosValidos"
```

### Pular os testes de contexto (Testcontainers) em máquinas sem Docker

```bash
mvn test -Dtest="!KeymasterApplicationTests"
```

---

## Estratégia de testes por camada

| Camada | Tipo de teste | Framework / anotação | Banco |
|---|---|---|---|
| Use cases (`application/usecase/`) | Unitário puro | `@ExtendWith(MockitoExtension.class)` | Nenhum |
| Controllers (`entrypoints/rest/`) | Slice de web | `@WebMvcTest` + `MockMvc` | Nenhum |
| Repositórios (`infrastructure/repository/`) | Slice de JPA | `@DataJpaTest` + H2 em `MODE=PostgreSQL` | H2 em memória |
| Cliente Keycloak (`infrastructure/keycloak/`) | Unitário puro | `@ExtendWith(MockitoExtension.class)` | Nenhum |
| Contexto da aplicação | Integração | `@SpringBootTest` + Testcontainers | PostgreSQL 16 real |

---

## Atenção: diferenças críticas do Spring Boot 4 (DP-005)

O Spring Boot 4 separou os starters de teste em artefatos independentes e renomeou anotações.
Usar os pacotes antigos (Spring Boot 3) causa erros de compilação ou comportamento silenciosamente incorreto.

### Anotação de mock

```java
// ERRADO — removido no Spring Boot 4
@MockBean
private UserDtoMapper userDtoMapper;

// CORRETO — Spring Boot 4
@MockitoBean
private UserDtoMapper userDtoMapper;
```

### Pacotes de @WebMvcTest e @DataJpaTest

```java
// ERRADO — pacotes do Spring Boot 3
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;

// CORRETO — pacotes do Spring Boot 4
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
```

### Dependências de teste no `pom.xml`

O Spring Boot 4 exige starters separados para cada slice:

```xml
<!-- Slice de web: @WebMvcTest, MockMvc -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- Slice de JPA: @DataJpaTest, TestEntityManager, @AutoConfigureTestDatabase -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa-test</artifactId>
    <scope>test</scope>
</dependency>
```

---

## Exemplos por tipo

### Use case — JUnit + Mockito puro

Não usa nenhuma anotação Spring. O `@ExtendWith(MockitoExtension.class)` injeta os mocks diretamente
no construtor ou campos anotados com `@InjectMocks`. O padrão de nomenclatura segue `deve[Resultado]Quando[Condição]`.

```java
@ExtendWith(MockitoExtension.class)
class CreateUserUseCaseTest {

    @Mock
    private UserDataProvider userDataProvider;

    @Mock
    private TenantDataProvider tenantDataProvider;

    @InjectMocks
    private CreateUserUseCase createUserUseCase;

    @Test
    @DisplayName("execute — deve criar usuário e vínculo com tenant quando dados válidos")
    void deveCriarUsuarioEVinculoQuandoDadosValidos() {
        // Arrange
        UserDomain request = UserDomain.builder()
                .keycloakId(KEYCLOAK_ID)
                .username("miguel")
                .email("miguel@teste.com")
                .tenantId(TENANT_ID)
                .build();
        TenantDomain tenant = TenantDomain.builder().id(TENANT_ID).name("acervo").build();
        UserDomain saved = UserDomain.builder().id(USER_ID).keycloakId(KEYCLOAK_ID).build();

        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.of(tenant));
        when(userDataProvider.findByKeycloakId(KEYCLOAK_ID)).thenReturn(Optional.empty());
        when(userDataProvider.save(request)).thenReturn(saved);

        // Act
        UserDomain result = createUserUseCase.execute(request);

        // Assert
        assertThat(result.getId()).isEqualTo(USER_ID);
        verify(userTenantDataProvider).save(USER_ID, TENANT_ID, List.of("user"));
    }

    @Test
    @DisplayName("execute — deve lançar NotFoundException quando tenant não existe")
    void deveLancarExcecaoQuandoTenantNaoExiste() {
        UserDomain request = buildRequest();
        when(tenantDataProvider.findById(TENANT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> createUserUseCase.execute(request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(TENANT_ID.toString());

        verify(userDataProvider, never()).save(any());
    }
}
```

**Regras do padrão de use case:**
- `@ExtendWith(MockitoExtension.class)` — sem Spring context, execução rápida
- `@InjectMocks` no use case, `@Mock` em cada DataProvider
- AssertJ para asserções (`assertThat`, `assertThatThrownBy`)
- `verify(mock, never()).método()` para confirmar que chamadas indesejadas não ocorreram

---

### Controller — @WebMvcTest + MockMvc

Carrega apenas a camada web. Todos os beans de serviço, use cases e mappers devem ser declarados
com `@MockitoBean`. O `@Import(SecurityConfig.class)` é obrigatório para que o filtro JWT do
resource server esteja ativo no teste.

```java
@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private CreateUserUseCase createUserUseCase;
    @MockitoBean private GetUserUseCase getUserUseCase;
    @MockitoBean private UserDtoMapper userDtoMapper;

    @Test
    @DisplayName("POST /users — deve retornar 201 quando usuário criado com sucesso")
    void deveCriarUsuarioERetornar201() throws Exception {
        UserDomain domain = UserDomain.builder().build();
        UserResponse response = new UserResponse(USER_ID, "miguel", "miguel@teste.com",
                "kc-uuid-123", true, List.of());

        when(userDtoMapper.toDomain(any())).thenReturn(domain);
        when(createUserUseCase.execute(domain)).thenReturn(domain);
        when(userDtoMapper.toResponse(domain)).thenReturn(response);

        mockMvc.perform(post("/users")
                        .with(jwt())                            // token JWT simulado
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "keycloakId": "kc-uuid-123",
                                  "username": "miguel",
                                  "email": "miguel@teste.com",
                                  "tenantId": "%s"
                                }
                                """.formatted(TENANT_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("miguel"))
                .andExpect(jsonPath("$.id").value(USER_ID.toString()));
    }

    @Test
    @DisplayName("POST /users — deve retornar 401 quando sem token")
    void deveRetornar401SemToken() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
```

**Regras do padrão de controller:**
- `@WebMvcTest(MinhaController.class)` carrega somente o controller alvo
- `@Import(SecurityConfig.class)` ativa o resource server JWT no contexto de teste
- `.with(jwt())` simula um token válido sem precisar de Keycloak em execução
- Para testar endpoints com `@PreAuthorize("hasRole('admin')")`, usar `.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin")))`
- `@MockitoBean` em **todos** os beans injetados no controller (use cases + mapper)
- Esquecer o `@MockitoBean` do mapper gera `NoSuchBeanDefinitionException` no startup do contexto de teste

#### Testando controle de acesso por role

```java
@Test
@DisplayName("POST /tenants — deve retornar 403 quando usuário não é admin")
void deveRetornar403QuandoNaoAdmin() throws Exception {
    mockMvc.perform(post("/tenants")
                    .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user")))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"name": "acervo", "clientId": "acervo-client"}
                            """))
            .andExpect(status().isForbidden());
}
```

---

### Repositório — @DataJpaTest + H2 em modo PostgreSQL

Testa as queries JPA em isolamento. O Flyway é desativado e o Hibernate cria o schema via
`ddl-auto=create-drop`. O H2 roda em `MODE=PostgreSQL` para maximizar a compatibilidade de sintaxe SQL.

```java
@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:userrepotest;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;INIT=CREATE SCHEMA IF NOT EXISTS keymaster",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserJpaRepositoryTest {

    @Autowired
    private UserJpaRepository repository;

    @Autowired
    private TestEntityManager em;

    @Test
    @DisplayName("findByKeycloakId — deve retornar usuário quando existe")
    void deveRetornarUsuarioQuandoExiste() {
        UserJpa user = new UserJpa();
        user.setUsername("user_kc-abc");
        user.setEmail("kc-abc@test.com");
        user.setKeycloakId("kc-abc-001");
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());

        UserJpa saved = em.persistFlushFind(user);

        Optional<UserJpa> result = repository.findByKeycloakId("kc-abc-001");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
    }
}
```

**Regras do padrão de repositório:**
- `@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)` mantém o datasource
  configurado nas `properties` da anotação, em vez de substituir por H2 automático
- `INIT=CREATE SCHEMA IF NOT EXISTS keymaster` garante que o schema existe antes do Hibernate criar as tabelas
- Cada teste de repositório usa um banco H2 com nome diferente (`mem:userrepotest`, `mem:tenantrepotest`) para isolamento entre suítes executadas em paralelo
- `em.persistAndFlush(entity)` persiste e sincroniza; `em.clear()` limpa o cache de primeiro nível antes
  de buscar — obrigatório para validar queries com `JOIN FETCH`

#### Validando lazy loading com JOIN FETCH

```java
@Test
@DisplayName("findByIdUserIdAndIdTenantId — deve retornar vínculo com tenant carregado (JOIN FETCH)")
void deveRetornarVinculoComTenantCarregado() {
    em.persistAndFlush(buildLink(user, tenant, List.of("user")));
    em.clear();  // limpa cache — força carregamento real pelo repositório

    Optional<UserTenantJpa> result = repository.findByIdUserIdAndIdTenantId(user.getId(), tenant.getId());

    assertThat(result).isPresent();
    assertThat(result.get().getTenant()).isNotNull();          // garante que o JOIN FETCH funcionou
    assertThat(result.get().getTenant().getName()).isEqualTo("acervo");
}
```

---

### Cliente Keycloak — WebClient com ExchangeFunction mockada

O `KeycloakClient` usa `WebClient` para chamar o Keycloak Admin API. O teste injeta uma
`ExchangeFunction` mockada para simular respostas HTTP sem servidor real.

```java
@ExtendWith(MockitoExtension.class)
class KeycloakClientTest {

    private KeycloakClient keycloakClient;

    @Mock
    private KeycloakProperties props;

    private ExchangeFunction exchangeFunction;

    @BeforeEach
    void setUp() {
        exchangeFunction = mock(ExchangeFunction.class);
        WebClient webClient = WebClient.builder()
                .baseUrl("http://keycloak-test")
                .exchangeFunction(exchangeFunction)
                .build();
        keycloakClient = new KeycloakClient(webClient, props);
        when(props.getRealm()).thenReturn("test-realm");
    }

    @Test
    @DisplayName("findByKeycloakId — deve retornar o usuário quando encontrado no Keycloak")
    void deveRetornarUsuarioQuandoEncontrado() {
        ClientResponse response = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("""
                        {"id":"abc-123","username":"miguel","email":"miguel@test.com",
                        "enabled":true,"firstName":"Miguel","lastName":"Costa"}
                        """)
                .build();
        when(exchangeFunction.exchange(any())).thenReturn(Mono.just(response));

        Optional<KeycloakUserDomain> result = keycloakClient.findByKeycloakId("abc-123");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo("abc-123");
    }
}
```

---

## Records nos testes

Os DTOs de domínio (`TenantResponse`, `UserResponse`, `UserTenantResponse`, `TokenResponse`) são
declarados como `record`. Não existe builder — use o construtor canônico diretamente.

```java
// TenantResponse(UUID id, String name, String clientId, Boolean active)
TenantResponse response = new TenantResponse(TENANT_ID, "acervo", "acervo-client", true);

// UserResponse(UUID id, String username, String email, String keycloakId, Boolean active, List<UserTenantResponse> tenants)
UserResponse response = new UserResponse(USER_ID, "miguel", "miguel@teste.com", "kc-uuid-123", true, List.of());

// UserTenantResponse(UUID userId, UUID tenantId, String tenantName, List<String> roles, LocalDateTime grantedAt)
UserTenantResponse response = new UserTenantResponse(USER_ID, TENANT_ID, "acervo", List.of("user"), LocalDateTime.now());
```

Os DTOs de request (`TenantRequest`, `UserRequest`, `TenantStatusRequest`) também são records.
Nos testes de controller, o body é passado como JSON text block — o construtor direto é usado
apenas quando o objeto precisa ser referenciado no código Java (ex.: no mock do mapper).

---

## Testcontainers — teste de contexto da aplicação

O `KeymasterApplicationTests` sobe o contexto Spring completo com PostgreSQL real via Testcontainers.
Isso valida que as migrações Flyway, a configuração de segurança e todos os beans sobem sem erro.

```java
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class KeymasterApplicationTests {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Test
    void contextLoads() {
    }
}
```

**Quando usar Testcontainers:**
- Validar que o contexto Spring sobe corretamente com banco real
- Verificar que as migrações Flyway executam sem conflito após alterações de schema
- Não usar em testes de lógica de negócio — use case tests com Mockito são mais rápidos e suficientes

**Requisito:** Docker deve estar em execução na máquina. O teste é ignorado automaticamente se
Docker não estiver disponível quando `@Testcontainers` detectar ausência do daemon.

**Perfil de teste:** O `application-test.properties` define valores placeholder para variáveis de
ambiente obrigatórias (KC_PORT, KC_CLIENT_ID, etc.), evitando falha no startup por variáveis ausentes.
O `@DynamicPropertySource` sobrepõe a URL do banco com as coordenadas do container efêmero.

---

## Configuração de ambiente de teste

O arquivo `src/test/resources/application-test.properties` resolve as variáveis `${...}` referenciadas
em `application.properties` sem depender de ambiente local:

```properties
# PostgreSQL — sobreposto via @DynamicPropertySource no KeymasterApplicationTests
DB_PORT=5432
DB_NAME=testdb
DB_USER=sa
DB_PASSWORD=

# Keycloak — jwk-set-uri evita OIDC discovery no startup
KC_PORT=9999
KC_NAME_REALM=test
KC_CLIENT_ID=test-client
KC_CLIENT_SECRET=test-secret

spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:${KC_PORT}/realms/${KC_NAME_REALM}/protocol/openid-connect/certs
```

O `jwk-set-uri` explícito é necessário porque quando ele está presente o Spring Security não
tenta descobrir o issuer via OIDC (`.well-known/openid-configuration`), o que causaria falha
de conexão em testes que não têm Keycloak no ar.

---

## Nomenclatura e convenções

### Nomes de método

Padrão: `deve[Resultado]Quando[Condição]`

```java
void deveCriarUsuarioEVinculoQuandoDadosValidos()
void deveLancarExcecaoQuandoTenantNaoExiste()
void deveRetornar404QuandoUsuarioNaoEncontrado()
void deveRetornarListaVaziaQuandoSemVinculos()
void naoDeveChamarKeycloakQuandoUsuarioJaExisteNoBanco()
```

### @DisplayName

Sempre em português. Formato: `"MÉTODO/AÇÃO — deve[resultado]"`

```java
@DisplayName("execute — deve criar usuário e vínculo com tenant quando dados válidos")
@DisplayName("POST /users — deve retornar 201 quando usuário criado com sucesso")
@DisplayName("findByKeycloakId — deve retornar usuário quando existe")
```

### Estrutura AAA

Todos os testes seguem Arrange / Act / Assert. Nos testes de use case, os comentários
`// Arrange`, `// Act`, `// Assert` são usados explicitamente. Nos testes de controller,
o padrão é implícito (mock setup → `mockMvc.perform` → `andExpect`).

---

## Cobertura

Não há threshold de cobertura configurado no projeto. A cobertura é verificada manualmente via:

```bash
mvn test jacoco:report
# Relatório em: target/site/jacoco/index.html
```

O JaCoCo está disponível via `spring-boot-starter-test` (transitivo). Nenhuma configuração
adicional de plugin é necessária para gerar o relatório básico.

---

## Resumo das dependências de teste

| Dependência | Versão | Uso |
|---|---|---|
| `spring-boot-starter-test` | 4.0.5 (BOM) | JUnit 5, Mockito, AssertJ, base de testes |
| `spring-boot-starter-webmvc-test` | 4.0.5 (BOM) | `@WebMvcTest`, `MockMvc` |
| `spring-boot-starter-data-jpa-test` | 4.0.5 (BOM) | `@DataJpaTest`, `TestEntityManager`, `@AutoConfigureTestDatabase` |
| `spring-security-test` | (BOM) | `.with(jwt())`, `SecurityMockMvcRequestPostProcessors` |
| `h2` | (BOM) | Banco em memória para `@DataJpaTest` |
| `spring-boot-testcontainers` | 4.0.5 (BOM) | Integração Spring + Testcontainers |
| `testcontainers:postgresql` | 1.20.4 | Container PostgreSQL 16 |
| `testcontainers:junit-jupiter` | 1.20.4 | `@Testcontainers`, `@Container` |
