package br.com.costa.miguel.keymaster.infrastructure.exception;

import java.util.UUID;

public class TenantNotFoundException extends RuntimeException {

    public TenantNotFoundException(UUID id) {
        super("Tenant não encontrado: " + id);
    }

    public TenantNotFoundException(String name) {
        super("Tenant não encontrado com nome: " + name);
    }
}
