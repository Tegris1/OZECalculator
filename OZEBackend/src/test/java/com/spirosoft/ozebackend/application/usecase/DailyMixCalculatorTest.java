package com.spirosoft.ozebackend.application.usecase;

import com.spirosoft.ozebackend.energy.application.port.inbound.DailyGenerationMix;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixUnavailableException;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DailyMixCalculatorTest {
    @Test
    void keepsDaysWithDataWhenTheThirdDayFails() {
        Instant today = Instant.parse("2026-12-06T00:00:00Z");
        Clock clock = Clock.fixed(today, ZoneId.of("Europe/London"));
        GenerationMixSource source = (from, to) -> {
            if (from.equals(today.plus(Duration.ofDays(2)))) {
                throw new GenerationMixUnavailableException("Forecast request timed out");
            }
            return List.of(new GenerationSlot(from, from.plus(Duration.ofMinutes(30)), Map.of("wind", 40f)));
        };

        var days = new GetDailyMix(source, clock).getSlotsForDays();

        assertEquals(List.of(LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)),
                days.stream().map(DailyGenerationMix::date).toList());
        assertEquals(List.of(1, 1, 0), days.stream().map(day -> day.slots().size()).toList());
    }

    @Test
    void reportsAnUpstreamFailureWhenNoDaysHaveData() {
        GenerationMixSource source = (from, to) -> {
            throw new GenerationMixUnavailableException("Forecast request timed out");
        };

        assertThrows(GenerationMixUnavailableException.class,
                () -> new GetDailyMix(source, Clock.systemUTC()).getSlotsForDays());
    }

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

    @Test
    void averagesTheWholeLondonDayAcrossTheSpringClockChange() {
        LocalDate day = LocalDate.of(2026, 3, 29);
        Clock clock = Clock.fixed(Instant.parse("2026-03-29T22:30:00Z"), ZoneId.of("Europe/Warsaw"));
        Instant midnight = Instant.parse("2026-03-29T00:00:00Z");
        Instant nextMidnight = Instant.parse("2026-03-29T23:00:00Z");
        Instant firstHourEnd = midnight.plus(Duration.ofHours(1));
        GenerationMixSource source = (from, to) -> {
            assertEquals(midnight, from);
            assertEquals(nextMidnight, to);
            return List.of(new GenerationSlot(firstHourEnd, nextMidnight, Map.of("gas", 100f)),
                    new GenerationSlot(midnight, firstHourEnd, Map.of("wind", 100f)));
        };

        var result = new GetDailyMix(source, clock).find(Optional.empty()).orElseThrow();

        assertEquals(day, result.date());
        assertEquals(100.0 / 23, result.percentageBySource().get("wind"), 0.0001);
        assertEquals(2200.0 / 23, result.percentageBySource().get("gas"), 0.0001);
        assertEquals(100.0 / 23, result.cleanPercentage(), 0.0001);
    }

    @Test
    void omitsTheSummaryWhenPartOfTheExplicitDayIsMissing() {
        LocalDate day = LocalDate.of(2026, 10, 25);
        GenerationMixSource source = (from, to) -> {
            assertEquals(Instant.parse("2026-10-24T23:00:00Z"), from);
            assertEquals(Instant.parse("2026-10-26T00:00:00Z"), to);
            return List.of(new GenerationSlot(from, to.minus(Duration.ofMinutes(30)), Map.of("wind", 100f)));
        };

        assertTrue(new GetDailyMix(source, Clock.systemUTC()).find(Optional.of(day)).isEmpty());
    }

    private record DayRequest(Instant from, Instant to) {}
}
