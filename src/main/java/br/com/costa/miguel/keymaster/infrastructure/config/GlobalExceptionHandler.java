package br.com.costa.miguel.keymaster.infrastructure.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Tratamento centralizado de exceções — Sprint 0.
 *
 * Converte exceções lançadas nos use cases e controllers em respostas HTTP
 * padronizadas com o formato:
 * {
 *   "timestamp": "2026-04-15T10:00:00",
 *   "status": 401,
 *   "error": "Unauthorized",
 *   "message": "Token inválido ou expirado"
 * }
 *
 * Sem este handler, qualquer exceção não tratada retorna 500.
 * O teste deveRetornar401QuandoTokenInvalido depende deste handler para passar.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Token JWT inválido, expirado ou mal formado.
     * Lançado pelo ValidateTokenUseCase quando o JwtDecoder rejeita o token.
     */
    @ExceptionHandler(JwtException.class)
    public ResponseEntity<Map<String, Object>> handleJwtException(JwtException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(errorBody(HttpStatus.UNAUTHORIZED, "Token inválido ou expirado"));
    }

    /**
     * Header obrigatório ausente na requisição.
     * Ex: POST /auth/validate sem o header Authorization.
     */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<Map<String, Object>> handleMissingHeader(MissingRequestHeaderException ex) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(errorBody(HttpStatus.BAD_REQUEST, "Header obrigatório ausente: " + ex.getHeaderName()));
    }

    /**
     * Fallback para qualquer exceção não mapeada.
     * Retorna 500 sem expor detalhes internos ao chamador.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(errorBody(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno do servidor"));
    }

    private Map<String, Object> errorBody(HttpStatus status, String message) {
        return Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", message
        );
    }
}
