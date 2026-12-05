package com.spirosoft.ozebackend.energy.application.port.inbound;

import com.spirosoft.ozebackend.energy.domain.model.DailyGenerationSummary;

import java.time.LocalDate;
import java.util.Optional;

public interface FindDailyGenerationSummary {
    Optional<DailyGenerationSummary> find(Optional<LocalDate> date);
}
