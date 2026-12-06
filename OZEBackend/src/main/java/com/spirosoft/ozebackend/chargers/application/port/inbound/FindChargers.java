package com.spirosoft.ozebackend.chargers.application.port.inbound;

import com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary;

import java.util.List;

public interface FindChargers {
    List<ChargerSummary> findAll();
}
