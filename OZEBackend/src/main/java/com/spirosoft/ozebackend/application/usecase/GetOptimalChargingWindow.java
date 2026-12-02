package com.spirosoft.ozebackend.application.usecase;

import com.spirosoft.ozebackend.application.port.inbound.FindChargingWindow;
import com.spirosoft.ozebackend.application.port.inbound.GenerationMixSource;
import com.spirosoft.ozebackend.application.port.outbound.ChargingWindowOutput;
import com.spirosoft.ozebackend.domain.model.GenerationSlot;
import com.spirosoft.ozebackend.domain.service.ChargingWindowCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

@Component
@RequiredArgsConstructor
public class GetOptimalChargingWindow implements FindChargingWindow {
    private final GenerationMixSource generationMixSource;
    private final ChargingWindowCalculator chargingWindowCalculator;
    private final Clock clock;
    private int daysCount = 3;

    public List<GenerationSlot> getSlotList() {
        ZoneId london = ZoneId.of("Europe/London");
        LocalDate today = LocalDate.now(clock.withZone(london));

        Instant now = clock.instant();
        Instant inThreeDays = now.plus(Duration.ofDays(daysCount));
        return  generationMixSource.findSlots(now,inThreeDays);
    }

    @Override
    public <R> R execute(int hours, ChargingWindowOutput<R> output) {
        return chargingWindowCalculator.findBest(getSlotList(), hours)
                .map(output::found)
                .orElseGet(output::noWindow);
    }
}
