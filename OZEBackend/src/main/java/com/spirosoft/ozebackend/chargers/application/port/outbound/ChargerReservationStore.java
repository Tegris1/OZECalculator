package com.spirosoft.ozebackend.chargers.application.port.outbound;

import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservation;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationId;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationSummary;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ChargerReservationStore {
    ChargerReservation create(long chargerId, Instant startDate, Instant endDate, String reservedBy);

    boolean cancel(ChargerReservationId id, String reservedBy, Instant cancelledAt);

    List<ChargerReservationSummary> find(Optional<String> reservedBy);
}
