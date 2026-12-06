package com.spirosoft.ozebackend.auth.adapters.outbound.security;

import com.spirosoft.ozebackend.auth.application.port.outbound.CredentialVerifier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SpringCredentialVerifier implements CredentialVerifier {
    private final AuthenticationManager authentication;

    @Override
    public Optional<String> verify(String email, String password) {
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(email, password);
        try {
            return Optional.of(authentication.authenticate(credentials).getName());
        } catch (BadCredentialsException exception) {
            return Optional.empty();
        }
    }
}
