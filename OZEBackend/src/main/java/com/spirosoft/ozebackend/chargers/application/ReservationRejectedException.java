package com.spirosoft.ozebackend.chargers.application;

public class ReservationRejectedException extends RuntimeException {
    public enum Reason { INVALID_DATES, CHARGER_NOT_FOUND, CHARGER_UNAVAILABLE }

    private final Reason reason;

    public ReservationRejectedException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
