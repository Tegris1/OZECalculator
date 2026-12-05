package com.spirosoft.ozebackend.auth.adapters.inbound.web;

import com.spirosoft.ozebackend.auth.application.port.inbound.GetAccountProfile;
import com.spirosoft.ozebackend.auth.application.port.inbound.GetAccountProfile.Profile;
import com.spirosoft.ozebackend.auth.application.port.inbound.Login;
import com.spirosoft.ozebackend.auth.application.port.inbound.RegisterAccount;
import com.spirosoft.ozebackend.auth.domain.model.EmailAlreadyRegisteredException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final RegisterAccount registration;
    private final Login login;
    private final GetAccountProfile profiles;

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

    @GetMapping("/me")
    public ResponseEntity<Profile> currentAccount(Principal principal) {
        var profile = profiles.findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(profile);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> validationErrors(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (var field : exception.getBindingResult().getFieldErrors()) {
            if ("NotBlank".equals(field.getCode())) {
                errors.put(field.getField(), field.getDefaultMessage());
            } else {
                errors.putIfAbsent(field.getField(), field.getDefaultMessage());
            }
        }
        return errors;
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }
    }

    public record RegistrationRequest(
            @NotBlank(message = "{auth.username.required}") @Size(max = 100, message = "{auth.username.length}")
            String username,
            @NotBlank(message = "{auth.email.required}") @Email(message = "{auth.email.invalid}")
            @Size(max = 254, message = "{auth.email.length}")
            String email,
            @NotBlank(message = "{auth.password.required}")
            @Size(min = 8, message = "{auth.password.length}")
            String password) {
        @Override
        public String toString() {
            return "RegistrationRequest";
        }
    }

    public record LoginRequest(
            @NotBlank(message = "{auth.email.required}") @Email(message = "{auth.email.invalid}")
            @Size(max = 254, message = "{auth.email.length}")
            String email,
            @NotBlank(message = "{auth.password.required}") String password) {
        @Override
        public String toString() {
            return "LoginRequest";
        }
    }

    public record RegistrationResponse(Long id, String username, String email, String role) {}

    public record LoginResponse(String token) {
        @Override
        public String toString() {
            return "LoginResponse";
        }
    }
}
