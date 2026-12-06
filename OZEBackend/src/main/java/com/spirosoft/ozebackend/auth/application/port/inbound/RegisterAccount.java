package com.spirosoft.ozebackend.auth.application.port.inbound;

public interface RegisterAccount {
    RegisteredAccount register(String username, String email, String password);

    record RegisteredAccount(Long id, String username, String email, String role) {}
}
