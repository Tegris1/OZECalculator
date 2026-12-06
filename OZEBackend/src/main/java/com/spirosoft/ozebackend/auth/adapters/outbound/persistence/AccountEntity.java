package com.spirosoft.ozebackend.auth.adapters.outbound.persistence;

import com.spirosoft.ozebackend.auth.domain.model.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "accounts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    @NotBlank(message = "{auth.username.required}")
    @Size(max = 100, message = "{auth.username.length}")
    private String username;

    @Column(nullable = false, unique = true, length = 254)
    @NotBlank(message = "{auth.email.required}")
    @Email(message = "{auth.email.invalid}")
    @Size(max = 254, message = "{auth.email.length}")
    private String email;

    @Column(name = "password_hash", nullable = false, length = 60)
    @NotBlank(message = "{auth.password.required}")
    private String passwordHash;

    AccountEntity(String username, String email, String passwordHash) {
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    Account toDomain() {
        return new Account(id, username, email, passwordHash);
    }
}
