package com.spirosoft.ozebackend.energy.application.usecase;

import com.spirosoft.ozebackend.energy.application.port.inbound.DailyGenerationMix;
import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyGenerationSummary;
import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyMix;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.domain.model.DailyGenerationSummary;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class GetDailyMix implements FindDailyMix, FindDailyGenerationSummary {
    private static final int DAY_COUNT = 3;
    private static final ZoneId LONDON = ZoneId.of("Europe/London");

    private final GenerationMixSource generationMixSource;
    private final Clock clock;

    @Override
    public List<DailyGenerationMix> getSlotsForDays() {
        LocalDate today = LocalDate.now(clock.withZone(LONDON));

        List<DailyGenerationMix> dailyMix = new ArrayList<>(DAY_COUNT);

        for (int i = 0; i < DAY_COUNT; i++) {
            LocalDate day = today.plusDays(i);

            dailyMix.add(new DailyGenerationMix(day,
                    generationMixSource.findDailySlots(startOfDay(day), startOfDay(day.plusDays(1)))));
        }
        return dailyMix;
    }

    @Override
    public Optional<DailyGenerationSummary> find(Optional<LocalDate> date) {
        LocalDate day = date.orElseGet(() -> LocalDate.now(clock.withZone(LONDON)));
        Instant from = startOfDay(day);
        Instant to = startOfDay(day.plusDays(1));
        return DailyGenerationSummary.average(day, from, to, generationMixSource.findDailySlots(from, to));
    }

    private Instant startOfDay(LocalDate day) {
        return day.atStartOfDay(LONDON).toInstant();
    }
}
