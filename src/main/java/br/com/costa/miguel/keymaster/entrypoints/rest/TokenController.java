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

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class TokenController {

    private final ValidateTokenUseCase validateTokenUseCase;
    private final TokenDtoMapper tokenDtoMapper;

    @PostMapping("/validate")
    public ResponseEntity<TokenResponse> validate(
            @RequestHeader("Authorization") String authorizationHeader,
            @RequestHeader("X-Tenant-ID") String tenantName) {

        String rawToken = authorizationHeader.replace("Bearer ", "").trim();

        return ResponseEntity.ok(
                tokenDtoMapper.toResponse(
                        validateTokenUseCase.execute(rawToken, tenantName)));
    }
}
