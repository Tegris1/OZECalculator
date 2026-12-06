package com.spirosoft.ozebackend.auth.application.port.outbound;

import java.util.Optional;

public interface AuthTokens {
    String issue(String subject);

    Optional<String> verify(String token);
}
