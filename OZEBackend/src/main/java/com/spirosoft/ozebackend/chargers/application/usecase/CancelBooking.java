package com.spirosoft.ozebackend.chargers.application.usecase;

import com.spirosoft.ozebackend.chargers.application.port.inbound.CancelChargerReservation;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerReservationStore;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationId;

import java.time.Clock;

public class CancelBooking implements CancelChargerReservation {
    private final ChargerReservationStore reservations;
    private final Clock clock;

    public CancelBooking(ChargerReservationStore reservations, Clock clock) {
        this.reservations = reservations;
        this.clock = clock;
    }

    @Override
    public boolean cancel(String id, String reservedBy) {
        return ChargerReservationId.parse(id)
                .map(reservationId -> reservations.cancel(reservationId, reservedBy, clock.instant()))
                .orElse(false);
    }
}
