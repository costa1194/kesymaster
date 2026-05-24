<!-- generated-by: gsd-doc-writer -->
# Deploy — Keymaster

Este documento descreve como executar o Keymaster localmente, gerar o artefato de produção e publicar a imagem Docker.

---

## Pré-requisitos

| Ferramenta | Versão mínima |
|---|---|
| Java (JDK) | 25 |
| Maven Wrapper (`mvnw`) | incluído no repositório |
| Docker + Docker Compose | qualquer versão recente com suporte a Compose v3.9 |

> O terminal local usa Java 21 — o projeto **só compila e executa via IntelliJ IDEA** ou via Docker (que usa `eclipse-temurin:25-jdk-alpine`). Não tente rodar `./mvnw` diretamente no terminal sem JDK 25.

---

## 1. Ambiente local

### 1.1 Subir infraestrutura (PostgreSQL + Keycloak)

Todos os arquivos necessários ficam em `docker-costa/`:

```
docker-costa/
├── app.yml              # Docker Compose principal
├── .env                 # variáveis de ambiente para o Compose
├── init-databases.sql   # cria o banco "keycloak" no PostgreSQL
└── realm-export.json    # realm "Miguel-Costa" importado no Keycloak
```

Para subir os serviços:

```bash
cd docker-costa
docker compose -f app.yml up -d
```

Para parar:

```bash
docker compose -f app.yml down
```

Para parar e remover volumes (reset completo):

```bash
docker compose -f app.yml down -v
```

### 1.2 O que o Docker Compose sobe

| Serviço | Container | Imagem | Porta exposta |
|---|---|---|---|
| PostgreSQL | `costa-postgres` | `postgres:16-alpine` | `55432` |
| Keycloak | `costa-keycloak` | `quay.io/keycloak/keycloak:24.0.3` | `58080` |

**PostgreSQL** inicializa com dois bancos:
- `costa` — banco principal do Keymaster (schema `keymaster` criado pelo Flyway na primeira execução da aplicação)
- `keycloak` — banco do Keycloak (criado pelo `init-databases.sql`)

**Keycloak** sobe em modo `start-dev` com a flag `--import-realm` e importa automaticamente o arquivo `realm-export.json` montado em `/opt/keycloak/data/import/`.

> **Atenção:** o volume montado para o realm é `/opt/keycloak/data/import/` — **não** `/opt/keycloak/import/`. Essa distinção é crítica; o caminho errado faz o realm não ser importado.

### 1.3 Variáveis de ambiente do Compose

O arquivo `docker-costa/.env` é lido automaticamente pelo Docker Compose:

| Variável | Valor padrão | Descrição |
|---|---|---|
| `DB_NAME` | `costa` | Nome do banco PostgreSQL principal |
| `DB_USER` | `costa` | Usuário do PostgreSQL |
| `DB_PASSWORD` | `costa` | Senha do PostgreSQL |
| `DB_PORT` | `55432` | Porta local mapeada para o PostgreSQL |
| `KC_DB_NAME` | `keycloak` | Nome do banco do Keycloak no PostgreSQL |
| `KC_PORT` | `58080` | Porta local mapeada para o Keycloak |
| `KC_ADMIN_USER` | `admin` | Usuário administrador do Keycloak |
| `KC_ADMIN_PASSWORD` | `admin` | Senha do administrador do Keycloak |
| `KC_NAME_REALM` | `Miguel-Costa` | Nome do realm importado |

### 1.4 Verificar se a infraestrutura está pronta

PostgreSQL:

```bash
docker exec costa-postgres pg_isready -U costa -d costa
```

Keycloak (healthcheck de readiness):

```bash
curl -f http://localhost:58080/health/ready
```

O Keycloak leva até **60 segundos** para inicializar na primeira vez.

---

## 2. Rodar a aplicação

### 2.1 Via IntelliJ IDEA (desenvolvimento)

1. Certifique-se de que a infraestrutura Docker está no ar (`docker compose -f app.yml up -d`)
2. Configure o perfil Spring como `local` (já é o padrão em `application.properties`)
3. Defina as variáveis de ambiente na run configuration do IntelliJ:

```
DB_PORT=55432
DB_NAME=costa
DB_USER=costa
DB_PASSWORD=costa
KC_PORT=58080
KC_NAME_REALM=Miguel-Costa
KC_CLIENT_ID=keymaster
KC_CLIENT_SECRET=keymaster-secret
```

4. Execute a classe principal `KeymasterApplication`

A aplicação sobe na porta `8090`.

### 2.2 Healthcheck da aplicação

```bash
curl http://localhost:8090/actuator/health
```

### 2.3 Inspecionar claims do token (debug de autenticação)

```bash
curl -H "Authorization: Bearer <token>" http://localhost:8090/api/test/claims
curl -H "Authorization: Bearer <token>" http://localhost:8090/api/test/roles
```

---

## 3. Build para produção

### 3.1 Gerar o JAR

```bash
./mvnw clean package -DskipTests
```

O artefato gerado fica em `target/keymaster-<versão>.jar`.

### 3.2 Build da imagem Docker (multi-stage)

O `Dockerfile` na raiz do projeto usa dois estágios:

- **Stage `builder`** — `eclipse-temurin:25-jdk-alpine`: compila o projeto com `./mvnw package -DskipTests`
- **Stage `runtime`** — `eclipse-temurin:25-jre-alpine`: copia apenas o JAR, roda com usuário não-root `keymaster`

```bash
docker build -t keymaster:latest .
```

A imagem expõe a porta `8090`.

### 3.3 Pipeline CI/CD — publicação automática no GHCR

O workflow `.github/workflows/docker-publish.yml` (arquivo: `docker-publish.yml`) dispara:

| Evento | Tag gerada |
|---|---|
| Push para `main` | `latest` |
| Tag `v1.2.3` | `1.2.3`, `1.2`, `1` |

O workflow faz login no GitHub Container Registry (`ghcr.io`) usando `GITHUB_TOKEN` e publica a imagem em `ghcr.io/<owner>/keymaster`.

Não é necessária nenhuma configuração adicional de secrets além do `GITHUB_TOKEN` padrão do GitHub Actions.

---

## 4. Variáveis de ambiente em produção

Para rodar a imagem Docker em produção, as seguintes variáveis **precisam ser injetadas** no container:

| Variável | Obrigatória | Descrição |
|---|---|---|
| `DB_PORT` | Sim | Porta do PostgreSQL |
| `DB_NAME` | Sim | Nome do banco de dados |
| `DB_USER` | Sim | Usuário do PostgreSQL |
| `DB_PASSWORD` | Sim | Senha do PostgreSQL |
| `KC_PORT` | Sim | Porta do Keycloak |
| `KC_NAME_REALM` | Sim | Nome do realm no Keycloak (ex: `Miguel-Costa`) |
| `KC_CLIENT_ID` | Sim | Client ID do client `keymaster` no Keycloak |
| `KC_CLIENT_SECRET` | Sim | Client secret do client `keymaster` no Keycloak |

> `KC_NAME_REALM` é usado tanto para validar os JWTs recebidos (`issuer-uri`) quanto para obter tokens de serviço via `client_credentials`. Um valor errado resulta em falha de startup ou em erros 401.

Exemplo de execução com variáveis:

```bash
docker run -d \
  -p 8090:8090 \
  -e DB_PORT=5432 \
  -e DB_NAME=costa \
  -e DB_USER=costa \
  -e DB_PASSWORD=<senha> \
  -e KC_PORT=8080 \
  -e KC_NAME_REALM=Miguel-Costa \
  -e KC_CLIENT_ID=keymaster \
  -e KC_CLIENT_SECRET=<secret> \
  ghcr.io/<owner>/keymaster:latest
```

<!-- VERIFY: URL base do GHCR e nome do repositório proprietário em produção -->

---

## 5. Troubleshooting de deploy

### Keycloak não importa o realm

**Sintoma:** `docker logs costa-keycloak` não mostra `Miguel-Costa` nos logs de import; endpoints de autenticação retornam 404 no realm.

**Causa mais comum:** volume montado no caminho errado ou flag `--import-realm` ausente no command.

**Verificação:**

```bash
docker logs costa-keycloak | grep "Miguel-Costa"
```

**Solução:**

Confirmar que o `app.yml` tem:
- `command: start-dev --import-realm`
- Volume: `./realm-export.json:/opt/keycloak/data/import/realm-export.json:ro`

O caminho correto é `/opt/keycloak/data/import/` — **não** `/opt/keycloak/import/`.

---

### Aplicação não conecta ao banco

**Sintoma:** `FlywayException` ou `Connection refused` no startup.

**Causas possíveis:**
1. O container `costa-postgres` ainda não está healthy — aguardar o healthcheck completar
2. O schema `keymaster` não existe — o Flyway cria automaticamente na primeira execução desde que o banco `costa` exista
3. Variáveis `DB_*` incorretas na run configuration

**Verificação:**

```bash
docker exec costa-postgres psql -U costa -d costa -c "\dn"
```

Deve listar o schema `keymaster` após o primeiro startup bem-sucedido da aplicação.

---

### 401 em endpoint protegido

**Sintoma:** todas as requisições retornam `401 Unauthorized` mesmo com token válido.

**Causa mais comum:** `issuer-uri` no `application.properties` não bate com o realm do token.

**Verificação:**

1. Inspecionar o claim `iss` do token em [jwt.io](https://jwt.io)
2. Comparar com o valor configurado: `http://localhost:${KC_PORT}/realms/Miguel-Costa`
3. Confirmar que `KC_NAME_REALM` e `KC_PORT` estão corretos nas variáveis de ambiente

---

### 403 com token válido

**Sintoma:** token autentica mas endpoint retorna `403 Forbidden`.

**Verificação:**

```bash
curl -H "Authorization: Bearer <token>" http://localhost:8090/api/test/roles
```

As roles devem aparecer com prefixo `ROLE_` (ex: `ROLE_admin`). Se não aparecerem, o conversor de JWT não está extraindo `realm_access.roles` corretamente.

---

### Flyway falha com erro de schema

**Sintoma:** `FlywayException: Schema "keymaster" does not exist` ou similar.

**Causa:** o schema `keymaster` não foi criado. O Flyway está configurado com `spring.flyway.schemas=keymaster` e precisa que o schema exista antes de rodar as migrations.

A migration `V001__create_scheme.sql` cria o schema. Se o Flyway não consegue nem iniciar, verificar se o banco `costa` existe e se o usuário tem permissão para criar schemas.
