package com.spirosoft.ozebackend.auth.application.usecase;

import com.spirosoft.ozebackend.auth.application.port.inbound.AuthenticateToken;
import com.spirosoft.ozebackend.auth.application.port.inbound.GetAccountProfile;
import com.spirosoft.ozebackend.auth.application.port.inbound.Login;
import com.spirosoft.ozebackend.auth.application.port.inbound.RegisterAccount;
import com.spirosoft.ozebackend.auth.application.port.outbound.AccountStore;
import com.spirosoft.ozebackend.auth.application.port.outbound.AuthTokens;
import com.spirosoft.ozebackend.auth.application.port.outbound.CredentialVerifier;
import com.spirosoft.ozebackend.auth.application.port.outbound.PasswordHasher;
import com.spirosoft.ozebackend.auth.domain.model.Account;

import java.util.Optional;

public class AuthService implements RegisterAccount, Login, AuthenticateToken, GetAccountProfile {
    private final AccountStore accounts;
    private final PasswordHasher passwords;
    private final CredentialVerifier credentials;
    private final AuthTokens tokens;

    public AuthService(AccountStore accounts, PasswordHasher passwords, CredentialVerifier credentials,
                       AuthTokens tokens) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.credentials = credentials;
        this.tokens = tokens;
    }

    @Override
    public RegisteredAccount register(String username, String email, String password) {
        Account account = accounts.create(username.strip(), Account.normalizeEmail(email), passwords.hash(password));
        return new RegisteredAccount(account.id(), account.username(), account.email(), Account.ROLE);
    }

    @Override
    public Optional<String> login(String email, String password) {
        return credentials.verify(Account.normalizeEmail(email), password).map(tokens::issue);
    }

    @Override
    public Optional<String> authenticate(String token) {
        return tokens.verify(token)
                .map(Account::normalizeEmail)
                .flatMap(accounts::findByEmail)
                .map(Account::email);
    }

    @Override
    public Optional<Profile> findByEmail(String authenticatedEmail) {
        return accounts.findByEmail(Account.normalizeEmail(authenticatedEmail))
                .map(account -> new Profile(account.username(), account.email()));
    }
}
