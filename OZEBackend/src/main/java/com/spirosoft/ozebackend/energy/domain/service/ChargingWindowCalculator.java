package com.spirosoft.ozebackend.energy.domain.service;

import com.spirosoft.ozebackend.energy.domain.model.ChargingWindow;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ChargingWindowCalculator {
    /**
     * Finds the contiguous half-hour window with the highest mean clean share.
     * Equal scores favor the earliest start, and gaps exclude a candidate.
     */
    public Optional<ChargingWindow> findBest(List<GenerationSlot> slots, int chargingHours) {
        if (chargingHours < 1 || chargingHours > 6) {
            throw new IllegalArgumentException("Charging duration must be between 1 and 6 hours.");
        }

        int slotsNeeded = chargingHours * 2;
        List<GenerationSlot> sorted = slots.stream()
                .sorted(Comparator.comparing(GenerationSlot::start))
                .toList();

        ChargingWindow best = null;

        for (int i = 0; i + slotsNeeded <= sorted.size(); i++) {
            List<GenerationSlot> candidate = sorted.subList(i, i + slotsNeeded);
            if (!isContiguous(candidate)) {
                continue;
            }

            double average = candidate.stream()
                    .mapToDouble(GenerationSlot::cleanPercentage)
                    .average()
                    .orElseThrow();

            if (best == null || average > best.averageCleanPercentage()) {
                best = new ChargingWindow(
                        candidate.getFirst().start(),
                        candidate.getLast().end(),
                        average
                );
            }
        }

        return Optional.ofNullable(best);
    }

    private boolean isContiguous(List<GenerationSlot> candidate) {
        for (int i = 1; i < candidate.size(); i++) {
            if (!candidate.get(i - 1).end().equals(candidate.get(i).start())) {
                return false;
            }
        }
        return true;
    }
}
