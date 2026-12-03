package com.spirosoft.ozebackend.application.usecase;

import com.spirosoft.ozebackend.application.port.inbound.FindChargingWindow;
import com.spirosoft.ozebackend.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.application.port.outbound.ChargingWindowOutput;
import com.spirosoft.ozebackend.domain.model.GenerationSlot;
import com.spirosoft.ozebackend.domain.service.ChargingWindowCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.List;

@RequiredArgsConstructor
public class GetOptimalChargingWindow implements FindChargingWindow {
    private final GenerationMixSource generationMixSource;
    private final ChargingWindowCalculator chargingWindowCalculator;
    private final Clock clock;

    public List<GenerationSlot> getSlotList(int days) {
        ZoneId london = ZoneId.of("Europe/London");

        Instant now = clock.instant();
        Instant inThreeDays = now.plus(Duration.ofDays(days));
        return  generationMixSource.findSlots(now,inThreeDays);
    }

    @Override
    public <R> R execute(int hours, int days, ChargingWindowOutput<R> output) {
        return chargingWindowCalculator.findBest(getSlotList(days), hours)
                .map(output::found)
                .orElseGet(output::noWindow);
    }
}
