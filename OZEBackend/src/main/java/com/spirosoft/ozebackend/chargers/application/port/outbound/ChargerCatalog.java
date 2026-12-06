package com.spirosoft.ozebackend.chargers.application.port.outbound;

import com.spirosoft.ozebackend.chargers.domain.model.ChargerSummary;

import java.util.List;

public interface ChargerCatalog {
    List<ChargerSummary> findAll();
}
