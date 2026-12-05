package com.spirosoft.ozebackend.chargers.config;

import com.spirosoft.ozebackend.chargers.application.port.inbound.FindChargerReservations;
import com.spirosoft.ozebackend.chargers.application.port.inbound.FindChargers;
import com.spirosoft.ozebackend.chargers.application.port.inbound.ReserveCharger;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerCatalog;
import com.spirosoft.ozebackend.chargers.application.port.outbound.ChargerReservationStore;
import com.spirosoft.ozebackend.chargers.application.usecase.BookCharger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChargerConfiguration {
    @Bean
    FindChargers findChargers(ChargerCatalog chargers) {
        return chargers::findAll;
    }

    @Bean
    ReserveCharger reserveCharger(ChargerReservationStore reservations) {
        return new BookCharger(reservations);
    }

    @Bean
    FindChargerReservations findChargerReservations(ChargerReservationStore reservations) {
        return reservations::find;
    }
}
