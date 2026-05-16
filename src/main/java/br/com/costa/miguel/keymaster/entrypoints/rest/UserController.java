package br.com.costa.miguel.keymaster.entrypoints.rest;

import br.com.costa.miguel.keymaster.application.usecase.CreateUserUseCase;
import br.com.costa.miguel.keymaster.application.usecase.GetUserUseCase;
import br.com.costa.miguel.keymaster.application.usecase.UpdateUserStatusUseCase;
import br.com.costa.miguel.keymaster.domain.UserRequest;
import br.com.costa.miguel.keymaster.domain.UserResponse;
import br.com.costa.miguel.keymaster.domain.UserStatusRequest;
import br.com.costa.miguel.keymaster.entrypoints.rest.mapper.UserDtoMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final CreateUserUseCase createUserUseCase;
    private final GetUserUseCase getUserUseCase;
    private final UpdateUserStatusUseCase updateUserStatusUseCase;
    private final UserDtoMapper userDtoMapper;

    @PostMapping
    public ResponseEntity<UserResponse> create(@RequestBody @Valid UserRequest request) {
        log.info("POST para criar usuário - username={}, email={}", request.getUsername(), request.getEmail());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userDtoMapper.toResponse(
                        createUserUseCase.execute(
                                userDtoMapper.toDomain(request))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> findById(@PathVariable UUID id) {
        log.info("GET para buscar usuário - id={}", id);
        return ResponseEntity.ok(
                userDtoMapper.toResponse(
                        getUserUseCase.execute(id)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserResponse> updateStatus(
            @PathVariable UUID id,
            @RequestBody @Valid UserStatusRequest request) {
        log.info("PATCH para atualizar status do usuário - id={}, active={}", id, request.getActive());
        return ResponseEntity.ok(
                userDtoMapper.toResponse(
                        updateUserStatusUseCase.execute(id, request.getActive())));
    }
}
