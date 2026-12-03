package com.spirosoft.ozebackend.adapters.inbound.web;

import com.spirosoft.ozebackend.domain.model.GenerationSlot;

import java.time.LocalDate;
import java.util.List;

public record DailyMixResponse (
    List<GenerationSlot> slots,
    LocalDate date
)

{}

