package com.spirosoft.ozebackend.chargers.application.port.inbound;

import com.spirosoft.ozebackend.chargers.domain.model.ChargerReservationSummary;

import java.util.List;
import java.util.Optional;

public interface FindChargerReservations {
    List<ChargerReservationSummary> find(Optional<String> reservedBy);
}
