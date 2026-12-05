package com.spirosoft.ozebackend.energy.adapters.inbound.web;

import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyMix;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/getMix")
@RequiredArgsConstructor
public class DailyMixController {
    private final FindDailyMix findDailyMix;

    @GetMapping
    public List<DailyMixResponse> getEnergyMix() {
        return findDailyMix.getSlotsForDays().stream()
                .map(day -> new DailyMixResponse(day.slots(), day.date()))
                .toList();
    }
}
