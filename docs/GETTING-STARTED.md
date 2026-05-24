<!-- generated-by: gsd-doc-writer -->
# Guia de Primeiros Passos — Keymaster

Este guia cobre o caminho completo desde o clone do repositório até a aplicação respondendo localmente.

---

## Pré-requisitos

Antes de começar, instale e configure:

| Ferramenta | Versão mínima | Observação |
|---|---|---|
| Java (JDK) | 25 | Obrigatório. O projeto **não compila** com versões anteriores. |
| Docker | qualquer recente | Necessário para PostgreSQL e Keycloak |
| Docker Compose | V2 (plugin integrado) | Uso: `docker compose` (sem hífen) |
| Maven | 3.9+ | O wrapper `./mvnw` já está incluído no repositório |
| IntelliJ IDEA | qualquer recente | Recomendado; instale o plugin **JPA Buddy** |

> **Importante:** o terminal do sistema operacional deve apontar para o Java 25. Execute `java -version` para confirmar. Se precisar de múltiplas versões de Java, use [SDKMAN](https://sdkman.io/) ou configure o `JAVA_HOME` manualmente.

---

## 1. Clonar o repositório

```bash
git clone <url-do-repositorio>
cd keymaster
```

---

## 2. Subir a infraestrutura local

O projeto depende de **PostgreSQL** e **Keycloak** rodando via Docker. O arquivo de composição está em `docker-costa/`.

```bash
cd docker-costa
docker compose -f app.yml up -d
```

O que sobe:

| Container | Imagem | Porta no host | Finalidade |
|---|---|---|---|
| `costa-postgres` | `postgres:16-alpine` | `55432` | Banco de dados da aplicação (`costa`) e banco do Keycloak (`keycloak`) |
| `costa-keycloak` | `quay.io/keycloak/keycloak:24.0.3` | `58080` | Identity provider — realm `Miguel-Costa` importado automaticamente |

O Keycloak aguarda o Postgres ficar saudável antes de iniciar. Na primeira execução, o import do realm pode levar até 60 segundos. Verifique:

```bash
docker logs costa-keycloak | grep "Miguel-Costa"
```

Quando o realm estiver importado, você verá uma linha confirmando o nome do realm.

---

## 3. Configurar `application-local.properties`

Crie o arquivo abaixo em `src/main/resources/application-local.properties`. Ele **não deve ser commitado** — já está no `.gitignore`.

```properties
# ===============================
# POSTGRES
# ===============================
DB_PORT=55432
DB_NAME=costa
DB_USER=costa
DB_PASSWORD=costa

# ===============================
# KEYCLOAK
# ===============================
KC_PORT=58080
KC_NAME_REALM=Miguel-Costa
KC_CLIENT_ID=keymaster
KC_CLIENT_SECRET=keymaster-secret

# ===============================
# PROJETO
# ===============================
PROJECT_NAME=keymaster
```

### Descrição de cada variável

| Variável | Descrição |
|---|---|
| `DB_PORT` | Porta do PostgreSQL no host (mapeada pelo Docker; padrão: `55432`) |
| `DB_NAME` | Nome do banco de dados da aplicação (padrão: `costa`) |
| `DB_USER` | Usuário do banco (padrão: `costa`) |
| `DB_PASSWORD` | Senha do banco (padrão: `costa`) |
| `KC_PORT` | Porta do Keycloak no host (mapeada pelo Docker; padrão: `58080`) |
| `KC_NAME_REALM` | Nome do realm no Keycloak (padrão: `Miguel-Costa`) |
| `KC_CLIENT_ID` | Client ID do serviço Keymaster no realm (padrão: `keymaster`) |
| `KC_CLIENT_SECRET` | Client secret correspondente ao `KC_CLIENT_ID` (padrão: `keymaster-secret`) |

> Os valores acima refletem o ambiente de desenvolvimento local definido em `docker-costa/.env`. Em produção, substitua todos por valores reais e seguros.

---

## 4. Compilar o projeto

De volta à raiz do projeto:

```bash
cd ..
./mvnw clean package -DskipTests
```

---

## 5. Rodar a aplicação

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

A aplicação sobe na porta padrão do Spring Boot (`8080`). Confirme nos logs a linha:

```
Started KeymasterApplication in X.XXX seconds
```

---

## 6. Verificar que está funcionando

### Health rápido — autenticação

Para confirmar que o Spring Security está operacional, você precisa de um token JWT emitido pelo Keycloak local. Obtenha um token via `client_credentials`:

```bash
curl -s -X POST \
  "http://localhost:58080/realms/Miguel-Costa/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=client_credentials&client_id=keymaster&client_secret=keymaster-secret" \
  | jq '.access_token'
```

Com o token em mãos, chame o endpoint de diagnóstico:

```bash
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/test
```

Resposta esperada: `200 OK`. Isso confirma que o Spring valida o JWT contra o Keycloak local com sucesso.

### Inspecionar claims do token

```bash
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/test/claims
```

### Ver roles extraídas pelo Spring

```bash
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/test/roles
```

---

## Problemas comuns

### Startup falha imediatamente

1. `docker ps` — os containers `costa-postgres` e `costa-keycloak` estão no ar?
2. `application-local.properties` existe em `src/main/resources/`?
3. As variáveis `KC_CLIENT_ID` e `KC_CLIENT_SECRET` estão preenchidas?
4. Flyway retornou erro de schema? Verifique se o schema `keymaster` existe no banco — o `init-databases.sql` cria apenas o banco `keycloak`; o schema `keymaster` é criado pela primeira migration Flyway.

### 401 em endpoint protegido

1. O header `Authorization: Bearer <token>` está presente na requisição?
2. O token foi emitido pelo realm `Miguel-Costa`? Verifique o claim `iss` em [jwt.io](https://jwt.io).
3. O `issuer-uri` em `application.properties` aponta para `http://localhost:${KC_PORT}/realms/Miguel-Costa`?

### 403 com token válido

1. Chame `GET /api/test/roles` e veja quais roles o Spring enxerga.
2. As roles chegam com prefixo `ROLE_admin`? O converter em `SecurityConfig` deve prefixar `ROLE_`.

### Mapper não compila

1. Execute `./mvnw clean compile` — o Lombok deve aparecer antes do MapStruct nos `annotationProcessorPaths`.
2. Algum campo sem `@Mapping(ignore=true)`? Verifique warnings de `ReportingPolicy.WARN`.

---

## Próximos passos

| Documento | Conteúdo |
|---|---|
| [`docs/ARCHITECTURE.md`](ARCHITECTURE.md) | Camadas, padrões DP-001 a DP-006, fluxo de dados e convenções de código |
| [`docs/CHANGELOG.md`](CHANGELOG.md) | Histórico de sprints e decisões técnicas |
