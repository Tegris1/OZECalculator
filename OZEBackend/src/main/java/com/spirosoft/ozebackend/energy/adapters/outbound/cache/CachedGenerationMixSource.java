package com.spirosoft.ozebackend.energy.adapters.outbound.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.github.benmanes.caffeine.cache.Ticker;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Caches complete daily ranges. Incomplete days expire immediately so a later
 * request can pick up newly published slots, and rolling charging searches
 * fetch the forecast directly.
 */
public class CachedGenerationMixSource implements GenerationMixSource {
    private final GenerationMixSource delegate;
    private final Cache<DayRange, List<GenerationSlot>> cache;

    public CachedGenerationMixSource(GenerationMixSource delegate, Duration ttl, long maximumSize) {
        this(delegate, ttl, maximumSize, Ticker.systemTicker());
    }

    CachedGenerationMixSource(GenerationMixSource delegate, Duration ttl, long maximumSize, Ticker ticker) {
        this.delegate = delegate;
        this.cache = Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .ticker(ticker)
                .expireAfter(Expiry.<DayRange, List<GenerationSlot>>creating((range, slots) ->
                        GenerationSlot.completeRange(range.start(), range.end(), slots).isPresent()
                                ? ttl : Duration.ZERO))
                .build();
    }

    @Override
    public List<GenerationSlot> findSlots(Instant fromInclusive, Instant toInclusive) {
        return delegate.findSlots(fromInclusive, toInclusive);
    }

    @Override
    public List<GenerationSlot> findDailySlots(Instant dayStart, Instant nextDayStart) {
        return cache.get(new DayRange(dayStart, nextDayStart), this::loadDay);
    }

    private List<GenerationSlot> loadDay(DayRange range) {
        return delegate.findDailySlots(range.start(), range.end()).stream()
                .map(slot -> new GenerationSlot(slot.start(), slot.end(), Map.copyOf(slot.percentageBySource())))
                .toList();
    }

    private record DayRange(Instant start, Instant end) {}
}
