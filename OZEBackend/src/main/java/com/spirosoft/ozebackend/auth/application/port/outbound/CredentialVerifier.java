package com.spirosoft.ozebackend.auth.application.port.outbound;

import java.util.Optional;

public interface CredentialVerifier {
    Optional<String> verify(String email, String password);
}
