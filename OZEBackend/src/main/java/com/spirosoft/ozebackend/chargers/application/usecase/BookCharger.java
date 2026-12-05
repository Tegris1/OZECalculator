package com.spirosoft.ozebackend.chargers.application.usecase;

import com.spirosoft.ozebackend.chargers.application.ReservationRejectedException;
import com.spirosoft.ozebackend.chargers.application.port.inbound.ReserveCharger;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerReservationStore;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.spirosoft.ozebackend.chargers.application.ReservationRejectedException.Reason.INVALID_DATES;

public class BookCharger implements ReserveCharger {
    private final ChargerReservationStore reservations;

    public BookCharger(ChargerReservationStore reservations) {
        this.reservations = reservations;
    }

    @Override
    public ChargerReservation reserve(long chargerId, Instant startDate, Instant endDate, String reservedBy) {
        Instant start = startDate.truncatedTo(ChronoUnit.MICROS);
        Instant end = endDate.truncatedTo(ChronoUnit.MICROS);
        if (!start.isBefore(end)) {
            throw new ReservationRejectedException(INVALID_DATES, "The end date must be after the start date.");
        }
        return reservations.create(chargerId, start, end, reservedBy);
    }
}
