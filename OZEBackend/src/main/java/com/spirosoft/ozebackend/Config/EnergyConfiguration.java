package com.spirosoft.ozebackend.Config;

import com.spirosoft.ozebackend.adapters.outbound.GenerationMixAdapter;
import com.spirosoft.ozebackend.application.port.inbound.FindDailyMix;
import com.spirosoft.ozebackend.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.application.usecase.GetDailyMix;
import com.spirosoft.ozebackend.application.usecase.GetOptimalChargingWindow;
import com.spirosoft.ozebackend.domain.service.ChargingWindowCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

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
    GenerationMixSource generationMixSource(){
        var client = RestClient.create("https://api.carbonintensity.org.uk");
        return new GenerationMixAdapter(client);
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
    FindDailyMix dailyMix(GenerationMixSource source, Clock clock) {
        return new GetDailyMix(source, clock);
    }
}
