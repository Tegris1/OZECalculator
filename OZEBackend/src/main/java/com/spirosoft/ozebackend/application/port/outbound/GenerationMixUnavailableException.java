package com.spirosoft.ozebackend.application.port.outbound;

public class GenerationMixUnavailableException extends RuntimeException {
    public GenerationMixUnavailableException(String message) {
        super("External api is not available");
    }
}
