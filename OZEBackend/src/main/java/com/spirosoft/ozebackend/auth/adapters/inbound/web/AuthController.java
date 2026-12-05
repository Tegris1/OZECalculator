package com.spirosoft.ozebackend.auth.adapters.inbound.web;

import com.spirosoft.ozebackend.auth.application.port.inbound.Login;
import com.spirosoft.ozebackend.auth.application.port.inbound.RegisterAccount;
import com.spirosoft.ozebackend.auth.domain.model.EmailAlreadyRegisteredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final RegisterAccount registration;
    private final Login login;

    @PostMapping("/register")
    public RegistrationResponse register(@Valid @RequestBody RegistrationRequest request) {
        validatePasswordLength(request.password());
        try {
            var account = registration.register(request.username(), request.email(), request.password());
            return new RegistrationResponse(account.id(), account.username(), account.email(), account.role());
        } catch (EmailAlreadyRegisteredException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        validatePasswordLength(request.password());
        String token = login.login(request.email(), request.password())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new LoginResponse(token));
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }
    }

    public record RegistrationRequest(
            @NotBlank @Size(max = 100) String username,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank String password) {}

    public record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotBlank String password) {}

    public record RegistrationResponse(Long id, String username, String email, String role) {}

    public record LoginResponse(String token) {}
}
