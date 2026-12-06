package com.spirosoft.ozebackend.chargers.adapters.outbound.cache;

import com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CachedChargerCatalogTest {
    @Test
    void refreshesTheCatalogFiveMinutesAfterLoadingIt() {
        var firstCharger = new ChargerSummary(1L, "London", "Europe/London");
        var secondCharger = new ChargerSummary(2L, "Manchester", "Europe/London");
        var rows = new ArrayList<>(List.of(firstCharger));
        var reads = new AtomicInteger();
        var ticker = new AtomicLong();
        var catalog = new CachedChargerCatalog(() -> {
            reads.incrementAndGet();
            return rows;
        }, Duration.ofMinutes(5), ticker::get);

        assertEquals(List.of(firstCharger), catalog.findAll());
        rows.add(secondCharger);
        ticker.addAndGet(Duration.ofMinutes(4).toNanos());
        assertEquals(List.of(firstCharger), catalog.findAll());
        assertEquals(1, reads.get());

        ticker.addAndGet(Duration.ofMinutes(1).toNanos());
        assertEquals(List.of(firstCharger, secondCharger), catalog.findAll());
        assertEquals(2, reads.get());
    }
}
