package com.spirosoft.ozebackend.energy.domain.model;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record GenerationSlot (
    Instant start,
    Instant end,
    Map<String, Float> percentageBySource
){
    private static final Set<String> CLEAN_SOURCES =
            Set.of("biomass","nuclear","hydro","wind","solar");

    public double cleanPercentage(){
        return CLEAN_SOURCES.stream().mapToDouble(source ->
                percentageBySource.getOrDefault(source,0f))
                .sum();
    }

    /**
     * Orders slots by start time if they cover the entire interval without gaps or overlaps.
     */
    public static Optional<List<GenerationSlot>> completeRange(
            Instant from, Instant to, List<GenerationSlot> slots) {
        if (slots.isEmpty()) {
            return Optional.empty();
        }

        List<GenerationSlot> ordered = slots.stream().sorted(Comparator.comparing(GenerationSlot::start)).toList();
        Instant nextStart = from;
        for (GenerationSlot slot : ordered) {
            if (!slot.start().equals(nextStart) || !slot.end().isAfter(nextStart) || slot.end().isAfter(to)) {
                return Optional.empty();
            }
            nextStart = slot.end();
        }
        return nextStart.equals(to) ? Optional.of(ordered) : Optional.empty();
    }
}
