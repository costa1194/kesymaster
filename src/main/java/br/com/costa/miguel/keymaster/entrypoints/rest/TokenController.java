package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.ValidateTokenUseCase;
import br.com.costa.miguel.keymaster.domain.TokenResponse;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.TokenDtoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint de validação de token — Sprint 1.
 * <p>
 * Responsabilidades do controller:
 * 1. Receber o header Authorization
 * 2. Extrair o token bruto
 * 3. Delegar a validação ao use case
 * 4. Converter o resultado para Response via mapper
 * 5. Devolver o HTTP correto
 * <p>
 * O controller não sabe quais campos existem no TokenValidationDomain
 * nem no TokenResponse — essa é responsabilidade do TokenDtoMapper.
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class TokenController {

    private final ValidateTokenUseCase validateTokenUseCase;
    private final TokenDtoMapper tokenDtoMapper;

    @PostMapping("/validate")
    public ResponseEntity<TokenResponse> validate(
            @RequestHeader("Authorization") String authorizationHeader) {

        String rawToken = authorizationHeader.replace("Bearer ", "").trim();

        return ResponseEntity.ok(
                tokenDtoMapper.toResponse(
                        validateTokenUseCase.execute(rawToken)));
    }
}