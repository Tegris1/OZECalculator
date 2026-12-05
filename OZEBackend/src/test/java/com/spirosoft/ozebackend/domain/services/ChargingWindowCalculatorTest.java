package com.spirosoft.ozebackend.domain.services;

import com.spirosoft.ozebackend.energy.domain.model.ChargingWindow;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;
import com.spirosoft.ozebackend.energy.domain.service.ChargingWindowCalculator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChargingWindowCalculatorTest {
    private static final Duration HALF_HOUR = Duration.ofMinutes(30);

    @ParameterizedTest
    @CsvSource({
            "2026-03-29T00:30:00Z,      2026-03-29T02:30:00+01:00",
            "2026-10-25T01:30:00+01:00, 2026-10-25T01:30:00Z"
    })
    void findsTheCleanestOneHourWindowAcrossLondonClockChanges(String localStart, String localEnd) {
        Instant start = OffsetDateTime.parse(localStart).toInstant();
        Instant end = OffsetDateTime.parse(localEnd).toInstant();
        List<GenerationSlot> slots = List.of(
                slot(start.minus(HALF_HOUR), 20f),
                slot(start, 70f),
                slot(start.plus(HALF_HOUR), 90f),
                slot(end, 30f)
        );

        ChargingWindow best = new ChargingWindowCalculator().findBest(slots, 1).orElseThrow();

        assertEquals(new ChargingWindow(start, end, 80.0), best);
    }

    private static GenerationSlot slot(Instant start, float windPercentage) {
        return new GenerationSlot(start, start.plus(HALF_HOUR),
                Map.of("wind", windPercentage, "gas", 100f - windPercentage));
    }
}
