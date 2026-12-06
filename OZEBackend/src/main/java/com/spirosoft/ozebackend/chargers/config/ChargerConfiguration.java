package com.spirosoft.ozebackend.chargers.config;

import com.spirosoft.ozebackend.chargers.adapters.outbound.cache.CachedChargerCatalog;
import com.spirosoft.ozebackend.chargers.application.port.inbound.CancelChargerReservation;
import com.spirosoft.ozebackend.chargers.application.port.inbound.FindChargerReservations;
import com.spirosoft.ozebackend.chargers.application.port.inbound.FindChargers;
import com.spirosoft.ozebackend.chargers.application.port.inbound.ReserveCharger;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerCatalog;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerReservationStore;
import com.spirosoft.ozebackend.chargers.application.usecase.BookCharger;
import com.spirosoft.ozebackend.chargers.application.usecase.CancelBooking;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class ChargerConfiguration {
    @Bean
    FindChargers findChargers(
            ChargerCatalog chargers, @Value("${chargers.catalog.cache-ttl}") Duration ttl) {
        return new CachedChargerCatalog(chargers, ttl)::findAll;
    }

    @Bean
    ReserveCharger reserveCharger(ChargerReservationStore reservations, Clock clock) {
        return new BookCharger(reservations, clock);
    }

    @Bean
    CancelChargerReservation cancelChargerReservation(ChargerReservationStore reservations, Clock clock) {
        return new CancelBooking(reservations, clock);
    }

    @Bean
    FindChargerReservations findChargerReservations(ChargerReservationStore reservations) {
        return reservations::find;
    }
}
