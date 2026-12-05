package com.spirosoft.ozebackend.auth.application.port.outbound;

public interface PasswordHasher {
    String hash(String password);
}
