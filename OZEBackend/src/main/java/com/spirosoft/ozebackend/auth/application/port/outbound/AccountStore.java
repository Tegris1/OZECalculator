package com.spirosoft.ozebackend.auth.application.port.outbound;

import com.spirosoft.ozebackend.auth.domain.model.Account;

import java.util.Optional;

public interface AccountStore {
    Account create(String username, String email, String passwordHash);

    Optional<Account> findByEmail(String email);
}
