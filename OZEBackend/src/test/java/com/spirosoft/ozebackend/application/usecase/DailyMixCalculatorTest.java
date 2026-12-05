package com.spirosoft.ozebackend.application.usecase;

import com.spirosoft.ozebackend.energy.application.port.inbound.DailyGenerationMix;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.application.usecase.GetDailyMix;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DailyMixCalculatorTest {
    @Test
    void requestsThreeLondonCalendarDaysAcrossTheDaylightSavingChange() {
        Clock clock = Clock.fixed(Instant.parse("2026-03-28T23:30:00Z"), ZoneId.of("Europe/Warsaw"));
        Instant firstMidnight = Instant.parse("2026-03-28T00:00:00Z");
        Instant secondMidnight = Instant.parse("2026-03-29T00:00:00Z");
        Instant thirdMidnight = Instant.parse("2026-03-29T23:00:00Z");
        Instant fourthMidnight = Instant.parse("2026-03-30T23:00:00Z");

        var firstDay = new GenerationSlot(firstMidnight, firstMidnight.plus(Duration.ofMinutes(30)),
                Map.of("wind", 40f));
        var thirdDay = new GenerationSlot(thirdMidnight, thirdMidnight.plus(Duration.ofMinutes(30)),
                Map.of("solar", 60f));
        Map<Instant, List<GenerationSlot>> fixtures = Map.of(
                firstMidnight, List.of(firstDay),
                thirdMidnight, List.of(thirdDay)
        );

        List<DayRequest> requests = new ArrayList<>();
        GenerationMixSource source = (from, to) -> {
            requests.add(new DayRequest(from, to));
            return fixtures.getOrDefault(from, List.of());
        };

        List<DailyGenerationMix> result = new GetDailyMix(source, clock).getSlotsForDays();

        assertEquals(List.of(
                new DayRequest(firstMidnight, secondMidnight),
                new DayRequest(secondMidnight, thirdMidnight),
                new DayRequest(thirdMidnight, fourthMidnight)
        ), requests);
        assertEquals(List.of(
                new DailyGenerationMix(LocalDate.of(2026, 3, 28), List.of(firstDay)),
                new DailyGenerationMix(LocalDate.of(2026, 3, 29), List.of()),
                new DailyGenerationMix(LocalDate.of(2026, 3, 30), List.of(thirdDay))
        ), result);
    }

    private record DayRequest(Instant from, Instant to) {}
}
