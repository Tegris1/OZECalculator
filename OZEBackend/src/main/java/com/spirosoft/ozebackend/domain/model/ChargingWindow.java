package com.spirosoft.ozebackend.domain.model;

import java.time.Instant;

public record ChargingWindow(
        Instant start,
        Instant end,
        double averageCleanPercentage
) {}
