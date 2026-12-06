package com.spirosoft.ozebackend.chargers.application.usecase;

import com.spirosoft.ozebackend.chargers.application.ReservationRejectedException;
import com.spirosoft.ozebackend.chargers.application.port.inbound.ReserveCharger;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerReservationStore;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static com.spirosoft.ozebackend.chargers.application.ReservationRejectedException.Reason.INVALID_DATES;

public class BookCharger implements ReserveCharger {
    private final ChargerReservationStore reservations;
    private final Clock clock;

    public BookCharger(ChargerReservationStore reservations, Clock clock) {
        this.reservations = reservations;
        this.clock = clock;
    }

    @Override
    public ChargerReservation reserve(long chargerId, Instant startDate, Instant endDate, String reservedBy) {
        if (!startDate.isBefore(endDate)) {
            throw new ReservationRejectedException(INVALID_DATES, "The end date must be after the start date.");
        }
        if (startDate.isBefore(clock.instant())) {
            throw new ReservationRejectedException(INVALID_DATES, "The start date must not be in the past.");
        }
        Duration duration = Duration.between(startDate, endDate);
        long hours = duration.toHours();
        if (hours < 1 || hours > 6 || !duration.equals(Duration.ofHours(hours))) {
            throw new ReservationRejectedException(INVALID_DATES, "The reservation must last 1 to 6 whole hours.");
        }
        return reservations.create(chargerId, startDate.truncatedTo(ChronoUnit.MICROS),
                endDate.truncatedTo(ChronoUnit.MICROS), reservedBy);
    }
}
