package com.spirosoft.ozebackend.energy.adapters.inbound.web;

import com.spirosoft.ozebackend.energy.application.port.outbound.ChargingWindowOutput;
import com.spirosoft.ozebackend.energy.domain.model.ChargingWindow;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class ChargingWindowHttpPresenter
        implements ChargingWindowOutput<ResponseEntity<ChargingWindowResponse>> {

    @Override
    public ResponseEntity<ChargingWindowResponse> found(ChargingWindow window) {
        return ResponseEntity.ok(new ChargingWindowResponse(
                window.start(), window.end(), window.averageCleanPercentage()));
    }

    @Override
    public ResponseEntity<ChargingWindowResponse> noWindow() {
        return ResponseEntity.noContent().build();    }
}
