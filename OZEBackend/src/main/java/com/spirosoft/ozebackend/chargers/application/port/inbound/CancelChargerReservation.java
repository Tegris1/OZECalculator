package com.spirosoft.ozebackend.chargers.application.port.inbound;

public interface CancelChargerReservation {
    boolean cancel(String id, String reservedBy);
}
