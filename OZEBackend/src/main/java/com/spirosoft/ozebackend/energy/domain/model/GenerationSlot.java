package com.spirosoft.ozebackend.energy.domain.model;

import java.time.Instant;
import java.util.Map;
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

}
