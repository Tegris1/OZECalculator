package com.spirosoft.ozebackend.application.usecase;

import com.spirosoft.ozebackend.application.port.inbound.GenerationMixSource;
import com.spirosoft.ozebackend.domain.model.GenerationSlot;
import lombok.RequiredArgsConstructor;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

@RequiredArgsConstructor
public class GetDailyMix {
    private final GenerationMixSource generationMixSource;
    private final Clock clock;
    private int daysCount = 3;

    public List<List<GenerationSlot>> getSlotsForDays() {
        ZoneId london = ZoneId.of("Europe/London");
        LocalDate today = LocalDate.now(clock.withZone(london));

        List<List<GenerationSlot>> slots = new ArrayList<>();

        for (int i = 0; i < daysCount; i++) {
            LocalDate day = today.plusDays(i);

            Instant from = day.atStartOfDay(london).toInstant();
            Instant to = day.plusDays(1).atStartOfDay(london).toInstant();

            slots.add(generationMixSource.findSlots(from, to));
        }
        return slots;
    }

    private void CalculateDayAverage(List<GenerationSlot> slotsForDay){
        OptionalDouble dailyCleanPercentage = slotsForDay.stream()
                .mapToDouble(GenerationSlot::cleanPercentage)
                .average();
        System.out.println(dailyCleanPercentage);
    }
}
