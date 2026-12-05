package com.spirosoft.ozebackend.auth.domain.model;

import java.util.Locale;

public record Account(Long id, String username, String email, String passwordHash) {
    public static final String ROLE = "USER";

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return "Account[id=" + id + "]";
    }
}
