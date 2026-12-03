package com.spirosoft.ozebackend.application.port.inbound;

import com.spirosoft.ozebackend.domain.model.GenerationSlot;

import java.time.LocalDate;
import java.util.List;

public record DailyGenerationMix(LocalDate date, List<GenerationSlot> slots) {}