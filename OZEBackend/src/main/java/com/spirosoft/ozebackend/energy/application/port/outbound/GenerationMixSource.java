package com.spirosoft.ozebackend.energy.application.port.outbound;

import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;

import java.time.Instant;
import java.util.List;

public interface GenerationMixSource {
    List<GenerationSlot> findSlots(Instant fromInclusive, Instant toInclusive);

    /**
     * Finds slots for a single day bounded by consecutive local midnights.
     */
    default List<GenerationSlot> findDailySlots(Instant dayStart, Instant nextDayStart) {
        return findSlots(dayStart, nextDayStart);
    }
}
