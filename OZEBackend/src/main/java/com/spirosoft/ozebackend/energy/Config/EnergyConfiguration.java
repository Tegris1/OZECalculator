package com.spirosoft.ozebackend.energy.Config;

import com.spirosoft.ozebackend.energy.adapters.outbound.GenerationMixAdapter;
import com.spirosoft.ozebackend.energy.adapters.outbound.cache.CachedGenerationMixSource;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.application.usecase.GetDailyMix;
import com.spirosoft.ozebackend.energy.application.usecase.GetOptimalChargingWindow;
import com.spirosoft.ozebackend.energy.domain.service.ChargingWindowCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class EnergyConfiguration {
    @Bean
    Clock clock(){
        return Clock.systemUTC();
    }

    @Bean
    ChargingWindowCalculator chargingWindowCalculator(){
        return new ChargingWindowCalculator();
    }

    @Bean
    GenerationMixSource generationMixSource(
            @Value("${energy.carbon-intensity.base-url}") String baseUrl,
            @Value("${energy.daily-mix.cache-ttl}") Duration ttl,
            @Value("${energy.daily-mix.cache-maximum-size}") long maximumSize) {
        var client = RestClient.create(baseUrl);
        return new CachedGenerationMixSource(new GenerationMixAdapter(client), ttl, maximumSize);
    }

    @Bean
    GetOptimalChargingWindow chargingWindow(
            GenerationMixSource generationMixSource,
            ChargingWindowCalculator chargingWindowCalculator,
            Clock clock) {
        return new GetOptimalChargingWindow(
                generationMixSource, chargingWindowCalculator, clock);
    }

    @Bean
    GetDailyMix dailyMix(GenerationMixSource source, Clock clock) {
        return new GetDailyMix(source, clock);
    }
}
