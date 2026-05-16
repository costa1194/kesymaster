#!/bin/sh
# =============================================================================
# seed-keycloak.sh
# Cria o realm Miguel-Costa com roles, grupos, client e usuários de teste
# via Admin REST API. Roda uma única vez após o Keycloak estar disponível.
#
# Requer: curlimages/curl (já inclui curl + sh)
# Variáveis esperadas via environment no docker-compose:
#   KC_BASE_URL        ex: http://costa-keycloak:8080
#   KC_ADMIN_USER      ex: admin
#   KC_ADMIN_PASSWORD  ex: admin
#   KC_REALM_NAME      ex: Miguel-Costa
# =============================================================================

KC_BASE_URL="${KC_BASE_URL:-http://costa-keycloak:8080}"
ADMIN_USER="${KC_ADMIN_USER:-admin}"
ADMIN_PASS="${KC_ADMIN_PASSWORD:-admin}"
REALM="${KC_REALM_NAME:-Miguel-Costa}"

# -----------------------------------------------------------------------------
# Helper: extrai o valor de um campo JSON pelo nome da chave
# Uso: extract_field <chave> <json>
# Funciona mesmo com campos em ordem variável (sem jq).
# -----------------------------------------------------------------------------
extract_field() {
  KEY="$1"
  JSON="$2"
  echo "$JSON" | sed 's/,/\n/g' | grep "\"$KEY\"" | sed 's/.*"'"$KEY"'":"\([^"]*\)".*/\1/'
}

# -----------------------------------------------------------------------------
# Aguarda o Keycloak estar pronto
# -----------------------------------------------------------------------------
echo ">> Aguardando Keycloak em $KC_BASE_URL ..."
until curl -sf "$KC_BASE_URL/health/ready" > /dev/null 2>&1; do
  echo "   ... ainda não está pronto, aguardando 3s"
  sleep 3
done
echo ">> Keycloak disponível."

# -----------------------------------------------------------------------------
# Obtém token de admin do realm master
# -----------------------------------------------------------------------------
echo ">> Obtendo token de admin..."
TOKEN_RESPONSE=$(curl -sf \
  -X POST "$KC_BASE_URL/realms/master/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=admin-cli" \
  -d "username=$ADMIN_USER" \
  -d "password=$ADMIN_PASS")

TOKEN=$(echo "$TOKEN_RESPONSE" | grep -o '"access_token":"[^"]*"' | cut -d'"' -f4)

if [ -z "$TOKEN" ]; then
  echo "ERRO: Não foi possível obter token de admin. Verifique KC_ADMIN_USER e KC_ADMIN_PASSWORD."
  exit 1
fi
echo ">> Token obtido."

# Helpers para chamadas autenticadas
kc_post() {
  URL="$1"
  BODY="$2"
  curl -sf -o /dev/null -w "%{http_code}" \
    -X POST "$KC_BASE_URL$URL" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "$BODY"
}

kc_get() {
  URL="$1"
  curl -sf \
    -X GET "$KC_BASE_URL$URL" \
    -H "Authorization: Bearer $TOKEN"
}

# -----------------------------------------------------------------------------
# Verifica se o realm já existe (idempotência)
# -----------------------------------------------------------------------------
echo ">> Verificando se realm '$REALM' já existe..."
EXISTING=$(kc_get "/admin/realms/$REALM" 2>/dev/null | grep -o '"realm":"[^"]*"' | cut -d'"' -f4)
if [ "$EXISTING" = "$REALM" ]; then
  echo ">> Realm '$REALM' já existe. Nada a fazer."
  exit 0
fi

# -----------------------------------------------------------------------------
# 1. Cria o realm
# -----------------------------------------------------------------------------
echo ">> Criando realm '$REALM'..."
STATUS=$(kc_post "/admin/realms" '{
  "realm": "'"$REALM"'",
  "enabled": true,
  "sslRequired": "external",
  "registrationAllowed": false,
  "loginWithEmailAllowed": true,
  "duplicateEmailsAllowed": false,
  "resetPasswordAllowed": false,
  "editUsernameAllowed": false,
  "bruteForceProtected": false,
  "accessTokenLifespan": 300,
  "ssoSessionIdleTimeout": 1800,
  "ssoSessionMaxLifespan": 36000
}')
echo "   Status: $STATUS"

# -----------------------------------------------------------------------------
# 2. Cria roles
# -----------------------------------------------------------------------------
echo ">> Criando roles..."
STATUS=$(kc_post "/admin/realms/$REALM/roles" '{"name":"admin","description":"Administrador do sistema"}')
echo "   admin: $STATUS"

STATUS=$(kc_post "/admin/realms/$REALM/roles" '{"name":"user","description":"Usuário padrão"}')
echo "   user: $STATUS"

# -----------------------------------------------------------------------------
# 3. Obtém IDs das roles
# Busca cada role individualmente — objeto único, parsing simples
# -----------------------------------------------------------------------------
ROLE_ADMIN_RESP=$(kc_get "/admin/realms/$REALM/roles/admin")
ROLE_USER_RESP=$(kc_get  "/admin/realms/$REALM/roles/user")

ROLE_ADMIN_ID=$(extract_field "id" "$ROLE_ADMIN_RESP")
ROLE_USER_ID=$(extract_field  "id" "$ROLE_USER_RESP")

echo "   role admin id: $ROLE_ADMIN_ID"
echo "   role user  id: $ROLE_USER_ID"

if [ -z "$ROLE_ADMIN_ID" ] || [ -z "$ROLE_USER_ID" ]; then
  echo "ERRO: Não foi possível obter IDs das roles. Abortando."
  exit 1
fi

# -----------------------------------------------------------------------------
# 4. Cria grupos e associa roles
# -----------------------------------------------------------------------------
echo ">> Criando grupos..."
STATUS=$(kc_post "/admin/realms/$REALM/groups" '{"name":"keymaster - admin"}')
echo "   keymaster - admin: $STATUS"

STATUS=$(kc_post "/admin/realms/$REALM/groups" '{"name":"keymaster - user"}')
echo "   keymaster - user: $STATUS"

# A API retorna array de objetos. Dividimos por "}" para isolar cada objeto
# e buscamos o bloco que contém o nome desejado, depois extraímos "id".
GROUPS_JSON=$(kc_get "/admin/realms/$REALM/groups")

GROUP_ADMIN_ID=$(echo "$GROUPS_JSON" \
  | tr '}' '\n' \
  | grep '"keymaster - admin"' \
  | grep -o '"id":"[^"]*"' \
  | cut -d'"' -f4)

GROUP_USER_ID=$(echo "$GROUPS_JSON" \
  | tr '}' '\n' \
  | grep '"keymaster - user"' \
  | grep -o '"id":"[^"]*"' \
  | cut -d'"' -f4)

echo "   group admin id: $GROUP_ADMIN_ID"
echo "   group user  id: $GROUP_USER_ID"

if [ -z "$GROUP_ADMIN_ID" ] || [ -z "$GROUP_USER_ID" ]; then
  echo "ERRO: Não foi possível obter IDs dos grupos. Abortando."
  exit 1
fi

echo ">> Associando roles aos grupos..."
STATUS=$(kc_post "/admin/realms/$REALM/groups/$GROUP_ADMIN_ID/role-mappings/realm" '[{"id":"'"$ROLE_ADMIN_ID"'","name":"admin"}]')
echo "   admin → keymaster - admin: $STATUS"

STATUS=$(kc_post "/admin/realms/$REALM/groups/$GROUP_USER_ID/role-mappings/realm" '[{"id":"'"$ROLE_USER_ID"'","name":"user"}]')
echo "   user  → keymaster - user: $STATUS"

# -----------------------------------------------------------------------------
# 5. Cria client keymaster
# -----------------------------------------------------------------------------
echo ">> Criando client 'keymaster'..."
STATUS=$(kc_post "/admin/realms/$REALM/clients" '{
  "clientId": "keymaster",
  "name": "Keymaster Service",
  "enabled": true,
  "clientAuthenticatorType": "client-secret",
  "secret": "keymaster-secret",
  "redirectUris": ["/*"],
  "webOrigins": ["/*"],
  "standardFlowEnabled": true,
  "implicitFlowEnabled": false,
  "directAccessGrantsEnabled": true,
  "serviceAccountsEnabled": true,
  "publicClient": false,
  "bearerOnly": false,
  "consentRequired": false,
  "fullScopeAllowed": true,
  "protocol": "openid-connect"
}')
echo "   Status: $STATUS"

# -----------------------------------------------------------------------------
# 6. Cria usuários de teste
# -----------------------------------------------------------------------------
echo ">> Criando usuários de teste..."

STATUS=$(kc_post "/admin/realms/$REALM/users" '{
  "username": "admin-test",
  "email": "admin-test@keymaster.dev",
  "firstName": "Admin",
  "lastName": "Test",
  "enabled": true,
  "emailVerified": true,
  "credentials": [{"type":"password","value":"admin123","temporary":false}],
  "groups": ["/keymaster - admin"]
}')
echo "   admin-test: $STATUS"

STATUS=$(kc_post "/admin/realms/$REALM/users" '{
  "username": "user-test",
  "email": "user-test@keymaster.dev",
  "firstName": "User",
  "lastName": "Test",
  "enabled": true,
  "emailVerified": true,
  "credentials": [{"type":"password","value":"user123","temporary":false}],
  "groups": ["/keymaster - user"]
}')
echo "   user-test: $STATUS"

STATUS=$(kc_post "/admin/realms/$REALM/users" '{
  "username": "nogroup-test",
  "email": "nogroup-test@keymaster.dev",
  "firstName": "NoGroup",
  "lastName": "Test",
  "enabled": true,
  "emailVerified": true,
  "credentials": [{"type":"password","value":"nogroup123","temporary":false}]
}')
echo "   nogroup-test: $STATUS"

echo ""
echo "================================================="
echo ">> Seed concluído para realm '$REALM'."
echo "   admin-test   / admin123   → role: admin"
echo "   user-test    / user123    → role: user"
echo "   nogroup-test / nogroup123 → sem role/grupo"
echo "================================================="
