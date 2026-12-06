package com.spirosoft.ozebackend.energy.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Duration-weighted generation percentages for a complete calendar day.
 *
 * @param date the calendar date represented by the summary
 * @param percentageBySource the average generation percentage for each reported source
 * @param cleanPercentage the average combined generation percentage of the clean sources
 *        defined by {@link GenerationSlot#cleanPercentage()}
 */
public record DailyGenerationSummary(
        LocalDate date, Map<String, Double> percentageBySource, double cleanPercentage) {

    /**
     * Averages the generation slots between the supplied day boundaries. Each slot is
     * weighted by its elapsed duration, and a source absent from a slot contributes zero.
     * The slots must cover the entire interval without gaps or overlaps.
     *
     * @param date the calendar date represented by the day boundaries
     * @param from the start of the day
     * @param to the start of the next day
     * @param slots the generation slots for the day, in any order
     * @return the daily summary, or an empty result if the slots are empty or do not cover the interval exactly
     */
    public static Optional<DailyGenerationSummary> average(
            LocalDate date, Instant from, Instant to, List<GenerationSlot> slots) {
        Map<String, Double> totalsBySource = new HashMap<>();
        double totalClean = 0;
        Instant nextStart = from;
        for (GenerationSlot slot : slots.stream().sorted(Comparator.comparing(GenerationSlot::start)).toList()) {
            if (!slot.start().equals(nextStart) || !slot.end().isAfter(nextStart) || slot.end().isAfter(to)) {
                return Optional.empty();
            }
            long duration = Duration.between(slot.start(), slot.end()).toNanos();
            slot.percentageBySource().forEach((source, percentage) ->
                    totalsBySource.merge(source, percentage.doubleValue() * duration, Double::sum));
            totalClean += slot.cleanPercentage() * duration;
            nextStart = slot.end();
        }
        if (slots.isEmpty() || !nextStart.equals(to)) {
            return Optional.empty();
        }

        long dayDuration = Duration.between(from, to).toNanos();
        totalsBySource.replaceAll((source, total) -> total / dayDuration);
        return Optional.of(new DailyGenerationSummary(date, Map.copyOf(totalsBySource), totalClean / dayDuration));
    }
}
