package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.domain.TokenValidationDomain;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Use case responsável por validar um token JWT e extrair suas informações.
 * Sprint 1 — Autenticação e Validação de Token.
 * <p>
 * RESPONSABILIDADE: recebe um token bruto (string), delega a validação
 * criptográfica ao JwtDecoder do Spring (que já sabe como falar com o Keycloak),
 * e monta um TokenValidationDomain com as informações relevantes.
 * <p>
 * POR QUE JwtDecoder aqui e não no Controller?
 * O Controller deve apenas receber e devolver dados HTTP.
 * A lógica de "o que fazer com um token válido" é regra de negócio
 * e pertence ao use case.
 * <p>
 * POR QUE não é @Service?
 * Convenção do projeto: use cases são @Component com nome terminando em UseCase.
 *
 * @Service seria semanticamente correto também, mas @Component deixa
 * mais explícito que é uma peça da arquitetura, não um service genérico.
 */
@Component
@RequiredArgsConstructor
public class ValidateTokenUseCase {

    // JwtDecoder é configurado automaticamente pelo Spring Boot quando
    // spring.security.oauth2.resourceserver.jwt.issuer-uri está no properties.
    // Ele busca as chaves públicas do Keycloak e valida assinatura + expiração.
    private final JwtDecoder jwtDecoder;

    /**
     * Valida o token e retorna suas informações.
     *
     * @param rawToken token JWT bruto (sem o prefixo "Bearer ")
     * @return TokenValidationDomain com os dados extraídos do token
     * @throws JwtException se o token for inválido, expirado ou mal formado
     */
    public TokenValidationDomain execute(String rawToken) {
        // JwtDecoder valida assinatura + expiração + issuer automaticamente.
        // Se o token for inválido, lança JwtException — não precisamos tratar aqui,
        // o GlobalExceptionHandler (a criar) vai converter para HTTP 401.
        Jwt jwt = jwtDecoder.decode(rawToken);

        return TokenValidationDomain.builder()
                .valid(true)
                .subject(jwt.getSubject())
                .username(jwt.getClaimAsString("preferred_username"))
                .email(jwt.getClaimAsString("email"))
                .roles(extractRoles(jwt))
                .build();
    }

    /**
     * Extrai as roles do claim realm_access.roles do token Keycloak.
     * <p>
     * Estrutura do claim no JWT:
     * {
     * "realm_access": {
     * "roles": ["admin", "user", "offline_access"]
     * }
     * }
     */
    private List<String> extractRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null) {
            return Collections.emptyList();
        }
        Object roles = realmAccess.get("roles");
        if (roles instanceof List<?> list) {
            return list.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return Collections.emptyList();
    }
}
