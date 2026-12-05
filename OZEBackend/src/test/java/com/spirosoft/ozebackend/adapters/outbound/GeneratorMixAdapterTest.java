package com.spirosoft.ozebackend.adapters.outbound;

import com.spirosoft.ozebackend.energy.adapters.outbound.GenerationMixAdapter;
import com.spirosoft.ozebackend.energy.domain.model.GenerationSlot;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeneratorMixAdapterTest {
    @Test
    void mapsApiResponseToGenerationSlot() {
        var builder = RestClient.builder().baseUrl("https://api.carbonintensity.org.uk");
        var server = MockRestServiceServer.bindTo(builder).build();
        var adapter = new GenerationMixAdapter(builder.build());

        var start = Instant.parse("2026-12-01T10:00:00Z");
        var end = Instant.parse("2026-12-01T10:30:00Z");

        server.expect(requestTo
                        ("https://api.carbonintensity.org.uk/generation/2026-12-01T10:00Z/2026-12-01T10:30Z"))
                .andRespond(withSuccess("""
                        {
                          "data": [{
                            "from": "2026-12-01T10:00Z",
                            "to": "2026-12-01T10:30Z",
                            "generationmix": [
                              {"fuel": "wind", "perc": 42.5},
                              {"fuel": "gas", "perc": 57.5}
                            ]
                          }]
                        }
                        """, MediaType.APPLICATION_JSON));

        assertEquals(
                List.of(new GenerationSlot(start, end, Map.of("wind", 42.5f, "gas", 57.5f))),
                adapter.findSlots(start, end)
        );
        server.verify();
    }
}