package com.spirosoft.ozebackend.chargers.domain.model;

import java.time.Instant;

public record ChargerReservation(long id, long chargerId, Instant startDate, Instant endDate, String reservedBy) {}
