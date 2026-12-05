package com.spirosoft.ozebackend.energy.application.port.outbound;

import com.spirosoft.ozebackend.energy.domain.model.ChargingWindow;

public interface ChargingWindowOutput<R> {
    R found(ChargingWindow window);
    R noWindow();
}
