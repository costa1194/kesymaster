# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM eclipse-temurin:25-jdk-alpine AS builder

WORKDIR /app

# Copia o wrapper e o pom primeiro — camada cacheável enquanto o código não mudar
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Baixa dependências em camada separada (só re-executa se o pom.xml mudar)
RUN ./mvnw dependency:go-offline -q

# Copia o código-fonte e builda
COPY src ./src
RUN ./mvnw package -DskipTests -q

# ── Stage 2: Runtime ───────────────────────────────────────────────────────────
FROM eclipse-temurin:25-jre-alpine AS runtime

WORKDIR /app

# Usuário não-root por segurança
RUN addgroup -S keymaster && adduser -S keymaster -G keymaster
USER keymaster

# Copia apenas o jar gerado no stage anterior
COPY --from=builder /app/target/keymaster-*.jar app.jar

# Porta padrão do Keymaster no ecossistema
EXPOSE 8090

ENTRYPOINT ["java", "-jar", "app.jar"]
