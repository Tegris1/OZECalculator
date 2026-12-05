package com.spirosoft.ozebackend.energy.application.usecase;

import com.spirosoft.ozebackend.energy.application.port.inbound.DailyGenerationMix;
import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyMix;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class GetDailyMix implements FindDailyMix {
    private static final int DAY_COUNT = 3;

    private final GenerationMixSource generationMixSource;
    private final Clock clock;

    @Override
    public List<DailyGenerationMix> getSlotsForDays() {
        ZoneId london = ZoneId.of("Europe/London");
        LocalDate today = LocalDate.now(clock.withZone(london));

        List<DailyGenerationMix> dailyMix = new ArrayList<>(DAY_COUNT);

        for (int i = 0; i < DAY_COUNT; i++) {
            LocalDate day = today.plusDays(i);

            Instant from = day.atStartOfDay(london).toInstant();
            Instant to = day.plusDays(1).atStartOfDay(london).toInstant();

            dailyMix.add(new DailyGenerationMix(day, generationMixSource.findSlots(from, to)));
        }
        return dailyMix;
    }
}
