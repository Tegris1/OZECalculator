package com.spirosoft.ozebackend.auth.application.port.inbound;

import java.util.Optional;

public interface AuthenticateToken {
    Optional<String> authenticate(String token);
}
