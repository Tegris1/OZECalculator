package com.spirosoft.ozebackend.energy.application.port.outbound;

public class GenerationMixUnavailableException extends RuntimeException {
    public GenerationMixUnavailableException(String message) {
        super(message);
    }
    public GenerationMixUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
