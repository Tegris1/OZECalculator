package com.spirosoft.ozebackend.chargers.domain.model;

import java.time.Instant;

public record ChargerReservationSummary(
        String id, long chargerId, String chargerName, Instant startDate, Instant endDate) {}
