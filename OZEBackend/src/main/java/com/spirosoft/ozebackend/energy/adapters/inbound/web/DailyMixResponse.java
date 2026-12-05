package com.spirosoft.ozebackend.energy.adapters.inbound.web;

import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;

import java.time.LocalDate;
import java.util.List;

public record DailyMixResponse (
    List<GenerationSlot> slots,
    LocalDate date
)

{}

