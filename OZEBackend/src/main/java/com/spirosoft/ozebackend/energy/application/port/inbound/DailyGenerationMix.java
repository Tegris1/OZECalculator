package com.spirosoft.ozebackend.energy.application.port.inbound;

import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;

import java.time.LocalDate;
import java.util.List;

public record DailyGenerationMix(LocalDate date, List<GenerationSlot> slots) {}