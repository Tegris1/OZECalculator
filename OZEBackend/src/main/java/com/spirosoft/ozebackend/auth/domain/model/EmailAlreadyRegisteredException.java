package com.spirosoft.ozebackend.auth.domain.model;

public class EmailAlreadyRegisteredException extends RuntimeException {
    public EmailAlreadyRegisteredException(Throwable cause) {
        super("Email already registered", cause);
    }
}
