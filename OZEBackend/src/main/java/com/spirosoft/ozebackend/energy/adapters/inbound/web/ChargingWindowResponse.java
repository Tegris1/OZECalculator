package com.spirosoft.ozebackend.energy.adapters.inbound.web;

import java.time.Instant;

public record ChargingWindowResponse (
    Instant instant,
    Instant end,
    double averageCleanPercentage
){}
