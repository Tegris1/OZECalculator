package com.spirosoft.ozebackend.energy.adapters.inbound.web;

import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class EnergyExceptionHandler {
    @ExceptionHandler(GenerationMixUnavailableException.class)
    ProblemDetail handleGenerationMixUnavailable() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Generation data is currently unavailable.");
    }
}