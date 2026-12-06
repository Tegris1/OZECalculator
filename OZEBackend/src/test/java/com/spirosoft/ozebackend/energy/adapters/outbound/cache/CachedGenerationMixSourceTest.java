package com.spirosoft.ozebackend.energy.adapters.outbound.cache;

import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixUnavailableException;
import com.spirosoft.ozebackend.energy.application.usecase.GetDailyMix;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CachedGenerationMixSourceTest {
    private static final Instant DAY_START = Instant.parse("2026-03-29T00:00:00Z");
    private static final Instant NEXT_DAY_START = Instant.parse("2026-03-29T23:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(2);

    @Test
    void forecastAndSummaryShareADaylightSavingDayUntilItExpires() {
        var percentages = new HashMap<>(Map.of("wind", 40f));
        var dayReads = new AtomicInteger();
        var ticker = new AtomicLong();
        GenerationMixSource upstream = (from, to) -> {
            if (from.equals(DAY_START)) {
                assertEquals(NEXT_DAY_START, to);
                dayReads.incrementAndGet();
            }
            return List.of(new GenerationSlot(from, to, percentages));
        };
        var source = new CachedGenerationMixSource(upstream, TTL, 64, ticker::get);
        var dailyMix = new GetDailyMix(source, Clock.fixed(DAY_START, ZoneOffset.UTC));

        dailyMix.getSlotsForDays();
        percentages.put("wind", 60f);
        ticker.addAndGet(Duration.ofMinutes(1).toNanos());
        assertEquals(40.0, dailyMix.find(Optional.empty()).orElseThrow().cleanPercentage());
        assertEquals(1, dayReads.get());

        ticker.addAndGet(Duration.ofMinutes(1).toNanos());
        assertEquals(60.0, dailyMix.find(Optional.empty()).orElseThrow().cleanPercentage());
        assertEquals(2, dayReads.get());
    }

    @Test
    void retriesFailuresAndIncompleteResponsesForTheSameDay() {
        List<GenerationSlot> partial = List.of(
                new GenerationSlot(DAY_START, DAY_START.plusSeconds(1800), Map.of("wind", 40f)));
        List<GenerationSlot> complete = List.of(
                new GenerationSlot(DAY_START, NEXT_DAY_START, Map.of("wind", 40f)));
        var reads = new AtomicInteger();
        GenerationMixSource upstream = (from, to) -> switch (reads.incrementAndGet()) {
            case 1 -> throw new GenerationMixUnavailableException("Temporary failure");
            case 2 -> List.of();
            case 3 -> partial;
            default -> complete;
        };
        var source = new CachedGenerationMixSource(upstream, TTL, 64, () -> 0L);

        assertThrows(GenerationMixUnavailableException.class, () -> source.findDailySlots(DAY_START, NEXT_DAY_START));
        assertEquals(List.of(), source.findDailySlots(DAY_START, NEXT_DAY_START));
        assertEquals(partial, source.findDailySlots(DAY_START, NEXT_DAY_START));
        assertEquals(complete, source.findDailySlots(DAY_START, NEXT_DAY_START));
        assertEquals(complete, source.findDailySlots(DAY_START, NEXT_DAY_START));
        assertEquals(4, reads.get());
    }

    @Test
    void arbitraryRangeLookupsKeepReadingTheUpstreamSource() {
        var reads = new AtomicInteger();
        GenerationMixSource upstream = (from, to) -> List.of(
                new GenerationSlot(from, to, Map.of("wind", (float) reads.incrementAndGet())));
        var source = new CachedGenerationMixSource(upstream, TTL, 64, () -> 0L);

        assertEquals(1.0, source.findDailySlots(DAY_START, NEXT_DAY_START).getFirst().cleanPercentage());
        assertEquals(2.0, source.findSlots(DAY_START, NEXT_DAY_START).getFirst().cleanPercentage());
        assertEquals(3.0, source.findSlots(DAY_START, NEXT_DAY_START).getFirst().cleanPercentage());
        assertEquals(1.0, source.findDailySlots(DAY_START, NEXT_DAY_START).getFirst().cleanPercentage());
    }
}
