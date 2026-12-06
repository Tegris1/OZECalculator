package com.spirosoft.ozebackend.chargers.adapters.inbound.web;

import com.spirosoft.ozebackend.chargers.application.port.inbound.FindChargers;
import com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chargers")
@RequiredArgsConstructor
public class ChargerController {
    private final FindChargers chargers;

    @GetMapping
    public List<ChargerSummary> listChargers() {
        return chargers.findAll();
    }
}
