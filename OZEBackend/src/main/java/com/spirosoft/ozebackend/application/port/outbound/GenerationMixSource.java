package com.spirosoft.ozebackend.application.port.outbound;

import com.spirosoft.ozebackend.domain.model.GenerationSlot;

import java.time.Instant;
import java.util.List;

public interface GenerationMixSource {
    List<GenerationSlot> findSlots(Instant fromInclusive, Instant toInclusive);
}
