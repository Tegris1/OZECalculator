package com.spirosoft.ozebackend.energy.adapters.outbound;

import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixSource;
import com.spirosoft.ozebackend.energy.application.port.outbound.GenerationMixUnavailableException;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@RequiredArgsConstructor
public class GenerationMixAdapter implements GenerationMixSource {
    private static final DateTimeFormatter API_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm'Z'").withZone(ZoneOffset.UTC);

    private final RestClient client;

    @Override
    public List<GenerationSlot> findSlots(Instant fromInclusive, Instant toInclusive) {
        GenerationResponse response = fetchGeneration(fromInclusive, toInclusive);
        Map<Instant, GenerationSlot> slotsByStart = new TreeMap<>();
        for (SlotResponse row : response.data()){
            if (row == null || row.from() == null || row.to() == null
                    || row.generationmix() == null || row.generationmix().isEmpty()) {
                continue;
            }
            Instant start = row.from().toInstant();
            Instant end = row.to().toInstant();

            if (start.isBefore(fromInclusive) || end.isAfter(toInclusive)
                    || !start.plus(Duration.ofMinutes(30)).equals(end)) {
                continue;
            }

            Map<String, Float> percentages = new HashMap<>();
            for (SourceResponse source : row.generationmix()) {
                if (source != null && source.fuel() != null && source.perc() != null) {
                    percentages.put(source.fuel(), source.perc());
                }
            }
            if(!percentages.isEmpty()){
                slotsByStart.putIfAbsent(start, new GenerationSlot(start,end, percentages));
            }
        }
        return List.copyOf(slotsByStart.values());
    }

    private GenerationResponse fetchGeneration (Instant from, Instant to){
        try {
            String path = "/generation/%s/%s".formatted(API_TIME.format(from),API_TIME.format(to));
            GenerationResponse response = client.get()
                    .uri(path)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(GenerationResponse.class);
            if(response == null || response.data() == null){
                throw new GenerationMixUnavailableException(
                        "Generation provider returned a response without data");
            }
            return response;
        }catch (RestClientException e){
            throw new GenerationMixUnavailableException("Could not fetch generation data: " + e);
        }
    }
    private record GenerationResponse(List<SlotResponse> data) {}
    private record SlotResponse(
            OffsetDateTime from,
            OffsetDateTime to,
            List<SourceResponse> generationmix
    ) {}

    private record SourceResponse(
            String fuel,
            Float perc
    ) {}
}
