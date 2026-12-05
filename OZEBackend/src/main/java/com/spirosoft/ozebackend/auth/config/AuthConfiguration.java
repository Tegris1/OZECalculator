package com.spirosoft.ozebackend.auth.config;

import com.spirosoft.ozebackend.auth.application.port.outbound.AccountStore;
import com.spirosoft.ozebackend.auth.application.port.outbound.AuthTokens;
import com.spirosoft.ozebackend.auth.application.port.outbound.CredentialVerifier;
import com.spirosoft.ozebackend.auth.application.port.outbound.PasswordHasher;
import com.spirosoft.ozebackend.auth.application.usecase.AuthService;
import com.spirosoft.ozebackend.auth.domain.model.Account;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AuthConfiguration {
    @Bean
    AuthService authService(AccountStore accounts, PasswordHasher passwords, CredentialVerifier credentials,
                            AuthTokens tokens) {
        return new AuthService(accounts, passwords, credentials, tokens);
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    PasswordHasher passwordHasher(PasswordEncoder encoder) {
        return encoder::encode;
    }

    @Bean
    UserDetailsService accountDetails(AccountStore accounts) {
        return email -> accounts.findByEmail(Account.normalizeEmail(email))
                .map(account -> User.withUsername(account.email())
                        .password(account.passwordHash())
                        .roles(Account.ROLE)
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
