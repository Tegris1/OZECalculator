package com.spirosoft.ozebackend.chargers.adapters.outbound.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerCatalog;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary;

import java.time.Duration;
import java.util.List;

public class CachedChargerCatalog implements ChargerCatalog {
    private static final String CATALOG_KEY = "charger-catalog";

    private final ChargerCatalog delegate;
    private final Cache<String, List<ChargerSummary>> cache;

    public CachedChargerCatalog(ChargerCatalog delegate, Duration ttl) {
        this(delegate, ttl, Ticker.systemTicker());
    }

    CachedChargerCatalog(ChargerCatalog delegate, Duration ttl, Ticker ticker) {
        this.delegate = delegate;
        this.cache = Caffeine.newBuilder()
                .maximumSize(1)
                .expireAfterWrite(ttl)
                .ticker(ticker)
                .build();
    }

    @Override
    public List<ChargerSummary> findAll() {
        return cache.get(CATALOG_KEY, key -> List.copyOf(delegate.findAll()));
    }
}
