package com.spirosoft.ozebackend.auth.adapters.outbound.persistence;

import com.spirosoft.ozebackend.auth.application.port.outbound.AccountStore;
import com.spirosoft.ozebackend.auth.domain.model.Account;
import com.spirosoft.ozebackend.auth.domain.model.EmailAlreadyRegisteredException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
class JpaAccountStore implements AccountStore {
    private final AccountRepository repository;

    @Override
    public Account create(String username, String email, String passwordHash) {
        try {
            return repository.saveAndFlush(new AccountEntity(username, email, passwordHash)).toDomain();
        } catch (DataIntegrityViolationException exception) {
            if (repository.existsByEmail(email)) {
                throw new EmailAlreadyRegisteredException(exception);
            }
            throw exception;
        }
    }

    @Override
    public Optional<Account> findByEmail(String email) {
        return repository.findByEmail(email).map(AccountEntity::toDomain);
    }
}
