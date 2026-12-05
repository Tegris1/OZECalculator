package com.spirosoft.ozebackend.chargers.application.port.inbound;

import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;

import java.time.Instant;

public interface ReserveCharger {
    ChargerReservation reserve(long chargerId, Instant startDate, Instant endDate, String reservedBy);
}
