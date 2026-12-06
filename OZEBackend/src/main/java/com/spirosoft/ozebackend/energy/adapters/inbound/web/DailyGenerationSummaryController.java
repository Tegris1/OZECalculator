package com.spirosoft.ozebackend.energy.adapters.inbound.web;

import com.spirosoft.ozebackend.energy.application.port.inbound.FindDailyGenerationSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/energy")
@RequiredArgsConstructor
public class DailyGenerationSummaryController {
    private final FindDailyGenerationSummary summaries;

    @GetMapping("/daily-mix")
    public ResponseEntity<DailyMixAverageResponse> dailyMix(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Optional<LocalDate> date) {
        return summaries.find(date)
                .map(summary -> ResponseEntity.ok(new DailyMixAverageResponse(summary.date(), summary.percentageBySource())))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/daily-clean-percentage")
    public ResponseEntity<DailyCleanPercentageResponse> cleanPercentage(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) Optional<LocalDate> date) {
        return summaries.find(date)
                .map(summary -> ResponseEntity.ok(new DailyCleanPercentageResponse(summary.date(), summary.cleanPercentage())))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    public record DailyMixAverageResponse(LocalDate date, Map<String, Double> percentageBySource) {}

    public record DailyCleanPercentageResponse(LocalDate date, double cleanPercentage) {}
}
