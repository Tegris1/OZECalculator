package com.spirosoft.ozebackend.auth.application.port.inbound;

import java.util.Optional;

public interface Login {
    Optional<String> login(String email, String password);
}
