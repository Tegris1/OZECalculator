package com.spirosoft.ozebackend.auth.application.port.inbound;

import java.util.Optional;

public interface GetAccountProfile {
    Optional<Profile> findByEmail(String authenticatedEmail);

    record Profile(String username, String email) {}
}
